package main.java.app.monitoring;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.logging.Level;
import java.util.logging.Logger;

public class MonitoringService {
    private static final Logger log = Logger.getLogger(MonitoringService.class.getName());

    private final HttpClient httpClient;
    private final String telegramBotToken;
    private final String telegramChatId;

    public MonitoringService() {
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        this.telegramBotToken = System.getenv("TELEGRAM_BOT_TOKEN");
        this.telegramChatId = System.getenv("TELEGRAM_CHAT_ID");
    }

    public void info(String msg) {
        log.info(msg);
    }

    public void warn(String msg) {
        log.warning(msg);
    }

    public void error(String msg, Throwable t) {
        log.log(Level.SEVERE, msg, t);
        alert("ERROR: " + msg + (t == null ? "" : (" | " + t.getMessage())));
    }

    public void alert(String text) {
        log.info("ALERT: " + text);
        if (telegramBotToken == null || telegramBotToken.isEmpty() || telegramChatId == null || telegramChatId.isEmpty()) {
            return;
        }
        try {
            String url = "https://api.telegram.org/bot" + telegramBotToken + "/sendMessage";
            String body = "chat_id=" + telegramChatId + "&text=" + urlEncode(text) + "&parse_mode=HTML";
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            httpClient.sendAsync(req, HttpResponse.BodyHandlers.ofString())
                    .thenAccept(r -> {
                        if (r.statusCode() >= 300) {
                            log.warning("Telegram send failed: status=" + r.statusCode());
                        }
                    })
                    .exceptionally(ex -> { log.warning("Telegram send error: " + ex.getMessage()); return null; });
        } catch (Exception e) {
            log.warning("Alert send error: " + e.getMessage());
        }
    }

    private static String urlEncode(String s) {
        return java.net.URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
}


