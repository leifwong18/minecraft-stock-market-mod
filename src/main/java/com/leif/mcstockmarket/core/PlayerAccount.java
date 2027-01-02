package com.leif.mcstockmarket.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class PlayerAccount {
    public static final int MAX_TRADE_RECORDS = 20;
    public static final int MAX_OFFLINE_MESSAGES = 20;

    private final UUID playerId;
    private String lastKnownName;
    private double balance;
    private double realizedPnl;
    private long penaltyTaxUntilTick;
    private long lastDailyResetDay;
    private int lastBrokerTipCycle;
    private boolean receivedGuideBook;

    private final Map<StockId, List<HoldingLot>> holdings = new EnumMap<>(StockId.class);
    private final Map<FxPair, Integer> dailyFxDeposits = new EnumMap<>(FxPair.class);
    private final Map<StockId, Integer> dailySupplyDeliveries = new EnumMap<>(StockId.class);
    private final List<LimitOrder> orders = new ArrayList<>();
    private final List<LeveragedPosition> leveragedPositions = new ArrayList<>();
    private final List<FxPosition> fxPositions = new ArrayList<>();
    private final List<OptionContract> optionContracts = new ArrayList<>();
    private final LoanState loan = new LoanState();
    private final Deque<TradeRecord> recentTrades = new ArrayDeque<>();
    private final List<String> pendingOfflineSummary = new ArrayList<>();
    private final Deque<Double> netWorthHistory = new ArrayDeque<>();

    // v2.0.0 Anti-exploit daily caps & debounce trackers
    private double dailyBkcSubsidyCr = 0.0;
    private double dailyMobBountyCr = 0.0;
    private long lastOnlineRefundShockTick = -1000L;

    // Transient per-cycle & 60s rolling anti-exploit tracking
    private final Map<StockId, Double> cycleSentimentContribution = new EnumMap<>(StockId.class);
    private final Map<StockId, Double> recentSelfSentiment = new EnumMap<>(StockId.class);
    private final Map<StockId, Double> rolling60sMagnitude = new EnumMap<>(StockId.class);
    private final Map<StockId, Long> rolling60sWindowStart = new EnumMap<>(StockId.class);

    public PlayerAccount(UUID playerId, String lastKnownName, double startingBalance) {
        this.playerId = playerId;
        this.lastKnownName = lastKnownName != null ? lastKnownName : playerId.toString().substring(0, 8);
        this.balance = Math.max(0.0, startingBalance);
        this.realizedPnl = 0.0;
        this.penaltyTaxUntilTick = 0L;
        this.lastDailyResetDay = 0L;
        this.lastBrokerTipCycle = -1;
        this.netWorthHistory.addLast(this.balance);
        for (StockId id : StockId.values()) {
            holdings.put(id, new ArrayList<>());
            dailySupplyDeliveries.put(id, 0);
        }
        for (FxPair pair : FxPair.values()) {
            dailyFxDeposits.put(pair, 0);
        }
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public String getLastKnownName() {
        return lastKnownName;
    }

    public void setLastKnownName(String lastKnownName) {
        if (lastKnownName != null && !lastKnownName.isBlank()) {
            this.lastKnownName = lastKnownName;
        }
    }

    public double getBalance() {
        return balance;
    }

    public void setBalance(double balance) {
        this.balance = Double.isFinite(balance) ? Math.max(0.0, balance) : 0.0;
    }

    public void addBalance(double delta) {
        if (Double.isFinite(delta)) {
            this.balance = Math.max(0.0, this.balance + delta);
        }
    }

    public double getRealizedPnl() {
        return realizedPnl;
    }

    public void setRealizedPnl(double realizedPnl) {
        this.realizedPnl = Double.isFinite(realizedPnl) ? realizedPnl : 0.0;
    }

    public void addRealizedPnl(double delta) {
        if (Double.isFinite(delta)) {
            this.realizedPnl += delta;
        }
    }

    public TraderRank getRank() {
        return TraderRank.forNetProfit(realizedPnl);
    }

    public long getPenaltyTaxUntilTick() {
        return penaltyTaxUntilTick;
    }

    public void setPenaltyTaxUntilTick(long penaltyTaxUntilTick) {
        this.penaltyTaxUntilTick = Math.max(0L, penaltyTaxUntilTick);
    }

    public boolean isUnderPenaltyTax(long currentTick) {
        return currentTick < penaltyTaxUntilTick;
    }

    public long getLastDailyResetDay() {
        return lastDailyResetDay;
    }

    public void setLastDailyResetDay(long lastDailyResetDay) {
        this.lastDailyResetDay = lastDailyResetDay;
    }

    public int getLastBrokerTipCycle() {
        return lastBrokerTipCycle;
    }

    public void setLastBrokerTipCycle(int lastBrokerTipCycle) {
        this.lastBrokerTipCycle = lastBrokerTipCycle;
    }

    public boolean hasReceivedGuideBook() {
        return receivedGuideBook;
    }

    public void setReceivedGuideBook(boolean receivedGuideBook) {
        this.receivedGuideBook = receivedGuideBook;
    }

    public void checkDailyReset(long currentDay) {
        if (currentDay > lastDailyResetDay) {
            for (FxPair pair : FxPair.values()) {
                dailyFxDeposits.put(pair, 0);
            }
            for (StockId id : StockId.values()) {
                dailySupplyDeliveries.put(id, 0);
            }
            dailyBkcSubsidyCr = 0.0;
            dailyMobBountyCr = 0.0;
            lastDailyResetDay = currentDay;
        }
    }

    public int getDailyFxDeposited(FxPair pair) {
        return dailyFxDeposits.getOrDefault(pair, 0);
    }

    public void setDailyFxDeposited(FxPair pair, int count) {
        dailyFxDeposits.put(pair, Math.max(0, count));
    }

    public void addDailyFxDeposited(FxPair pair, int delta) {
        dailyFxDeposits.put(pair, Math.max(0, getDailyFxDeposited(pair) + delta));
    }

    public int getDailySupplyDeliveries(StockId id) {
        return dailySupplyDeliveries.getOrDefault(id, 0);
    }

    public void setDailySupplyDeliveries(StockId id, int count) {
        dailySupplyDeliveries.put(id, Math.max(0, count));
    }

    public void addDailySupplyDelivery(StockId id, int delta) {
        dailySupplyDeliveries.put(id, Math.max(0, getDailySupplyDeliveries(id) + delta));
    }

    /**
     * Applies 60-second (1200 ticks) rolling diminishing returns for anti-AFK farm protection:
     * 0..50 magnitude -> 100%, 50..100 -> 30%, >100 -> capped for the remainder of the 60s window.
     */
    public double applyRolling60sDiminishing(StockId id, double rawDelta, long currentTick) {
        long start = rolling60sWindowStart.getOrDefault(id, -9999L);
        if (currentTick - start >= 1200L || start < 0L) {
            rolling60sWindowStart.put(id, currentTick);
            rolling60sMagnitude.put(id, 0.0);
        }
        double used = rolling60sMagnitude.getOrDefault(id, 0.0);
        double abs = Math.abs(rawDelta);
        double sign = Math.signum(rawDelta);
        double effectiveAbs = 0.0;

        if (used < 50.0) {
            double fullPart = Math.min(abs, 50.0 - used);
            effectiveAbs += fullPart;
            used += fullPart;
            abs -= fullPart;
        }
        if (abs > 0.0 && used < 100.0) {
            double dimPart = Math.min(abs, 100.0 - used);
            effectiveAbs += dimPart * 0.30;
            used += dimPart;
        }
        rolling60sMagnitude.put(id, used);
        return sign * effectiveAbs;
    }

    public Map<StockId, List<HoldingLot>> getHoldingsMap() {
        return holdings;
    }

    public List<HoldingLot> getLots(StockId stockId) {
        return holdings.computeIfAbsent(stockId, k -> new ArrayList<>());
    }

    public void addShareLot(StockId stockId, int shares, double unitCost, long unlockTick) {
        if (stockId == null || shares <= 0) return;
        getLots(stockId).add(new HoldingLot(shares, unitCost, unlockTick, unlockTick));
    }

    public int getTotalShares(StockId stockId) {
        int total = 0;
        for (HoldingLot lot : getLots(stockId)) {
            total += lot.getShares();
        }
        return total;
    }

    public int getUnlockedShares(StockId stockId, long currentTick) {
        int total = 0;
        for (HoldingLot lot : getLots(stockId)) {
            if (lot.isUnlocked(currentTick)) {
                total += lot.getShares();
            }
        }
        return total;
    }

    public long getRemainingLockTicks(StockId stockId, long currentTick) {
        long maxRem = 0L;
        for (HoldingLot lot : getLots(stockId)) {
            if (lot.getShares() > 0 && lot.getUnlockTick() > currentTick) {
                maxRem = Math.max(maxRem, lot.getUnlockTick() - currentTick);
            }
        }
        return maxRem;
    }

    public double getAverageCost(StockId stockId) {
        int totalShares = 0;
        double totalCost = 0.0;
        for (HoldingLot lot : getLots(stockId)) {
            totalShares += lot.getShares();
            totalCost += lot.getShares() * lot.getCostPerShare();
        }
        return totalShares > 0 ? totalCost / totalShares : 0.0;
    }

    public double getPortfolioMarketValue(Map<StockId, StockState> stocks) {
        double sum = 0.0;
        for (StockId id : StockId.values()) {
            int shares = getTotalShares(id);
            if (shares > 0) {
                StockState st = stocks.get(id);
                if (st != null) {
                    sum += shares * st.getPrice();
                }
            }
        }
        return sum;
    }

    public double getUnrealizedPnl(Map<StockId, StockState> stocks) {
        double pnl = 0.0;
        for (StockId id : StockId.values()) {
            StockState st = stocks.get(id);
            if (st == null) {
                continue;
            }
            for (HoldingLot lot : getLots(id)) {
                pnl += (st.getPrice() - lot.getCostPerShare()) * lot.getShares();
            }
        }
        for (LeveragedPosition pos : leveragedPositions) {
            StockState st = stocks.get(pos.getStockId());
            if (st != null) {
                pnl += pos.computeUnrealizedPnl(st.getPrice());
            }
        }
        return pnl;
    }

    public boolean isMajorShareholder(StockId stockId, double currentPrice, long currentTick) {
        return isMajorShareholder(stockId, currentPrice, currentTick, EngineConfig.defaults());
    }

    /**
     * Tier 1 Major Shareholder (v2.0.0 strict AND anti-penny-stock gate):
     * Must hold >= majorMinShares (default 100) AND position value >= majorMinValueCr (default 15,000 CR)
     * with no overdue loan.
     */
    public boolean isMajorShareholder(StockId stockId, double currentPrice, long currentTick, EngineConfig cfg) {
        if (loan.isOverdue(currentTick)) {
            return false;
        }
        int minShares = cfg != null ? cfg.majorMinShares : 100;
        double minVal = cfg != null ? cfg.majorMinValueCr : 15_000.0;
        int unlocked = getUnlockedShares(stockId, currentTick);
        return unlocked >= minShares && (unlocked * currentPrice) + 1e-6 >= minVal;
    }

    /**
     * Tier 2 Board Director (v2.0.0 strict AND gate):
     * Must hold >= boardDirectorMinShares (default 300) AND position value >= boardDirectorMinValueCr (default 50,000 CR)
     * with no overdue loan. Unlocks Shareholder Board Voting & Super Bull ultimate perks!
     */
    public boolean isBoardDirector(StockId stockId, double currentPrice, long currentTick, EngineConfig cfg) {
        if (stockId == null || stockId.isIndexFund() || loan.isOverdue(currentTick)) {
            return false;
        }
        int minShares = cfg != null ? cfg.boardDirectorMinShares : 300;
        double minVal = cfg != null ? cfg.boardDirectorMinValueCr : 50_000.0;
        int unlocked = getUnlockedShares(stockId, currentTick);
        return unlocked >= minShares && (unlocked * currentPrice) + 1e-6 >= minVal;
    }

    public List<LimitOrder> getOrders() {
        return orders;
    }

    public List<LeveragedPosition> getLeveragedPositions() {
        return leveragedPositions;
    }

    public List<FxPosition> getFxPositions() {
        return fxPositions;
    }

    public List<OptionContract> getOptionContracts() {
        return optionContracts;
    }

    public Deque<Double> getNetWorthHistory() {
        return netWorthHistory;
    }

    public void recordNetWorthSample(double netWorth) {
        if (!Double.isFinite(netWorth)) return;
        netWorthHistory.addLast(Math.round(netWorth * 100.0) / 100.0);
        while (netWorthHistory.size() > 24) {
            netWorthHistory.removeFirst();
        }
    }

    public double getDailyBkcSubsidyCr() { return dailyBkcSubsidyCr; }
    public void setDailyBkcSubsidyCr(double v) { this.dailyBkcSubsidyCr = Math.max(0.0, v); }
    public double tryAddDailyBkcSubsidy(double amount, double dailyCap) {
        if (amount <= 0.0 || dailyBkcSubsidyCr >= dailyCap) return 0.0;
        double grant = Math.min(amount, dailyCap - dailyBkcSubsidyCr);
        dailyBkcSubsidyCr += grant;
        return grant;
    }

    public double getDailyMobBountyCr() { return dailyMobBountyCr; }
    public void setDailyMobBountyCr(double v) { this.dailyMobBountyCr = Math.max(0.0, v); }
    public double tryAddDailyMobBounty(double amount, double dailyCap) {
        if (amount <= 0.0 || dailyMobBountyCr >= dailyCap) return 0.0;
        double grant = Math.min(amount, dailyCap - dailyMobBountyCr);
        dailyMobBountyCr += grant;
        return grant;
    }

    public long getLastOnlineRefundShockTick() { return lastOnlineRefundShockTick; }
    public void setLastOnlineRefundShockTick(long tick) { this.lastOnlineRefundShockTick = tick; }

    public LoanState getLoan() {
        return loan;
    }

    public Deque<TradeRecord> getRecentTrades() {
        return recentTrades;
    }

    public void addTradeRecord(TradeRecord record) {
        recentTrades.addFirst(record);
        while (recentTrades.size() > MAX_TRADE_RECORDS) {
            recentTrades.removeLast();
        }
    }

    public List<String> getPendingOfflineSummary() {
        return pendingOfflineSummary;
    }

    public void addOfflineSummary(String msg) {
        if (msg == null || msg.isBlank()) {
            return;
        }
        pendingOfflineSummary.add(msg);
        while (pendingOfflineSummary.size() > MAX_OFFLINE_MESSAGES) {
            pendingOfflineSummary.remove(0);
        }
    }

    public double getCycleSentimentContribution(StockId id) {
        return cycleSentimentContribution.getOrDefault(id, 0.0);
    }

    public void addCycleSentimentContribution(StockId id, double delta) {
        cycleSentimentContribution.put(id, getCycleSentimentContribution(id) + delta);
        recentSelfSentiment.put(id, recentSelfSentiment.getOrDefault(id, 0.0) + delta);
    }

    public double getRecentSelfSentiment(StockId id) {
        return recentSelfSentiment.getOrDefault(id, 0.0);
    }

    public double getTotalNetWorth(Map<StockId, StockState> stocks) {
        return balance + getPortfolioMarketValue(stocks) - loan.getTotalDebt();
    }

    public boolean isPenaltyTaxActive(long currentTick) {
        return penaltyTaxUntilTick > currentTick;
    }

    // v1.9.0 Black Market buffs, Newspaper & Advancement progress trackers
    private boolean shortSniperActive;
    private long lastLeakedEarningsDay = -1L;
    private long debtCollectorDelayedUntilDay = -1L;
    private double totalDividendsEarned;
    private boolean hasVendingBuy;
    private boolean hasVendingSell;
    private boolean receivedNewspaper;

    public boolean isShortSniperActive() { return shortSniperActive; }
    public void setShortSniperActive(boolean shortSniperActive) { this.shortSniperActive = shortSniperActive; }
    public long getLastLeakedEarningsDay() { return lastLeakedEarningsDay; }
    public void setLastLeakedEarningsDay(long lastLeakedEarningsDay) { this.lastLeakedEarningsDay = lastLeakedEarningsDay; }
    public long getDebtCollectorDelayedUntilDay() { return debtCollectorDelayedUntilDay; }
    public void setDebtCollectorDelayedUntilDay(long day) { this.debtCollectorDelayedUntilDay = day; }
    public double getTotalDividendsEarned() { return totalDividendsEarned; }
    public void setTotalDividendsEarned(double totalDividendsEarned) { this.totalDividendsEarned = Math.max(0.0, totalDividendsEarned); }
    public void addDividendsEarned(double delta) { if (delta > 0) this.totalDividendsEarned += delta; }
    public boolean hasVendingBuy() { return hasVendingBuy; }
    public void setHasVendingBuy(boolean hasVendingBuy) { this.hasVendingBuy = hasVendingBuy; }
    public boolean hasVendingSell() { return hasVendingSell; }
    public void setHasVendingSell(boolean hasVendingSell) { this.hasVendingSell = hasVendingSell; }
    public boolean hasReceivedNewspaper() { return receivedNewspaper; }
    public void setReceivedNewspaper(boolean receivedNewspaper) { this.receivedNewspaper = receivedNewspaper; }

    public void resetCycleContributionsAndDecaySelfSentiment() {
        cycleSentimentContribution.clear();
        for (StockId id : StockId.values()) {
            double prev = recentSelfSentiment.getOrDefault(id, 0.0);
            recentSelfSentiment.put(id, prev * 0.4);
        }
    }
}
