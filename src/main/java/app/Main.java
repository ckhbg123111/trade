package main.java.app;

import main.java.app.config.AppConfig;
import main.java.app.config.ConfigLoader;
import main.java.app.core.AppMode;
import main.java.app.core.TradeApplication;
import java.util.logging.Logger;

public class Main {
    private static final Logger log = Logger.getLogger(Main.class.getName());

    public static void main(String[] args) {
        try {
            String profile = System.getProperty("profile", System.getenv().getOrDefault("PROFILE", "dev"));
            log.info("Starting trade app, profile=" + profile + "...");

            AppConfig config = ConfigLoader.load("config/application.yaml");

            String modeStr = System.getProperty("mode", config.getApp().getMode());
            AppMode mode = AppMode.fromString(modeStr);
            log.info("App mode=" + mode);

            TradeApplication app = new TradeApplication(config, mode);
            app.start();
        } catch (Exception e) {
            log.severe("Fatal error on startup: " + e.getMessage());
            System.exit(1);
        }
    }
}


