package main.java.app.indicators;

public class Atr {
    private final int period;
    private double value;
    private boolean initialized = false;
    private double prevClose = Double.NaN;

    public Atr(int period) {
        if (period <= 0) throw new IllegalArgumentException("period > 0");
        this.period = period;
    }

    public double update(double high, double low, double close) {
        double tr;
        if (Double.isNaN(prevClose)) {
            tr = high - low;
        } else {
            double a = high - low;
            double b = Math.abs(high - prevClose);
            double c = Math.abs(low - prevClose);
            tr = Math.max(a, Math.max(b, c));
        }

        if (!initialized) {
            value = tr;
            initialized = true;
        } else {
            double k = 1.0 / period;
            value = value + k * (tr - value);
        }

        prevClose = close;
        return value;
    }

    public double getValue() { return value; }
    public boolean isInitialized() { return initialized; }
}


