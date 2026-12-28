package com.leif.mcstockmarket.core;

import java.util.UUID;

public class LimitOrder {
    public enum OrderType {
        TAKE_PROFIT,
        STOP_LOSS
    }

    private final UUID orderId;
    private final StockId stockId;
    private final OrderType type;
    private final double targetPrice;
    private final int shares;
    private final long createdTick;

    public LimitOrder(UUID orderId, StockId stockId, OrderType type, double targetPrice, int shares, long createdTick) {
        this.orderId = orderId;
        this.stockId = stockId;
        this.type = type;
        this.targetPrice = targetPrice;
        this.shares = shares;
        this.createdTick = createdTick;
    }

    public UUID getOrderId() {
        return orderId;
    }

    public StockId getStockId() {
        return stockId;
    }

    public OrderType getType() {
        return type;
    }

    public double getTargetPrice() {
        return targetPrice;
    }

    public int getShares() {
        return shares;
    }

    public long getCreatedTick() {
        return createdTick;
    }

    public boolean shouldTrigger(double currentPrice) {
        return switch (type) {
            case TAKE_PROFIT -> currentPrice >= targetPrice;
            case STOP_LOSS -> currentPrice <= targetPrice;
        };
    }
}
