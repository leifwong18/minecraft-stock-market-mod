package com.leif.mcstockmarket.core;

public record TradeRecord(
        long tick,
        String action,
        String symbol,
        int quantity,
        double unitPrice,
        double totalCr,
        double realizedPnl
) {}
