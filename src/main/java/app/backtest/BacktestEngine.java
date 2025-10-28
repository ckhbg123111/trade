package main.java.app.backtest;

import main.java.app.config.AppConfig;
import main.java.app.marketdata.MarketDataService;
import main.java.app.marketdata.Bar;
import main.java.app.execution.ExecutionEngine;

import java.io.BufferedReader;
import java.io.FileReader;
import java.util.logging.Logger;

public class BacktestEngine {
    private static final Logger log = Logger.getLogger(BacktestEngine.class.getName());
    private final AppConfig config;
    private final MarketDataService marketData;
    private final ExecutionEngine executionEngine;

    public BacktestEngine(AppConfig config, MarketDataService marketData, ExecutionEngine executionEngine) {
        this.config = config;
        this.marketData = marketData;
        this.executionEngine = executionEngine;
    }

    public void run(String symbol, String csvPath) {
        log.info("Backtest start: symbol=" + symbol + ", csv=" + csvPath);
        long count = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(csvPath))) {
            String line;
            boolean headerSkipped = false;
            while ((line = br.readLine()) != null) {
                if (!headerSkipped) { headerSkipped = true; continue; }
                String[] p = line.split(",");
                if (p.length < 7) continue;
                long openTime = Long.parseLong(p[0]);
                double open = Double.parseDouble(p[1]);
                double high = Double.parseDouble(p[2]);
                double low = Double.parseDouble(p[3]);
                double close = Double.parseDouble(p[4]);
                double volume = Double.parseDouble(p[5]);
                long closeTime = Long.parseLong(p[6]);
                Bar bar = new Bar(openTime, open, high, low, close, volume, closeTime);
                marketData.publishBar(symbol, bar);
                count++;
            }
            log.info("Backtest finished. bars=" + count);
        } catch (Exception e) {
            log.severe("Backtest error: " + e.getMessage());
        }
    }
}


