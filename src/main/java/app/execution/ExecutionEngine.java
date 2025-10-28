package main.java.app.execution;

import main.java.app.config.AppConfig;
import main.java.app.core.AppMode;
import main.java.app.marketdata.Bar;
import main.java.app.monitoring.MonitoringService;
import main.java.app.storage.StorageService;
import java.util.logging.Logger;
import java.util.HashMap;
import java.util.Map;
import java.util.LinkedHashMap;

public class ExecutionEngine {
    private static final Logger log = Logger.getLogger(ExecutionEngine.class.getName());

    private final AppConfig config;
    private final AppMode mode;
    private final MonitoringService monitoring;
    private final StorageService storage;
    private Object umFuturesClient; // Binance UM Futures client via reflection

    public static class Position {
        public final String symbol;
        public final String side; // BUY/SELL
        public final double qty;
        public final double entryPrice;
        public Double stopLoss;
        public Double takeProfit;
        public boolean open = true;
        public Position(String symbol, String side, double qty, double entryPrice, Double stopLoss, Double takeProfit) {
            this.symbol = symbol;
            this.side = side;
            this.qty = qty;
            this.entryPrice = entryPrice;
            this.stopLoss = stopLoss;
            this.takeProfit = takeProfit;
        }
    }

    private final Map<String, Position> symbolToPosition = new HashMap<>();

    public ExecutionEngine(AppConfig config, AppMode mode, MonitoringService monitoring, StorageService storage) {
        this.config = config;
        this.mode = mode;
        this.monitoring = monitoring;
        this.storage = storage;
    }

    public void stop() {
        log.info("ExecutionEngine stop");
    }

    public void placeMarketOrder(String symbol, String side, double qty, String clientOrderId) {
        if (mode == AppMode.PAPER || mode == AppMode.BACKTEST) {
            log.info("[PAPER] MARKET order: symbol=" + symbol + ", side=" + side + ", qty=" + qty + ", cid=" + clientOrderId);
            storage.recordOrder(mode.name(), symbol, side, qty, null, "PAPER_ACCEPTED", clientOrderId, null, null);
            return;
        }
        // LIVE 模式：币安期货下单
        try {
            ensureUmClient();
            Map<String, Object> params = new LinkedHashMap<>();
            params.put("symbol", symbol);
            params.put("side", side);
            params.put("type", "MARKET");
            params.put("quantity", qty);
            params.put("newClientOrderId", clientOrderId);
            Object tradeClient = umClientTrade(umFuturesClient);
            Object resp = invokeNewOrder(tradeClient, params);
            storage.recordOrder(mode.name(), symbol, side, qty, null, "LIVE_ACCEPTED", clientOrderId, extractOrderId(resp), null);
            monitoring.info("LIVE market order accepted: " + symbol + " " + side + " " + qty);
        } catch (Exception e) {
            storage.recordOrder(mode.name(), symbol, side, qty, null, "LIVE_ERROR", clientOrderId, null, e.getMessage());
            monitoring.error("LIVE market order failed: " + symbol + " " + side + " " + qty, e);
        }
    }

    public void placeMarketOrder(String symbol, String side, double qty, String clientOrderId, Double stopLoss, Double takeProfit) {
        if (mode == AppMode.PAPER || mode == AppMode.BACKTEST) {
            log.info("[PAPER] MARKET order: symbol=" + symbol + ", side=" + side + ", qty=" + qty + ", cid=" + clientOrderId +
                    ", sl=" + stopLoss + ", tp=" + takeProfit);
            double price = 0.0; // 在 paper 模式，使用 stop/tp 相对当前价，仅作记录。
            Position pos = new Position(symbol, side, qty, price, stopLoss, takeProfit);
            symbolToPosition.put(symbol, pos);
            storage.recordOrder(mode.name(), symbol, side, qty, null, "PAPER_ACCEPTED", clientOrderId, null, null);
            return;
        }
        // LIVE 模式
        try {
            ensureUmClient();
            Map<String, Object> params = new LinkedHashMap<>();
            params.put("symbol", symbol);
            params.put("side", side);
            params.put("type", "MARKET");
            params.put("quantity", qty);
            params.put("newClientOrderId", clientOrderId);
            Object tradeClient = umClientTrade(umFuturesClient);
            Object resp = invokeNewOrder(tradeClient, params);
            String orderId = extractOrderId(resp);
            storage.recordOrder(mode.name(), symbol, side, qty, null, "LIVE_ACCEPTED", clientOrderId, orderId, null);
            monitoring.info("LIVE market order accepted: " + symbol + " " + side + " " + qty);

            // 记录内存持仓以便后续平仓（简化）
            Position pos = new Position(symbol, side, qty, 0.0, stopLoss, takeProfit);
            symbolToPosition.put(symbol, pos);

            // 保护单
            if (stopLoss != null) placeProtectiveOrder(symbol, opposite(side), qty, "STOP_MARKET", stopLoss, clientOrderId + "-SL");
            if (takeProfit != null) placeProtectiveOrder(symbol, opposite(side), qty, "TAKE_PROFIT_MARKET", takeProfit, clientOrderId + "-TP");
        } catch (Exception e) {
            storage.recordOrder(mode.name(), symbol, side, qty, null, "LIVE_ERROR", clientOrderId, null, e.getMessage());
            monitoring.error("LIVE market order failed: " + symbol + " " + side + " " + qty, e);
        }
    }

