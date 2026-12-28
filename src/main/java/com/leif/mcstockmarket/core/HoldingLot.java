package com.leif.mcstockmarket.core;

public class HoldingLot {
    private int shares;
    private double costPerShare;
    private long boughtTick;
    private long unlockTick;

    public HoldingLot(int shares, double costPerShare, long boughtTick, long unlockTick) {
        this.shares = Math.max(0, shares);
        this.costPerShare = Math.max(0.0, costPerShare);
        this.boughtTick = boughtTick;
        this.unlockTick = unlockTick;
    }

    public int getShares() {
        return shares;
    }

    public void setShares(int shares) {
        this.shares = Math.max(0, shares);
    }

    public double getCostPerShare() {
        return costPerShare;
    }

    public long getBoughtTick() {
        return boughtTick;
    }

    public long getUnlockTick() {
        return unlockTick;
    }

    public boolean isUnlocked(long currentTick) {
        return currentTick >= unlockTick;
    }
}
