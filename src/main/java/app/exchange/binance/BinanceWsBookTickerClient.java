package main.java.app.exchange.binance;

import main.java.app.marketdata.BookTicker;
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

public class BinanceWsBookTickerClient implements WebSocket.Listener {
    private static final Logger log = Logger.getLogger(BinanceWsBookTickerClient.class.getName());

    private static final Pattern FIELD_B = Pattern.compile("\\\"b\\\":\\\"([0-9.]+)\\\"");
    private static final Pattern FIELD_BQ = Pattern.compile("\\\"B\\\":\\\"([0-9.]+)\\\"");
    private static final Pattern FIELD_A = Pattern.compile("\\\"a\\\":\\\"([0-9.]+)\\\"");
    private static final Pattern FIELD_AQ = Pattern.compile("\\\"A\\\":\\\"([0-9.]+)\\\"");
    private static final Pattern FIELD_E = Pattern.compile("\\\"E\\\":(\\\\d+)");

    private final String symbol;
    private final MarketDataService marketData;
    private final HttpClient httpClient;
    private WebSocket ws;
    private final String wsBaseUrl;

    public BinanceWsBookTickerClient(String wsBaseUrl, String symbol, MarketDataService marketData) {
        this.wsBaseUrl = wsBaseUrl;
        this.symbol = symbol;
        this.marketData = marketData;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    public void start() {
        String stream = symbol.toLowerCase(Locale.ROOT) + "@bookTicker";
        String url = (wsBaseUrl.endsWith("/") ? wsBaseUrl : wsBaseUrl + "/") + "ws/" + stream;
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
        }, "binance-ws-bt-reconnect").start();
    }

    @Override
    public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
        String json = data.toString();
        try {
            double b = matchDouble(FIELD_B, json);
            double Bq = matchDouble(FIELD_BQ, json);
            double a = matchDouble(FIELD_A, json);
            double Aq = matchDouble(FIELD_AQ, json);
            long e = matchLong(FIELD_E, json);
            marketData.publishBookTicker(symbol, new BookTicker(b, Bq, a, Aq, e));
        } catch (Exception e) {
            log.warning("Parse bookTicker error: " + e.getMessage());
        }
        return WebSocket.Listener.super.onText(webSocket, data, last);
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
}


