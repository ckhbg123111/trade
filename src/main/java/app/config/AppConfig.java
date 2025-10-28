package main.java.app.config;

import java.util.List;

public class AppConfig {
    private Exchange exchange;
    private List<String> symbols;
    private Strategy strategy;
    private Risk risk;
    private Execution execution;
    private Storage storage;
    private App app = new App();

    public Exchange getExchange() { return exchange; }
    public void setExchange(Exchange exchange) { this.exchange = exchange; }

    public List<String> getSymbols() { return symbols; }
    public void setSymbols(List<String> symbols) { this.symbols = symbols; }

    public Strategy getStrategy() { return strategy; }
    public void setStrategy(Strategy strategy) { this.strategy = strategy; }

    public Risk getRisk() { return risk; }
    public void setRisk(Risk risk) { this.risk = risk; }

    public Execution getExecution() { return execution; }
    public void setExecution(Execution execution) { this.execution = execution; }

    public Storage getStorage() { return storage; }
    public void setStorage(Storage storage) { this.storage = storage; }

    public App getApp() { return app; }
    public void setApp(App app) { this.app = app; }

    public static class Exchange {
        private String name;
        private String apiKeyRef;
        private String secretRef;
        private long recvWindowMs = 5000;
        private String baseUrl;
        private String wsUrl;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getApiKeyRef() { return apiKeyRef; }
        public void setApiKeyRef(String apiKeyRef) { this.apiKeyRef = apiKeyRef; }
        public String getSecretRef() { return secretRef; }
        public void setSecretRef(String secretRef) { this.secretRef = secretRef; }
        public long getRecvWindowMs() { return recvWindowMs; }
        public void setRecvWindowMs(long recvWindowMs) { this.recvWindowMs = recvWindowMs; }
        public String getBaseUrl() { return baseUrl; }
        public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
        public String getWsUrl() { return wsUrl; }
        public void setWsUrl(String wsUrl) { this.wsUrl = wsUrl; }
    }

    public static class Strategy {
        private Trend trend = new Trend();
        public Trend getTrend() { return trend; }
        public void setTrend(Trend trend) { this.trend = trend; }
    }

    public static class Trend {
        private int emaFast = 21;
        private int emaSlow = 55;
        private double atrMultStop = 2.0;
        private double rrMin = 1.5;

        public int getEmaFast() { return emaFast; }
        public void setEmaFast(int emaFast) { this.emaFast = emaFast; }
        public int getEmaSlow() { return emaSlow; }
        public void setEmaSlow(int emaSlow) { this.emaSlow = emaSlow; }
        public double getAtrMultStop() { return atrMultStop; }
        public void setAtrMultStop(double atrMultStop) { this.atrMultStop = atrMultStop; }
        public double getRrMin() { return rrMin; }
        public void setRrMin(double rrMin) { this.rrMin = rrMin; }
    }

    public static class Risk {
        private double maxRiskPerTradePct = 0.5;
        private double maxDailyLossPct = 2.0;
        private double maxPositionPct = 20.0;
        private int leverage = 3;
        private int maintenanceMarginBuffPct = 30;
        private int cooldownMin = 3;
        private boolean reduceOnlyDuringFundingWindow = true;

        public double getMaxRiskPerTradePct() { return maxRiskPerTradePct; }
        public void setMaxRiskPerTradePct(double v) { this.maxRiskPerTradePct = v; }
        public double getMaxDailyLossPct() { return maxDailyLossPct; }
        public void setMaxDailyLossPct(double v) { this.maxDailyLossPct = v; }
        public double getMaxPositionPct() { return maxPositionPct; }
        public void setMaxPositionPct(double v) { this.maxPositionPct = v; }
        public int getLeverage() { return leverage; }
        public void setLeverage(int leverage) { this.leverage = leverage; }
        public int getMaintenanceMarginBuffPct() { return maintenanceMarginBuffPct; }
        public void setMaintenanceMarginBuffPct(int v) { this.maintenanceMarginBuffPct = v; }
        public int getCooldownMin() { return cooldownMin; }
        public void setCooldownMin(int cooldownMin) { this.cooldownMin = cooldownMin; }
        public boolean isReduceOnlyDuringFundingWindow() { return reduceOnlyDuringFundingWindow; }
        public void setReduceOnlyDuringFundingWindow(boolean v) { this.reduceOnlyDuringFundingWindow = v; }
    }

    public static class Execution {
        private double maxSlippagePct = 0.03;
        private int priceProtectionBps = 3;
        private int orderTtlSec = 10;
        private String workingType = "MARK_PRICE";
        private String timeInForce = "IOC";
        private boolean postOnly = false;

        public double getMaxSlippagePct() { return maxSlippagePct; }
        public void setMaxSlippagePct(double v) { this.maxSlippagePct = v; }
        public int getPriceProtectionBps() { return priceProtectionBps; }
        public void setPriceProtectionBps(int v) { this.priceProtectionBps = v; }
        public int getOrderTtlSec() { return orderTtlSec; }
        public void setOrderTtlSec(int v) { this.orderTtlSec = v; }
        public String getWorkingType() { return workingType; }
        public void setWorkingType(String workingType) { this.workingType = workingType; }
        public String getTimeInForce() { return timeInForce; }
        public void setTimeInForce(String timeInForce) { this.timeInForce = timeInForce; }
        public boolean isPostOnly() { return postOnly; }
        public void setPostOnly(boolean postOnly) { this.postOnly = postOnly; }
    }

    public static class Storage {
        private String type = "H2";
        private String url = "jdbc:h2:file:./data/trade;MODE=MySQL";
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getUrl() { return url; }
        public void setUrl(String url) { this.url = url; }
    }

    public static class App {
        private String mode = "paper"; // paper|live|backtest
        public String getMode() { return mode; }
        public void setMode(String mode) { this.mode = mode; }
    }
}


