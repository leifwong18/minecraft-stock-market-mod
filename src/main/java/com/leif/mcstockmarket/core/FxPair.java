package com.leif.mcstockmarket.core;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

public enum FxPair {
    EMR_CR("EMR/CR", "emerald", 10.0, 4.0, 22.0, 0.32, 256.0, 0.012, 0.015, 192),
    DIA_CR("DIA/CR", "diamond", 100.0, 50.0, 240.0, 0.28, 64.0, 0.010, 0.012, 48),
    NET_CR("NET/CR", "netherite", 800.0, 450.0, 1650.0, 0.25, 16.0, 0.010, 0.015, 12);

    private final String code;
    private final String alias;
    private final double defaultBaseRate;
    private final double minRate;
    private final double maxRate;
    private final double impactCoeff;
    private final double scale;
    private final double depositFee;
    private final double withdrawFee;
    private final int defaultDailySoftCap;

    FxPair(String code, String alias, double defaultBaseRate, double minRate, double maxRate,
           double impactCoeff, double scale, double depositFee, double withdrawFee, int defaultDailySoftCap) {
        this.code = code;
        this.alias = alias;
        this.defaultBaseRate = defaultBaseRate;
        this.minRate = minRate;
        this.maxRate = maxRate;
        this.impactCoeff = impactCoeff;
        this.scale = scale;
        this.depositFee = depositFee;
        this.withdrawFee = withdrawFee;
        this.defaultDailySoftCap = defaultDailySoftCap;
    }

    public String getCode() {
        return code;
    }

    public String getAlias() {
        return alias;
    }

    public double getDefaultBaseRate() {
        return defaultBaseRate;
    }

    public double getMinRate() {
        return minRate;
    }

    public double getMaxRate() {
        return maxRate;
    }

    public double getImpactCoeff() {
        return impactCoeff;
    }

    public double getScale() {
        return scale;
    }

    public double getDepositFee() {
        return depositFee;
    }

    public double getWithdrawFee() {
        return withdrawFee;
    }

    public int getDefaultDailySoftCap() {
        return defaultDailySoftCap;
    }

    public String getTranslationKey() {
        return "fx.mc_stock_market." + alias + ".name";
    }

    public static Optional<FxPair> fromInput(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        String norm = raw.trim().toLowerCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(p -> p.alias.equals(norm)
                        || p.code.toLowerCase(Locale.ROOT).equals(norm)
                        || p.name().toLowerCase(Locale.ROOT).equals(norm)
                        || (norm.equals("emr") && p == EMR_CR)
                        || (norm.equals("dia") && p == DIA_CR)
                        || (norm.equals("net") && p == NET_CR))
                .findFirst();
    }
}
