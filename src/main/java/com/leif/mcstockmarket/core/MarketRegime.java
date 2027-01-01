package com.leif.mcstockmarket.core;

import java.util.Random;

/**
 * Dynamic market trend regimes with amplified drift & volatility multipliers for exciting live swings.
 */
public enum MarketRegime {
    SIDEWAYS(0.001, 1.0, 0.22),
    SLOW_BULL(0.016, 1.15, 0.27),
    SLOW_BEAR(-0.012, 1.15, 0.19),
    CRAZY_BULL(0.034, 1.50, 0.17),
    CRASH_PANIC(-0.026, 1.50, 0.15);

    private final double drift;
    private final double volatilityMultiplier;
    private final double probability;

    MarketRegime(double drift, double volatilityMultiplier, double probability) {
        this.drift = drift;
        this.volatilityMultiplier = volatilityMultiplier;
        this.probability = probability;
    }

    public double getDrift() {
        return drift;
    }

    public double getVolatilityMultiplier() {
        return volatilityMultiplier;
    }

    public double getProbability() {
        return probability;
    }

    public static MarketRegime pickRandom(Random random) {
        double r = random.nextDouble();
        double cumulative = 0.0;
        for (MarketRegime regime : values()) {
            cumulative += regime.probability;
            if (r < cumulative) {
                return regime;
            }
        }
        return SIDEWAYS;
    }
}
