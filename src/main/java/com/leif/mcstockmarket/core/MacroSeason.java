package com.leif.mcstockmarket.core;

/**
 * World-level 4-Season Macro Economy Cycle (v1.9.0):
 * Cycles across the entire server every 3-4 Minecraft days, harmonizing stock drift/volatility,
 * commercial loan interest rates, and CR Vending Machine sell/buyback pricing!
 */
public enum MacroSeason {
    RECOVERY("recovery", 3, +0.0035, 1.00, 1.00, 1.00, 1.00, 0xFF34D399),
    BOOM("boom",         4, +0.0075, 1.08, 0.80, 1.08, 1.15, 0xFFFACC15),
    BUBBLE("bubble",     3, +0.0040, 1.32, 1.30, 1.20, 1.05, 0xFFF97316),
    WINTER("winter",     3, -0.0065, 1.15, 1.25, 0.82, 0.92, 0xFF60A5FA);

    private final String id;
    private final int durationDays;
    private final double driftBonus;
    private final double volatilityMultiplier;
    private final double loanInterestMultiplier;
    private final double vendingSellMultiplier;
    private final double vendingBuybackMultiplier;
    private final int accentArgb;

    MacroSeason(String id, int durationDays, double driftBonus, double volatilityMultiplier,
                double loanInterestMultiplier, double vendingSellMultiplier, double vendingBuybackMultiplier,
                int accentArgb) {
        this.id = id;
        this.durationDays = durationDays;
        this.driftBonus = driftBonus;
        this.volatilityMultiplier = volatilityMultiplier;
        this.loanInterestMultiplier = loanInterestMultiplier;
        this.vendingSellMultiplier = vendingSellMultiplier;
        this.vendingBuybackMultiplier = vendingBuybackMultiplier;
        this.accentArgb = accentArgb;
    }

    public String getId() { return id; }
    public int getDurationDays() { return durationDays; }
    public double getDriftBonus() { return driftBonus; }
    public double getVolatilityMultiplier() { return volatilityMultiplier; }
    public double getLoanInterestMultiplier() { return loanInterestMultiplier; }
    public double getVendingSellMultiplier() { return vendingSellMultiplier; }
    public double getVendingBuybackMultiplier() { return vendingBuybackMultiplier; }
    public int getAccentArgb() { return accentArgb; }

    public String getNameTranslationKey() {
        return "macro.mc_stock_market.season." + id;
    }

    public String getDescTranslationKey() {
        return "macro.mc_stock_market.season." + id + ".desc";
    }

    public MacroSeason next() {
        MacroSeason[] all = values();
        return all[(ordinal() + 1) % all.length];
    }

    public static MacroSeason byId(String id) {
        if (id == null) return RECOVERY;
        for (MacroSeason s : values()) {
            if (s.id.equalsIgnoreCase(id.trim())) return s;
        }
        return RECOVERY;
    }
}
