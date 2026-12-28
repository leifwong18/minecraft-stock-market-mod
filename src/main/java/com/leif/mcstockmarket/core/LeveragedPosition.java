package com.leif.mcstockmarket.core;

import java.util.UUID;

public class LeveragedPosition {
    private final UUID positionId;
    private final StockId stockId;
    private final boolean isShort;
    private final int shares;
    private final int leverage;
    private final double entryPrice;
    private final double margin;
    private final long openedTick;

    public LeveragedPosition(UUID positionId, StockId stockId, boolean isShort, int shares, int leverage,
                             double entryPrice, double margin, long openedTick) {
        this.positionId = positionId;
        this.stockId = stockId;
        this.isShort = isShort;
        this.shares = shares;
        this.leverage = Math.max(1, leverage);
        this.entryPrice = entryPrice;
        this.margin = margin;
        this.openedTick = openedTick;
    }

    public UUID getPositionId() {
        return positionId;
    }

    public StockId getStockId() {
        return stockId;
    }

    public boolean isShort() {
        return isShort;
    }

    public int getShares() {
        return shares;
    }

    public int getLeverage() {
        return leverage;
    }

    public double getEntryPrice() {
        return entryPrice;
    }

    public double getMargin() {
        return margin;
    }

    public long getOpenedTick() {
        return openedTick;
    }

    public double computeUnrealizedPnl(double currentPrice) {
        double diff = isShort ? (entryPrice - currentPrice) : (currentPrice - entryPrice);
        return diff * shares;
    }

    /**
     * Triggers forced liquidation when loss reaches >= 85% of margin.
     */
    public boolean shouldForceLiquidate(double currentPrice) {
        double pnl = computeUnrealizedPnl(currentPrice);
        return pnl <= -0.85 * margin;
    }
}
