package main.java.app.marketdata;

public class MarkPrice {
    public final double markPrice;
    public final Double fundingRate; // 可能为空
    public final long eventTime;

    public MarkPrice(double markPrice, Double fundingRate, long eventTime) {
        this.markPrice = markPrice;
        this.fundingRate = fundingRate;
        this.eventTime = eventTime;
    }
}


