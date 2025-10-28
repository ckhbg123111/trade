package main.java.app.config;

import java.util.Collections;

public class ConfigLoader {
    public static AppConfig load(String path) {
        // 简化：返回内置默认配置，后续再接入 YAML 解析器
        AppConfig cfg = new AppConfig();
        AppConfig.Exchange ex = new AppConfig.Exchange();
        ex.setName("BINANCE_FUTURES_USDT");
        ex.setApiKeyRef("env:BINANCE_API_KEY");
        ex.setSecretRef("env:BINANCE_API_SECRET");
        ex.setRecvWindowMs(5000);
        ex.setBaseUrl("https://fapi.binance.com");
        ex.setWsUrl("wss://fstream.binance.com");
        cfg.setExchange(ex);
        cfg.setSymbols(Collections.singletonList("BTCUSDT"));
        cfg.setStrategy(new AppConfig.Strategy());
        cfg.setRisk(new AppConfig.Risk());
        cfg.setExecution(new AppConfig.Execution());
        cfg.setStorage(new AppConfig.Storage());
        cfg.setApp(new AppConfig.App());
        return cfg;
    }
}


