package com.leif.mcstockmarket.core;

/**
 * Pure-Java Redstone Signal Calculator for the Stock Redstone Sensor (v2.0.0):
 * - ABOVE:         15 when price >= threshold, else 0
 * - BELOW:         15 when price <= threshold, else 0
 * - CHANGE_ANALOG: linear 0..15 mapped across [-12%, +12%] daily change (-12%->0, 0%->7, +12%->15)
 * - MARKET_STATUS: 15 on Circuit Breaker, 10 on Macro Winter, 5 on Night Closure, 0 on normal open day
 */
public final class StockRedstoneSignalMath {
    public static final String MODE_ABOVE = "ABOVE";
    public static final String MODE_BELOW = "BELOW";
    public static final String MODE_CHANGE_ANALOG = "CHANGE_ANALOG";
    public static final String MODE_MARKET_STATUS = "MARKET_STATUS";

    private StockRedstoneSignalMath() {}

    public static String nextMode(String cur) {
        if (MODE_ABOVE.equalsIgnoreCase(cur)) return MODE_BELOW;
        if (MODE_BELOW.equalsIgnoreCase(cur)) return MODE_CHANGE_ANALOG;
        if (MODE_CHANGE_ANALOG.equalsIgnoreCase(cur)) return MODE_MARKET_STATUS;
        return MODE_ABOVE;
    }

    public static int computePower(double price, double changePct, boolean marketOpen,
                                   boolean circuitBreaker, boolean winterSeason,
                                   String mode, double threshold) {
        String m = mode != null ? mode.toUpperCase() : MODE_ABOVE;
        return switch (m) {
            case MODE_ABOVE -> (price + 1e-6 >= threshold) ? 15 : 0;
            case MODE_BELOW -> (price - 1e-6 <= threshold) ? 15 : 0;
            case MODE_CHANGE_ANALOG -> {
                double clamped = Math.max(-0.12, Math.min(0.12, changePct));
                int level = (int) Math.round(((clamped + 0.12) / 0.24) * 15.0);
                yield Math.max(0, Math.min(15, level));
            }
            case MODE_MARKET_STATUS -> {
                if (circuitBreaker) yield 15;
                if (winterSeason) yield 10;
                if (!marketOpen) yield 5;
                yield 0;
            }
            default -> 0;
        };
    }
}
