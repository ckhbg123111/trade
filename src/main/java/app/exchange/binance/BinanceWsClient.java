package main.java.app.exchange.binance;

import main.java.app.marketdata.Bar;
import main.java.app.marketdata.MarketDataService;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class BinanceWsClient implements WebSocket.Listener {
    private static final Logger log = Logger.getLogger(BinanceWsClient.class.getName());

    private static final Pattern KLINE_BLOCK = Pattern.compile("\\\"k\\\":\\{(.*?)\\}");
    private static final Pattern FIELD_T = Pattern.compile("\\\"t\\\":(\\\\d+)");
    private static final Pattern FIELD_T_CLOSE = Pattern.compile("\\\"T\\\":(\\\\d+)");
    private static final Pattern FIELD_O = Pattern.compile("\\\"o\\\":\\\"([0-9.]+)\\\"");
    private static final Pattern FIELD_H = Pattern.compile("\\\"h\\\":\\\"([0-9.]+)\\\"");
    private static final Pattern FIELD_L = Pattern.compile("\\\"l\\\":\\\"([0-9.]+)\\\"");
    private static final Pattern FIELD_C = Pattern.compile("\\\"c\\\":\\\"([0-9.]+)\\\"");
    private static final Pattern FIELD_V = Pattern.compile("\\\"v\\\":\\\"([0-9.]+)\\\"");
    private static final Pattern FIELD_X = Pattern.compile("\\\"x\\\":(true|false)");

    private final String symbol; // e.g. BTCUSDT
    private final String interval; // e.g. 1m
    private final MarketDataService marketData;
    private final HttpClient httpClient;
    private WebSocket ws;
    private final String wsBaseUrl;

    public BinanceWsClient(String wsBaseUrl, String symbol, String interval, MarketDataService marketData) {
        this.wsBaseUrl = wsBaseUrl;
        this.symbol = symbol;
        this.interval = interval;
        this.marketData = marketData;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    public void start() {
        String stream = symbol.toLowerCase(Locale.ROOT) + "@kline_" + interval;
        String url = (wsBaseUrl.endsWith("/") ? wsBaseUrl : wsBaseUrl + "/") + "ws/" + stream;
        log.info("Connecting WS: " + url);
        try {
            CompletableFuture<WebSocket> fut = httpClient.newWebSocketBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .buildAsync(URI.create(url), this);
            this.ws = fut.join();
        } catch (Exception e) {
            log.severe("WS connect error: " + e.getMessage());
            scheduleReconnect();
        }
    }

    public void stop() {
        try {
            if (ws != null) ws.sendClose(WebSocket.NORMAL_CLOSURE, "bye");
        } catch (Exception ignored) { }
    }

    private void scheduleReconnect() {
        new Thread(() -> {
            try { TimeUnit.SECONDS.sleep(3); } catch (InterruptedException ignored) {}
            start();
        }, "binance-ws-reconnect").start();
    }

    @Override
    public void onOpen(WebSocket webSocket) {
        WebSocket.Listener.super.onOpen(webSocket);
        log.info("WS opened for symbol=" + symbol);
    }

    @Override
    public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
        String json = data.toString();
        try {
            Matcher mBlock = KLINE_BLOCK.matcher(json);
            if (mBlock.find()) {
                String k = mBlock.group(1);
                boolean closed = matchBoolean(FIELD_X, k);
                long t = matchLong(FIELD_T, k);
                long T = matchLong(FIELD_T_CLOSE, k);
                double o = matchDouble(FIELD_O, k);
                double h = matchDouble(FIELD_H, k);
                double l = matchDouble(FIELD_L, k);
                double c = matchDouble(FIELD_C, k);
                double v = matchDouble(FIELD_V, k);
                if (closed) {
                    marketData.publishBar(symbol, new Bar(t, o, h, l, c, v, T));
                }
            }
        } catch (Exception e) {
            log.warning("Parse WS message error: " + e.getMessage());
        }
        return WebSocket.Listener.super.onText(webSocket, data, last);
    }

    @Override
    public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
        log.warning("WS closed: " + statusCode + ", reason=" + reason);
        scheduleReconnect();
        return WebSocket.Listener.super.onClose(webSocket, statusCode, reason);
    }

    @Override
    public void onError(WebSocket webSocket, Throwable error) {
        log.severe("WS error: " + error.getMessage());
        scheduleReconnect();
    }

    private static long matchLong(Pattern p, String s) {
        Matcher m = p.matcher(s);
        if (!m.find()) throw new IllegalStateException("missing long");
        return Long.parseLong(m.group(1));
    }
    private static double matchDouble(Pattern p, String s) {
        Matcher m = p.matcher(s);
        if (!m.find()) throw new IllegalStateException("missing double");
        return Double.parseDouble(m.group(1));
    }
    private static boolean matchBoolean(Pattern p, String s) {
        Matcher m = p.matcher(s);
        if (!m.find()) throw new IllegalStateException("missing boolean");
        return Boolean.parseBoolean(m.group(1));
    }
}


