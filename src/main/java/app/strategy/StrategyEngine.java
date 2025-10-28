package main.java.app.strategy;

import main.java.app.config.AppConfig;
import main.java.app.marketdata.MarketDataService;
import main.java.app.execution.ExecutionEngine;
import main.java.app.util.IdUtil;
import java.util.logging.Logger;
import java.util.HashMap;
import java.util.Map;
import main.java.app.marketdata.Bar;

public class StrategyEngine {
    private static final Logger log = Logger.getLogger(StrategyEngine.class.getName());

    private final AppConfig config;
    private final MarketDataService marketDataService;
    private final ExecutionEngine executionEngine;

    public StrategyEngine(AppConfig config, MarketDataService marketDataService, ExecutionEngine executionEngine) {
        this.config = config;
        this.marketDataService = marketDataService;
        this.executionEngine = executionEngine;
    }

    public void start() {
        log.info("StrategyEngine start");
        if (config.getSymbols() == null || config.getSymbols().isEmpty()) return;
        Map<String, TrendStrategy> map = new HashMap<>();
        for (String symbol : config.getSymbols()) {
            map.put(symbol, new TrendStrategy(config.getStrategy().getTrend()));
            marketDataService.registerBarListener(symbol, (Bar bar) -> {
                TrendStrategy strategy = map.get(symbol);
                TrendStrategy.Signal sig = strategy.onBar(bar.open, bar.high, bar.low, bar.close);
                if (sig.side != TrendStrategy.Signal.Side.FLAT) {
                    String side = sig.side == TrendStrategy.Signal.Side.LONG ? "BUY" : "SELL";
                    String cid = IdUtil.newClientOrderId("trend", side);
                    executionEngine.placeMarketOrder(symbol, side, 0.001, cid, sig.stopLoss, sig.takeProfit);
                }
                executionEngine.onBar(symbol, bar);
            });
        }
    }

    public void stop() {
        log.info("StrategyEngine stop");
    }
}


