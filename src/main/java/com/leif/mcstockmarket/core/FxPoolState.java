package com.leif.mcstockmarket.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class FxPoolState {
    public static final int MAX_HISTORY = 240;
    public static final double DECAY_FACTOR = 0.92;
    public static final double OVER_CAP_IMPACT_TAX = 0.05;

    public enum LiquidityLevel {
        ABUNDANT("fx.mc_stock_market.status.abundant"),
        BALANCED("fx.mc_stock_market.status.balanced"),
        TIGHT("fx.mc_stock_market.status.tight");

        private final String translationKey;

        LiquidityLevel(String translationKey) {
            this.translationKey = translationKey;
        }

        public String getTranslationKey() {
            return translationKey;
        }
    }

    public record FxQuote(double totalCr, double avgRatePerUnit, double finalImbalance, int unitsOverSoftCap) {}

    private final FxPair pair;
    private double imbalance;
    private double prevSpotRate;
    private final Deque<Candle> history = new ArrayDeque<>();

    public FxPoolState(FxPair pair) {
        this.pair = pair;
        this.imbalance = 0.0;
        this.prevSpotRate = pair.getDefaultBaseRate();
        this.history.addLast(Candle.singlePoint(this.prevSpotRate, 0L));
    }

    public FxPair getPair() {
        return pair;
    }

    public double getImbalance() {
        return imbalance;
    }

    public void setImbalance(double imbalance) {
        if (Double.isFinite(imbalance)) {
            double clampBound = pair.getScale() * 20.0;
            this.imbalance = Math.max(-clampBound, Math.min(clampBound, imbalance));
        }
    }

    public double getPrevSpotRate() {
        return prevSpotRate;
    }

    public void setPrevSpotRate(double prevSpotRate) {
        this.prevSpotRate = Double.isFinite(prevSpotRate) && prevSpotRate > 0.0 ? prevSpotRate : pair.getDefaultBaseRate();
    }

    public double computeSpotRate(double imbalanceValue, double coeff, EngineConfig cfg) {
        double base = cfg.getBaseRate(pair);
        double exponent = -coeff * (imbalanceValue / pair.getScale());
        exponent = Math.max(-20.0, Math.min(20.0, exponent));
        double raw = base * Math.exp(exponent);
        return clamp(raw, pair.getMinRate(), pair.getMaxRate());
    }

    public double getCurrentSpotRate(EngineConfig cfg) {
        return computeSpotRate(this.imbalance, pair.getImpactCoeff(), cfg);
    }

    public double getCurrentBidRate(EngineConfig cfg) {
        double mid = computeSpotRate(this.imbalance + 0.5, pair.getImpactCoeff(), cfg);
        return mid * (1.0 - pair.getDepositFee());
    }

    public double getCurrentAskRate(EngineConfig cfg) {
        double mid = computeSpotRate(this.imbalance - 0.5, pair.getImpactCoeff(), cfg);
        return mid * (1.0 + pair.getWithdrawFee());
    }

    public double getSpreadPercent(EngineConfig cfg) {
        double bid = getCurrentBidRate(cfg);
        double ask = getCurrentAskRate(cfg);
        double spot = getCurrentSpotRate(cfg);
        return spot > 0.0 ? (ask - bid) / spot : 0.0;
    }

    public double getChange24hPercent(EngineConfig cfg) {
        double current = getCurrentSpotRate(cfg);
        if (history.isEmpty()) {
            return 0.0;
        }
        double ref = history.peekFirst().close();
        return ref > 0.0 ? (current - ref) / ref : 0.0;
    }

    public LiquidityLevel getLiquidityLevel() {
        double ratio = imbalance / pair.getScale();
        if (ratio >= 0.35) {
            return LiquidityLevel.ABUNDANT;
        }
        if (ratio <= -0.35) {
            return LiquidityLevel.TIGHT;
        }
        return LiquidityLevel.BALANCED;
    }

    /**
     * Quotes depositing {@code quantity} gems into CR with per-unit stepped slippage and daily soft-cap surcharge.
     * Uses midpoint integration so immediate deposit+withdraw round-trips are strictly loss-making.
     */
    public FxQuote quoteDeposit(int quantity, int alreadyDepositedToday, EngineConfig cfg) {
        if (quantity <= 0) {
            return new FxQuote(0.0, 0.0, this.imbalance, 0);
        }
        int softCap = cfg.getDailySoftCap(pair);
        double simImbalance = this.imbalance;
        double totalCr = 0.0;
        int overCapCount = 0;

        for (int i = 0; i < quantity; i++) {
            boolean overCap = (alreadyDepositedToday + i) >= softCap;
            double coeff = pair.getImpactCoeff();
            double extraTax = 0.0;
            if (overCap) {
                overCapCount++;
                if (simImbalance >= 0.0) {
                    coeff *= 2.0;
                }
                extraTax = OVER_CAP_IMPACT_TAX;
            }
            double unitSpot = computeSpotRate(simImbalance + 0.5, coeff, cfg);
            double unitBid = unitSpot * Math.max(0.1, 1.0 - pair.getDepositFee() - extraTax);
            totalCr += unitBid;
            simImbalance += 1.0;
        }
        return new FxQuote(totalCr, totalCr / quantity, simImbalance, overCapCount);
    }

    /**
     * Quotes withdrawing {@code quantity} gems by paying CR with per-unit stepped slippage.
     */
    public FxQuote quoteWithdraw(int quantity, EngineConfig cfg) {
        if (quantity <= 0) {
            return new FxQuote(0.0, 0.0, this.imbalance, 0);
        }
        double simImbalance = this.imbalance;
        double totalCr = 0.0;

        for (int i = 0; i < quantity; i++) {
            double unitSpot = computeSpotRate(simImbalance - 0.5, pair.getImpactCoeff(), cfg);
            double unitAsk = unitSpot * (1.0 + pair.getWithdrawFee());
            totalCr += unitAsk;
            simImbalance -= 1.0;
        }
        return new FxQuote(totalCr, totalCr / quantity, simImbalance, 0);
    }

    public FxQuote executeDeposit(int quantity, int alreadyDepositedToday, EngineConfig cfg) {
        FxQuote quote = quoteDeposit(quantity, alreadyDepositedToday, cfg);
        setImbalance(quote.finalImbalance());
        return quote;
    }

    public FxQuote executeWithdraw(int quantity, EngineConfig cfg) {
        FxQuote quote = quoteWithdraw(quantity, cfg);
        setImbalance(quote.finalImbalance());
        return quote;
    }

    public void settleCycle(double safeHavenDelta, long tick, EngineConfig cfg) {
        settleCycle(safeHavenDelta, 0.0, tick, cfg);
    }

    public void settleCycle(double safeHavenDelta, double organicMacroDelta, long tick, EngineConfig cfg) {
        double open = getCurrentSpotRate(cfg);
        this.prevSpotRate = open;
        setImbalance(this.imbalance * DECAY_FACTOR + safeHavenDelta + organicMacroDelta);
        double close = getCurrentSpotRate(cfg);
        double wickPad = Math.max(0.002 * open, Math.abs(close - open) * 0.35);
        double high = Math.min(pair.getMaxRate(), Math.max(open, close) + wickPad);
        double low = Math.max(pair.getMinRate(), Math.min(open, close) - wickPad);
        appendCandle(new Candle(open, high, low, close, Math.abs(safeHavenDelta) + Math.abs(organicMacroDelta), tick));
    }

    public Deque<Candle> getHistory() {
        return history;
    }

    public void appendCandle(Candle candle) {
        history.addLast(candle);
        while (history.size() > MAX_HISTORY) {
            history.removeFirst();
        }
    }

    public void updateLiveFormingCandle(double liveRate, long tick) {
        if (history.isEmpty()) {
            history.addLast(Candle.singlePoint(liveRate, tick));
            return;
        }
        Candle last = history.removeLast();
        double h = Math.min(pair.getMaxRate(), Math.max(last.high(), liveRate));
        double l = Math.max(pair.getMinRate(), Math.min(last.low(), liveRate));
        history.addLast(new Candle(last.open(), h, l, liveRate, last.volume(), tick));
    }

    public List<Candle> getRecentHistory(int limit) {
        List<Candle> all = new ArrayList<>(history);
        if (all.size() <= limit) {
            return all;
        }
        return new ArrayList<>(all.subList(all.size() - limit, all.size()));
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }
}
