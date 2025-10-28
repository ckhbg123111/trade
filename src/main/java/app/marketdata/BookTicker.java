package main.java.app.marketdata;

public class BookTicker {
    public final double bestBid;
    public final double bestBidQty;
    public final double bestAsk;
    public final double bestAskQty;
    public final long eventTime;

    public BookTicker(double bestBid, double bestBidQty, double bestAsk, double bestAskQty, long eventTime) {
        this.bestBid = bestBid;
        this.bestBidQty = bestBidQty;
        this.bestAsk = bestAsk;
        this.bestAskQty = bestAskQty;
        this.eventTime = eventTime;
    }
}


