package com.leif.mcstockmarket.core;

public enum TraderRank {
    LEEK(0, 0.0, 1000.0, 3, 1.0, 2, false, false, "rank.mc_stock_market.leek"),
    SHORT_TERM(1, 5_000.0, 3_000.0, 5, 0.9, 3, false, false, "rank.mc_stock_market.short_term"),
    WOLF(2, 25_000.0, 10_000.0, 8, 0.8, 5, true, false, "rank.mc_stock_market.wolf"),
    WHALE(3, 100_000.0, 30_000.0, 12, 0.7, 5, true, true, "rank.mc_stock_market.whale"),
    BUFFETT(4, 500_000.0, 100_000.0, Integer.MAX_VALUE, 0.5, 5, true, true, "rank.mc_stock_market.buffett");

    private final int level;
    private final double minNetProfit;
    private final double loanLimit;
    private final int maxActiveOrders;
    private final double sellTaxMultiplier;
    private final int maxLeverage;
    private final boolean unlockMa5;
    private final boolean unlockMa10;
    private final String translationKey;

    TraderRank(int level, double minNetProfit, double loanLimit, int maxActiveOrders,
               double sellTaxMultiplier, int maxLeverage, boolean unlockMa5, boolean unlockMa10,
               String translationKey) {
        this.level = level;
        this.minNetProfit = minNetProfit;
        this.loanLimit = loanLimit;
        this.maxActiveOrders = maxActiveOrders;
        this.sellTaxMultiplier = sellTaxMultiplier;
        this.maxLeverage = maxLeverage;
        this.unlockMa5 = unlockMa5;
        this.unlockMa10 = unlockMa10;
        this.translationKey = translationKey;
    }

    public int getLevel() {
        return level;
    }

    public double getMinNetProfit() {
        return minNetProfit;
    }

    public double getLoanLimit() {
        return loanLimit;
    }

    public int getMaxActiveOrders() {
        return maxActiveOrders;
    }

    public double getSellTaxMultiplier() {
        return sellTaxMultiplier;
    }

    public int getMaxLeverage() {
        return maxLeverage;
    }

    public boolean isUnlockMa5() {
        return unlockMa5;
    }

    public boolean isUnlockMa10() {
        return unlockMa10;
    }

    public String getTranslationKey() {
        return translationKey;
    }

    public static TraderRank forNetProfit(double netProfit) {
        TraderRank current = LEEK;
        for (TraderRank rank : values()) {
            if (netProfit >= rank.minNetProfit) {
                current = rank;
            }
        }
        return current;
    }
}
