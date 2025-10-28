package main.java.app.indicators;

public class Ema {
    private final int period;
    private final double k;
    private boolean initialized = false;
    private double value;

    public Ema(int period) {
        if (period <= 0) throw new IllegalArgumentException("period > 0");
        this.period = period;
        this.k = 2.0 / (period + 1);
    }

    public double update(double price) {
        if (!initialized) {
            value = price;
            initialized = true;
        } else {
            value = price * k + value * (1 - k);
        }
        return value;
    }

    public boolean isInitialized() { return initialized; }
    public double getValue() { return value; }
    public int getPeriod() { return period; }
}


