package com.leif.mcstockmarket.core;

public record Candle(double open, double high, double low, double close, double volume, long tick) {
    public static Candle singlePoint(double price, long tick) {
        return new Candle(price, price, price, price, 0.0, tick);
    }
}