    public void onBar(String symbol, Bar bar) {
        if (mode == AppMode.LIVE) {
            return; // LIVE 下由交易所保护单执行，不做本地平仓
        }
        Position pos = symbolToPosition.get(symbol);
        if (pos == null || !pos.open) return;
        if (pos.side.equals("BUY")) {
            if (pos.stopLoss != null && bar.low <= pos.stopLoss) { closePosition(symbol, "SL"); return; }
            if (pos.takeProfit != null && bar.high >= pos.takeProfit) { closePosition(symbol, "TP"); return; }
        } else if (pos.side.equals("SELL")) {
            if (pos.stopLoss != null && bar.high >= pos.stopLoss) { closePosition(symbol, "SL"); return; }
            if (pos.takeProfit != null && bar.low <= pos.takeProfit) { closePosition(symbol, "TP"); return; }
        }
    }

    public void closePosition(String symbol, String reason) {
        Position pos = symbolToPosition.get(symbol);
        if (pos == null || !pos.open) return;
        pos.open = false;
        if (mode == AppMode.PAPER || mode == AppMode.BACKTEST) {
            log.info("[PAPER] Close position: symbol=" + pos.symbol + ", side=" + pos.side + ", reason=" + reason);
            storage.recordPositionEvent(symbol, "CLOSE", pos.side, pos.qty, null, reason);
            return;
        }
        try {
            ensureUmClient();
            Map<String, Object> params = new LinkedHashMap<>();
            params.put("symbol", symbol);
            params.put("side", opposite(pos.side));
            params.put("type", "MARKET");
            params.put("reduceOnly", true);
            params.put("quantity", pos.qty);
            params.put("newClientOrderId", "CLOSE-" + System.currentTimeMillis());
            Object tradeClient = umClientTrade(umFuturesClient);
            Object resp = invokeNewOrder(tradeClient, params);
            storage.recordOrder(mode.name(), symbol, opposite(pos.side), pos.qty, null, "LIVE_CLOSE_ACCEPTED", null, extractOrderId(resp), reason);
            monitoring.info("LIVE close position accepted: " + symbol + " reason=" + reason);
        } catch (Exception e) {
            monitoring.error("LIVE close position failed: " + symbol + " reason=" + reason, e);
        }
    }

    private void placeProtectiveOrder(String symbol, String side, double qty, String type, Double stopOrTpPrice, String clientOrderId) throws Exception {
        if (stopOrTpPrice == null) return;
        ensureUmClient();
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("symbol", symbol);
        params.put("side", side);
        params.put("type", type);
        params.put("reduceOnly", true);
        params.put("quantity", qty);
        params.put("newClientOrderId", clientOrderId);
        params.put("stopPrice", stopOrTpPrice);
        params.put("workingType", config.getExecution() != null ? config.getExecution().getWorkingType() : "MARK_PRICE");
        Object tradeClient = umClientTrade(umFuturesClient);
        Object resp = invokeNewOrder(tradeClient, params);
        storage.recordOrder(mode.name(), symbol, side, qty, stopOrTpPrice, type, clientOrderId, extractOrderId(resp), null);
        monitoring.info("Protective order placed: " + type + " " + symbol + " @" + stopOrTpPrice);
    }

    private void ensureUmClient() throws Exception {
        if (umFuturesClient != null) return;
        String apiKey = resolveSecret(config.getExchange().getApiKeyRef());
        String secretKey = resolveSecret(config.getExchange().getSecretRef());
        String baseUrl = config.getExchange().getBaseUrl();

        Class<?> clientClz = tryLoadClass("com.binance.connector.client.impl.UMFuturesClientImpl");
        if (clientClz == null) {
            clientClz = tryLoadClass("com.binance.connector.futures.client.impl.UMFuturesClientImpl");
        }
        if (clientClz == null) throw new IllegalStateException("UMFuturesClientImpl not found on classpath");

        // Try constructors: (String apiKey, String secretKey), or (String apiKey, String secretKey, Map<String,Object> options)
        try {
            umFuturesClient = clientClz.getConstructor(String.class, String.class).newInstance(apiKey, secretKey);
        } catch (NoSuchMethodException nsme) {
            Map<String, Object> options = new LinkedHashMap<>();
            if (baseUrl != null) options.put("baseUrl", baseUrl);
            umFuturesClient = clientClz.getConstructor(String.class, String.class, Map.class).newInstance(apiKey, secretKey, options);
        }
    }

    private static Class<?> tryLoadClass(String name) {
        try { return Class.forName(name); } catch (ClassNotFoundException e) { return null; }
    }

    private static Object umClientTrade(Object client) throws Exception {
        return client.getClass().getMethod("trade").invoke(client);
    }

    private static Object invokeNewOrder(Object tradeClient, Map<String, Object> params) throws Exception {
        return tradeClient.getClass().getMethod("newOrder", Map.class).invoke(tradeClient, params);
    }

    private static String extractOrderId(Object resp) {
        if (resp == null) return null;
        try {
            if (resp instanceof Map) {
                Object v = ((Map<?, ?>) resp).get("orderId");
                return v == null ? null : v.toString();
            }
            String s = resp.toString();
            int i = s.indexOf("\"orderId\"");
            if (i >= 0) {
                int c = s.indexOf(':', i);
                int end = s.indexOf(',', c);
                if (c > 0) {
                    String sub = end > 0 ? s.substring(c + 1, end) : s.substring(c + 1);
                    return sub.replaceAll("[^0-9]", "").trim();
                }
            }
        } catch (Exception ignored) { }
        return null;
    }

    private static String opposite(String side) {
        return "BUY".equalsIgnoreCase(side) ? "SELL" : "BUY";
    }

    private static String resolveSecret(String ref) {
        if (ref == null) return null;
        if (ref.startsWith("env:")) {
            String key = ref.substring("env:".length());
            return System.getenv(key);
        }
        return ref;
    }
}


