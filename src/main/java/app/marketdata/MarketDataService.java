package main.java.app.marketdata;

import main.java.app.config.AppConfig;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.logging.Logger;
import main.java.app.exchange.binance.BinanceWsClient;
import main.java.app.exchange.binance.BinanceWsMarkPriceClient;
import main.java.app.exchange.binance.BinanceWsBookTickerClient;

public class MarketDataService {
    private static final Logger log = Logger.getLogger(MarketDataService.class.getName());

    private final AppConfig config;
    private final Map<String, List<Consumer<Bar>>> barListeners = new HashMap<>();
    private final Map<String, List<Consumer<MarkPrice>>> markPriceListeners = new HashMap<>();
    private final Map<String, List<Consumer<BookTicker>>> bookTickerListeners = new HashMap<>();
    private final List<Object> wsClients = new ArrayList<>();

    public MarketDataService(AppConfig config) {
        this.config = config;
    }

    public void start() {
        log.info("MarketDataService start: subscribing placeholders (kline/markPrice/bookTicker)");
        // 使用 1m kline/markPrice/bookTicker 做验证
        if (config.getSymbols() != null) {
            for (String symbol : config.getSymbols()) {
                BinanceWsClient c = new BinanceWsClient(config.getExchange().getWsUrl(), symbol, "1m", this);
                wsClients.add(c);
                c.start();
                BinanceWsMarkPriceClient m = new BinanceWsMarkPriceClient(config.getExchange().getWsUrl(), symbol, this);
                wsClients.add(m);
                m.start();
                BinanceWsBookTickerClient b = new BinanceWsBookTickerClient(config.getExchange().getWsUrl(), symbol, this);
                wsClients.add(b);
                b.start();
            }
        }
    }

    public void stop() {
        log.info("MarketDataService stop");
        for (Object o : wsClients) {
            try { ((BinanceWsClient)o).stop(); } catch (Exception ignored) {}
        }
    }

    public void registerBarListener(String symbol, Consumer<Bar> listener) {
        barListeners.computeIfAbsent(symbol, k -> new ArrayList<>()).add(listener);
    }

    public void publishBar(String symbol, Bar bar) {
        List<Consumer<Bar>> listeners = barListeners.get(symbol);
        if (listeners == null) return;
        for (Consumer<Bar> l : listeners) {
            try {
                l.accept(bar);
            } catch (Exception e) {
                log.warning("Bar listener error: " + e.getMessage());
            }
        }
    }

    public void registerMarkPriceListener(String symbol, Consumer<MarkPrice> listener) {
        markPriceListeners.computeIfAbsent(symbol, k -> new ArrayList<>()).add(listener);
    }

    public void publishMarkPrice(String symbol, MarkPrice mp) {
        List<Consumer<MarkPrice>> listeners = markPriceListeners.get(symbol);
        if (listeners == null) return;
        for (Consumer<MarkPrice> l : listeners) {
            try { l.accept(mp); } catch (Exception e) { log.warning("MarkPrice listener error: " + e.getMessage()); }
        }
    }

    public void registerBookTickerListener(String symbol, Consumer<BookTicker> listener) {
        bookTickerListeners.computeIfAbsent(symbol, k -> new ArrayList<>()).add(listener);
    }

    public void publishBookTicker(String symbol, BookTicker bt) {
        List<Consumer<BookTicker>> listeners = bookTickerListeners.get(symbol);
        if (listeners == null) return;
        for (Consumer<BookTicker> l : listeners) {
            try { l.accept(bt); } catch (Exception e) { log.warning("BookTicker listener error: " + e.getMessage()); }
        }
    }
}


