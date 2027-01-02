package com.leif.mcstockmarket.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class StockState {
    public static final int MAX_HISTORY = 240;
    public static final double MIN_PRICE = 5.0;

    private final StockId id;
    private double price;
    private double prevPrice;
    private double sentiment;
    private MarketRegime regime;
    private int regimeCyclesRemaining;
    private boolean stStatus;
    private int belowStThresholdCycles;
    private int belowBankruptcyThresholdCycles;
    private double currentCycleVolume;
    private double weeklyEventScore;
    private double overnightSentiment;
    private double dayOpenPrice;
    private int boardDefenseDays;
    private int buybackBufferDays;
    private double valuationBoostPct;
    private final Deque<Double> recentWeeklyScores = new ArrayDeque<>();
    private final Deque<Candle> history = new ArrayDeque<>();

    public StockState(StockId id) {
        this.id = id;
        this.price = id.getBasePrice();
        this.prevPrice = id.getBasePrice();
        this.dayOpenPrice = id.getBasePrice();
        this.sentiment = 0.0;
        this.overnightSentiment = 0.0;
        this.boardDefenseDays = 0;
        this.buybackBufferDays = 0;
        this.valuationBoostPct = 0.0;
        this.regime = MarketRegime.SIDEWAYS;
        this.regimeCyclesRemaining = 15;
        this.stStatus = false;
        this.belowStThresholdCycles = 0;
        this.belowBankruptcyThresholdCycles = 0;
        this.currentCycleVolume = 0.0;
        this.weeklyEventScore = 0.0;
        this.history.addLast(Candle.singlePoint(this.price, 0L));
    }

    public StockId getId() {
        return id;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        double safe = Double.isFinite(price) ? Math.max(MIN_PRICE, price) : id.getBasePrice();
        this.price = safe;
    }

    public double getPrevPrice() {
        return prevPrice;
    }

    public void setPrevPrice(double prevPrice) {
        this.prevPrice = Double.isFinite(prevPrice) && prevPrice > 0.0 ? prevPrice : this.price;
    }

    public double getChangePercent() {
        if (prevPrice <= 0.0) {
            return 0.0;
        }
        return (price - prevPrice) / prevPrice;
    }

    public double getSentiment() {
        return sentiment;
    }

    public void setSentiment(double sentiment) {
        this.sentiment = Double.isFinite(sentiment) ? sentiment : 0.0;
    }

    public void addSentiment(double delta) {
        if (Double.isFinite(delta)) {
            this.sentiment = Math.max(-500.0, Math.min(500.0, this.sentiment + delta));
        }
    }

    public double getOvernightSentiment() { return overnightSentiment; }
    public void setOvernightSentiment(double v) { this.overnightSentiment = Double.isFinite(v) ? Math.max(-300.0, Math.min(300.0, v)) : 0.0; }
    public void addOvernightSentiment(double delta) { if (Double.isFinite(delta)) setOvernightSentiment(this.overnightSentiment + delta); }

    public double getDayOpenPrice() { return dayOpenPrice > 0.0 ? dayOpenPrice : price; }
    public void setDayOpenPrice(double v) { this.dayOpenPrice = Double.isFinite(v) && v > 0.0 ? Math.max(MIN_PRICE, v) : this.price; }

    public int getBoardDefenseDays() { return boardDefenseDays; }
    public void setBoardDefenseDays(int days) { this.boardDefenseDays = Math.max(0, days); }

    public int getBuybackBufferDays() { return buybackBufferDays; }
    public void setBuybackBufferDays(int days) { this.buybackBufferDays = Math.max(0, days); }

    public double getValuationBoostPct() { return valuationBoostPct; }
    public void setValuationBoostPct(double pct) { this.valuationBoostPct = Double.isFinite(pct) ? Math.max(-0.15, Math.min(0.15, pct)) : 0.0; }
    public void addValuationBoostPct(double delta) { if (Double.isFinite(delta)) setValuationBoostPct(this.valuationBoostPct + delta); }

    public double getEffectiveBasePrice() {
        return id.getBasePrice() * (1.0 + valuationBoostPct);
    }

    public MarketRegime getRegime() {
        return regime;
    }

    public void setRegime(MarketRegime regime) {
        this.regime = regime != null ? regime : MarketRegime.SIDEWAYS;
    }

    public int getRegimeCyclesRemaining() {
        return regimeCyclesRemaining;
    }

    public void setRegimeCyclesRemaining(int regimeCyclesRemaining) {
        this.regimeCyclesRemaining = Math.max(1, regimeCyclesRemaining);
    }

    public boolean isStStatus() {
        return stStatus;
    }

    public void setStStatus(boolean stStatus) {
        this.stStatus = stStatus;
        if (!stStatus) {
            this.belowBankruptcyThresholdCycles = 0;
        }
    }

    public int getBelowStThresholdCycles() {
        return belowStThresholdCycles;
    }

    public void setBelowStThresholdCycles(int belowStThresholdCycles) {
        this.belowStThresholdCycles = Math.max(0, belowStThresholdCycles);
    }

    public int getBelowBankruptcyThresholdCycles() {
        return belowBankruptcyThresholdCycles;
    }

    public void setBelowBankruptcyThresholdCycles(int belowBankruptcyThresholdCycles) {
        this.belowBankruptcyThresholdCycles = Math.max(0, belowBankruptcyThresholdCycles);
    }

    public double getCurrentCycleVolume() {
        return currentCycleVolume;
    }

    public void addVolume(double shares) {
        if (Double.isFinite(shares) && shares > 0) {
            this.currentCycleVolume += shares;
        }
    }

    public void resetCycleVolume() {
        this.currentCycleVolume = 0.0;
    }

    public double getWeeklyEventScore() {
        return weeklyEventScore;
    }

    public void setWeeklyEventScore(double weeklyEventScore) {
        this.weeklyEventScore = Double.isFinite(weeklyEventScore) ? weeklyEventScore : 0.0;
    }

    public void addWeeklyEventScore(double delta) {
        if (Double.isFinite(delta)) {
            this.weeklyEventScore += delta;
        }
    }

    public Deque<Double> getRecentWeeklyScores() {
        return recentWeeklyScores;
    }

    public double getExpectedWeeklyScore() {
        if (recentWeeklyScores.isEmpty()) {
            return 0.0;
        }
        double sum = 0.0;
        for (double v : recentWeeklyScores) {
            sum += v;
        }
        return sum / recentWeeklyScores.size();
    }

    public void pushWeeklyScoreHistory(double score) {
        recentWeeklyScores.addLast(score);
        while (recentWeeklyScores.size() > 4) {
            recentWeeklyScores.removeFirst();
        }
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

    /**
     * Smoothly updates the rightmost (currently forming) candle on each 1-second real-time micro-tick.
     */
    public void updateLiveFormingCandle(double livePrice, double volumeDelta, long tick) {
        if (history.isEmpty()) {
            history.addLast(Candle.singlePoint(livePrice, tick));
            return;
        }
        Candle last = history.removeLast();
        double h = Math.max(last.high(), livePrice);
        double l = Math.max(MIN_PRICE, Math.min(last.low(), livePrice));
        history.addLast(new Candle(last.open(), h, l, livePrice, last.volume() + Math.max(0.0, volumeDelta), tick));
    }

    public List<Candle> getRecentHistory(int limit) {
        List<Candle> all = new ArrayList<>(history);
        if (all.size() <= limit) {
            return all;
        }
        return new ArrayList<>(all.subList(all.size() - limit, all.size()));
    }

    public double[] computeMovingAverage(List<Candle> candles, int period) {
        double[] ma = new double[candles.size()];
        double runningSum = 0.0;
        for (int i = 0; i < candles.size(); i++) {
            runningSum += candles.get(i).close();
            if (i >= period) {
                runningSum -= candles.get(i - period).close();
            }
            int denom = Math.min(i + 1, period);
            ma[i] = runningSum / denom;
        }
        return ma;
    }
}
