package com.leif.mcstockmarket.core;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public enum StockId {
    DSM("DSM", false, 100.0, 60.0),
    IGS("IGS", false, 100.0, 40.0),
    BKC("BKC", false, 100.0, 50.0),
    EEX("EEX", false, 100.0, 40.0),
    VAG("VAG", false, 100.0, 50.0),
    RST("RST", false, 100.0, 45.0),
    ETF("ETF", true, 100.0, Double.MAX_VALUE);

    private final String code;
    private final boolean indexFund;
    private final double basePrice;
    private final double newsThreshold;

    StockId(String code, boolean indexFund, double basePrice, double newsThreshold) {
        this.code = code;
        this.indexFund = indexFund;
        this.basePrice = basePrice;
        this.newsThreshold = newsThreshold;
    }

    public String getCode() {
        return code;
    }

    public boolean isIndexFund() {
        return indexFund;
    }

    public double getBasePrice() {
        return basePrice;
    }

    public double getNewsThreshold() {
        return newsThreshold;
    }

    public String getNameTranslationKey() {
        return "stock.mc_stock_market." + code.toLowerCase(Locale.ROOT) + ".name";
    }

    public String getDescTranslationKey() {
        return "stock.mc_stock_market." + code.toLowerCase(Locale.ROOT) + ".desc";
    }

    public String getBuffTranslationKey() {
        return "stock.mc_stock_market." + code.toLowerCase(Locale.ROOT) + ".buff";
    }

    public static List<StockId> individualStocks() {
        return List.of(DSM, IGS, BKC, EEX, VAG, RST);
    }

    public static Optional<StockId> fromCode(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        return Arrays.stream(values()).filter(s -> s.code.equals(normalized)).findFirst();
    }
}
