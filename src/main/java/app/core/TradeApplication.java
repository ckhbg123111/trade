package main.java.app.core;

import main.java.app.config.AppConfig;
import main.java.app.execution.ExecutionEngine;
import main.java.app.marketdata.MarketDataService;
import main.java.app.strategy.StrategyEngine;
import main.java.app.backtest.BacktestEngine;
import main.java.app.monitoring.MonitoringService;
import main.java.app.storage.StorageService;
import java.util.logging.Logger;

public class TradeApplication {
    private static final Logger log = Logger.getLogger(TradeApplication.class.getName());

    private final AppConfig config;
    private final AppMode mode;
    private MonitoringService monitoringService;
    private StorageService storageService;

    public TradeApplication(AppConfig config, AppMode mode) {
        this.config = config;
        this.mode = mode;
    }

    public void start() {
        log.info("Bootstrapping components...");
        monitoringService = new MonitoringService();
        storageService = new StorageService(config);
        storageService.init();

        MarketDataService marketData = new MarketDataService(config);
        ExecutionEngine execution = new ExecutionEngine(config, mode, monitoringService, storageService);
        StrategyEngine strategy = new StrategyEngine(config, marketData, execution);

        marketData.start();
        strategy.start();

        if (mode == AppMode.BACKTEST) {
            BacktestEngine backtest = new BacktestEngine(config, marketData, execution);
            String symbol = config.getSymbols().get(0);
            // 期望 CSV 列：openTime,open,high,low,close,volume,closeTime
            backtest.run(symbol, "data/" + symbol + "-1m.csv");
        }

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                log.info("Shutting down...");
                strategy.stop();
                marketData.stop();
                execution.stop();
            } catch (Exception e) {
                log.severe("Shutdown error: " + e.getMessage());
            }
        }));
    }
}


