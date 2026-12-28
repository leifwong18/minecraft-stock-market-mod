package com.leif.mcstockmarket.core;

import java.util.UUID;

/**
 * Leveraged Long / Short FX Futures Contract (EMR/CR, DIA/CR, NET/CR) traded purely in CR.
 */
public class FxPosition {
    private final UUID positionId;
    private final FxPair pair;
    private final boolean isShort;
    private final int units;
    private final int leverage;
    private final double entryRate;
    private final double margin;
    private final long openedTick;

    public FxPosition(UUID positionId, FxPair pair, boolean isShort, int units, int leverage,
                      double entryRate, double margin, long openedTick) {
        this.positionId = positionId;
        this.pair = pair;
        this.isShort = isShort;
        this.units = units;
        this.leverage = Math.max(1, leverage);
        this.entryRate = entryRate;
        this.margin = margin;
        this.openedTick = openedTick;
    }

    public UUID getPositionId() { return positionId; }
    public FxPair getPair() { return pair; }
    public boolean isShort() { return isShort; }
    public int getUnits() { return units; }
    public int getLeverage() { return leverage; }
    public double getEntryRate() { return entryRate; }
    public double getMargin() { return margin; }
    public long getOpenedTick() { return openedTick; }

    public double computeUnrealizedPnl(double currentSpotRate) {
        double diff = isShort ? (entryRate - currentSpotRate) : (currentSpotRate - entryRate);
        return diff * units;
    }

    public boolean shouldForceLiquidate(double currentSpotRate) {
        return computeUnrealizedPnl(currentSpotRate) <= -0.85 * margin;
    }
}
