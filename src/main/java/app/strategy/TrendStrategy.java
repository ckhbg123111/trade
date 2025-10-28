package main.java.app.strategy;

import main.java.app.config.AppConfig;
import main.java.app.indicators.Atr;
import main.java.app.indicators.Ema;

public class TrendStrategy {
    private final AppConfig.Trend cfg;
    private final Ema emaFast;
    private final Ema emaSlow;
    private final Atr atr;

    public static class Signal {
        public enum Side { LONG, SHORT, FLAT }
        public final Side side;
        public final Double stopLoss;
        public final Double takeProfit;
        public Signal(Side side, Double stopLoss, Double takeProfit) {
            this.side = side;
            this.stopLoss = stopLoss;
            this.takeProfit = takeProfit;
        }
    }

    public TrendStrategy(AppConfig.Trend cfg) {
        this.cfg = cfg;
        this.emaFast = new Ema(cfg.getEmaFast());
        this.emaSlow = new Ema(cfg.getEmaSlow());
        this.atr = new Atr(Math.max(14, Math.max(cfg.getEmaFast(), cfg.getEmaSlow())/2));
    }

    public Signal onBar(double open, double high, double low, double close) {
        double f = emaFast.update(close);
        double s = emaSlow.update(close);
        double a = atr.update(high, low, close);

        if (!emaFast.isInitialized() || !emaSlow.isInitialized() || !atr.isInitialized()) {
            return new Signal(Signal.Side.FLAT, null, null);
        }

        // 触发：EMA 快线 上穿/下穿 慢线
        if (f > s) {
            double stop = close - cfg.getAtrMultStop() * a;
            Double tp = close + cfg.getAtrMultStop() * a * cfg.getRrMin();
            return new Signal(Signal.Side.LONG, stop, tp);
        } else if (f < s) {
            double stop = close + cfg.getAtrMultStop() * a;
            Double tp = close - cfg.getAtrMultStop() * a * cfg.getRrMin();
            return new Signal(Signal.Side.SHORT, stop, tp);
        }
        return new Signal(Signal.Side.FLAT, null, null);
    }
}


