package main.java.app.marketdata;

public class Bar {
    public final long openTime;
    public final double open;
    public final double high;
    public final double low;
    public final double close;
    public final double volume;
    public final long closeTime;

    public Bar(long openTime, double open, double high, double low, double close, double volume, long closeTime) {
        this.openTime = openTime;
        this.open = open;
        this.high = high;
        this.low = low;
        this.close = close;
        this.volume = volume;
        this.closeTime = closeTime;
    }
}


