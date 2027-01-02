package com.leif.mcstockmarket.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

public class MarketEngine {
    public static final long TICKS_PER_DAY = 24_000L;

    public enum AdaptiveMode {
        SOLO(1.0, 2.5, 65.0, 6),       // ~18s per AI news in 3s real-time mode
        SMALL(1.0, 1.6, 45.0, 8),      // ~24s per AI news
        MULTI(1.0, 1.1, 30.0, 12);     // ~36s per AI news

        private final double baseScale;
        private final double envMultiplier;
        private final double perPlayerCycleCap;
        private final int newsIntervalCycles;

        AdaptiveMode(double baseScale, double envMultiplier, double perPlayerCycleCap, int newsIntervalCycles) {
            this.baseScale = baseScale;
            this.envMultiplier = envMultiplier;
            this.perPlayerCycleCap = perPlayerCycleCap;
            this.newsIntervalCycles = newsIntervalCycles;
        }

        public double getBaseScale() {
            return baseScale;
        }

        public double getEnvMultiplier() {
            return envMultiplier;
        }

        public double getPerPlayerCycleCap() {
            return perPlayerCycleCap;
        }

        public int getNewsIntervalCycles() {
            return newsIntervalCycles;
        }

        public String getTranslationKey() {
            return "mode.mc_stock_market." + name().toLowerCase();
        }
    }

    public record TradeResult(
            boolean success,
            String messageKey,
            Object[] messageArgs,
            double totalCr,
            double taxPaid,
            double realizedPnl,
            boolean insiderPenaltyTriggered,
            double confiscatedProfit
    ) {
        public static TradeResult fail(String key, Object... args) {
            return new TradeResult(false, key, args, 0.0, 0.0, 0.0, false, 0.0);
        }

        public static TradeResult ok(String key, double totalCr, double taxPaid, double realizedPnl,
                                     boolean insiderPenalty, double confiscated, Object... args) {
            return new TradeResult(true, key, args, totalCr, taxPaid, realizedPnl, insiderPenalty, confiscated);
        }
    }

    public record CycleEvent(String type, String translationKey, Object... args) {}

    public record CycleResult(
            int cycleNumber,
            boolean circuitBreakerTriggered,
            boolean circuitBreakerActive,
            List<CycleEvent> events
    ) {}

    private final Map<StockId, StockState> stocks = new EnumMap<>(StockId.class);
    private final Map<FxPair, FxPoolState> fxPools = new EnumMap<>(FxPair.class);
    private final Map<UUID, PlayerAccount> accounts = new HashMap<>();
    private final Map<StockId, Double> totalCycleSentimentMagnitude = new EnumMap<>(StockId.class);

    private long marketTick = 0L;
    private int cycleCount = 0;
    private int circuitBreakerRemainingCycles = 0;
    private long lastProcessedDay = 0L;
    private long lastEarningsDay = 0L;
    private String latestHeadline = "";
    private final List<String> recentHeadlines = new ArrayList<>();

    // Autonomous System Sector Rotation (institutional capital shifts every 35-60s!)
    private StockId hotStock = StockId.DSM;
    private StockId coldStock = StockId.VAG;
    private int rotationCyclesRemaining = 8;

    // v1.9.0 World-Level 4-Season Macro Economy Cycle & Daily Newspaper Edition
    private MacroSeason macroSeason = MacroSeason.RECOVERY;
    private long macroSeasonStartDay = 0L;
    private int newspaperEdition = 1;

    // v2.0.0 Realistic Minecraft Trading Day & Night Market Closure (06:00-19:00 open, 19:00-06:00 closed)
    public static final long MARKET_OPEN_TIME = 0L;
    public static final long MARKET_CLOSE_TIME = 13_000L;
    public static final int INTRADAY_BREAKER_TICKS = 1200; // 60 seconds intraday pause

    private boolean marketOpen = true;
    private long currentWorldDayTime = 0L;
    private int tradingDayCount = 1;
    private int circuitBreakerRemainingTicks = 0;
    private boolean circuitBreakerTriggeredToday = false;

    // v2.0.0 Board of Directors active proposals
    private final List<BoardProposal> activeProposals = new ArrayList<>();
    private long lastBoardProposalDay = 0L;

    public boolean isMarketOpen() { return marketOpen; }
    public void setMarketOpen(boolean open) { this.marketOpen = open; }
    public boolean isTradingHaltedForNight(EngineConfig cfg) {
        return cfg != null && cfg.enableNightMarketClose && !marketOpen;
    }
    public long getCurrentWorldDayTime() { return currentWorldDayTime; }
    public void setCurrentWorldDayTime(long dayTime) { this.currentWorldDayTime = Math.floorMod(dayTime, TICKS_PER_DAY); }
    public int getTradingDayCount() { return tradingDayCount; }
    public void setTradingDayCount(int count) { this.tradingDayCount = Math.max(1, count); }
    public int getCircuitBreakerRemainingTicks() { return circuitBreakerRemainingTicks; }
    public void setCircuitBreakerRemainingTicks(int ticks) { this.circuitBreakerRemainingTicks = Math.max(0, ticks); }
    public boolean isCircuitBreakerTriggeredToday() { return circuitBreakerTriggeredToday; }
    public void setCircuitBreakerTriggeredToday(boolean triggered) { this.circuitBreakerTriggeredToday = triggered; }
    public List<BoardProposal> getActiveProposals() { return activeProposals; }
    public long getLastBoardProposalDay() { return lastBoardProposalDay; }
    public void setLastBoardProposalDay(long day) { this.lastBoardProposalDay = Math.max(0L, day); }

    public long getTicksUntilNextMarketTransition() {
        long dt = Math.floorMod(currentWorldDayTime, TICKS_PER_DAY);
        if (marketOpen) {
            return dt < MARKET_CLOSE_TIME ? (MARKET_CLOSE_TIME - dt) : 0L;
        }
        return dt >= MARKET_CLOSE_TIME ? (TICKS_PER_DAY - dt) : (MARKET_OPEN_TIME - dt);
    }

    public MacroSeason getMacroSeason() { return macroSeason; }
    public void setMacroSeason(MacroSeason season, long currentDay) {
        this.macroSeason = season != null ? season : MacroSeason.RECOVERY;
        this.macroSeasonStartDay = Math.max(0L, currentDay);
    }
    public long getMacroSeasonStartDay() { return macroSeasonStartDay; }
    public void setMacroSeasonStartDay(long day) { this.macroSeasonStartDay = Math.max(0L, day); }
    public int getNewspaperEdition() { return newspaperEdition; }
    public void setNewspaperEdition(int edition) { this.newspaperEdition = Math.max(1, edition); }

    /**
     * Advances the world Macro Season when its duration expires, incrementing the Daily Newspaper edition.
     * Returns true if the season transitioned to a new season.
     */
    public boolean onNewDayMacroCheck(long currentDay) {
        if (currentDay >= 0) {
            newspaperEdition = Math.max(newspaperEdition, (int) currentDay + 1);
        }
        if (currentDay - macroSeasonStartDay >= macroSeason.getDurationDays()) {
            macroSeason = macroSeason.next();
            macroSeasonStartDay = currentDay;
            return true;
        }
        return false;
    }

    public int getMacroDaysRemaining(long currentDay) {
        long elapsed = Math.max(0L, currentDay - macroSeasonStartDay);
        return (int) Math.max(1L, macroSeason.getDurationDays() - elapsed);
    }

    // Frozen Yesterday Close Leaderboard for Daily Newspaper (updated ONLY at market close!)
    private String yesterdayTopGainCode = "DSM";
    private double yesterdayTopGainPrice = 100.0;
    private double yesterdayTopGainPct = 0.0;
    private String yesterdayTopLossCode = "IGS";
    private double yesterdayTopLossPrice = 100.0;
    private double yesterdayTopLossPct = 0.0;

    public String getYesterdayTopGainCode() { return yesterdayTopGainCode; }
    public double getYesterdayTopGainPrice() { return yesterdayTopGainPrice; }
    public double getYesterdayTopGainPct() { return yesterdayTopGainPct; }
    public String getYesterdayTopLossCode() { return yesterdayTopLossCode; }
    public double getYesterdayTopLossPrice() { return yesterdayTopLossPrice; }
    public double getYesterdayTopLossPct() { return yesterdayTopLossPct; }

    public void setYesterdaySnapshot(String gainCode, double gainPrice, double gainPct,
                                     String lossCode, double lossPrice, double lossPct) {
        if (gainCode != null && !gainCode.isBlank()) this.yesterdayTopGainCode = gainCode;
        if (Double.isFinite(gainPrice) && gainPrice > 0) this.yesterdayTopGainPrice = gainPrice;
        if (Double.isFinite(gainPct)) this.yesterdayTopGainPct = gainPct;
        if (lossCode != null && !lossCode.isBlank()) this.yesterdayTopLossCode = lossCode;
        if (Double.isFinite(lossPrice) && lossPrice > 0) this.yesterdayTopLossPrice = lossPrice;
        if (Double.isFinite(lossPct)) this.yesterdayTopLossPct = lossPct;
    }

    public void captureYesterdayCloseSnapshot() {
        StockState topG = null, topL = null;
        for (StockId id : StockId.individualStocks()) {
            StockState s = stocks.get(id);
            if (s == null) continue;
            if (topG == null || s.getChangePercent() > topG.getChangePercent()) topG = s;
            if (topL == null || s.getChangePercent() < topL.getChangePercent()) topL = s;
        }
        if (topG != null) {
            this.yesterdayTopGainCode = topG.getId().getCode();
            this.yesterdayTopGainPrice = topG.getPrice();
            this.yesterdayTopGainPct = topG.getChangePercent();
        }
        if (topL != null) {
            this.yesterdayTopLossCode = topL.getId().getCode();
            this.yesterdayTopLossPrice = topL.getPrice();
            this.yesterdayTopLossPct = topL.getChangePercent();
        }
    }

    private final Random random;

    public Random getRandom() { return random; }

    public MarketEngine() {
        this(new Random());
    }

    public MarketEngine(Random random) {
        this.random = random;
        for (StockId id : StockId.values()) {
            stocks.put(id, new StockState(id));
            totalCycleSentimentMagnitude.put(id, 0.0);
        }
        for (FxPair pair : FxPair.values()) {
            fxPools.put(pair, new FxPoolState(pair));
        }
        rollSectorRotation();
        seedInitialHistory();
        captureYesterdayCloseSnapshot();
    }

    public StockId getHotStock() { return hotStock; }
    public StockId getColdStock() { return coldStock; }

    private void rollSectorRotation() {
        List<StockId> list = StockId.individualStocks();
        this.hotStock = list.get(random.nextInt(list.size()));
        StockId c;
        do {
            c = list.get(random.nextInt(list.size()));
        } while (c == this.hotStock);
        this.coldStock = c;
        this.rotationCyclesRemaining = 10 + random.nextInt(7); // 10..16 candles = 2.5..4 minutes
    }

    /**
     * Pre-seeds 24 realistic historical OHLC candles ending cleanly at base prices (100.0 CR / FX base rates)
     * so K-line charts look dense and authentic from the very first second a new world opens!
     */
    private void seedInitialHistory() {
        EngineConfig cfg = EngineConfig.defaults();
        int bars = 24;
        for (StockId id : StockId.individualStocks()) {
            StockState s = stocks.get(id);
            s.getHistory().clear();
            double[] closes = new double[bars + 1];
            closes[bars] = id.getBasePrice();
            // Walk backwards smoothly from basePrice so the latest bar ends at exact 100.00 CR
            for (int i = bars - 1; i >= 0; i--) {
                double step = clamp(random.nextGaussian() * 0.022, -0.055, 0.055);
                closes[i] = Math.max(40.0, Math.min(180.0, closes[i + 1] / (1.0 + step)));
            }
            for (int i = 0; i < bars; i++) {
                double o = closes[i];
                double c = closes[i + 1];
                double wick = Math.max(0.3, Math.abs(c - o) * (0.3 + random.nextDouble() * 0.5));
                double h = Math.max(o, c) + wick;
                double l = Math.max(StockState.MIN_PRICE, Math.min(o, c) - wick);
                s.appendCandle(new Candle(o, h, l, c, 5 + random.nextInt(25), 0L));
            }
            s.setPrice(id.getBasePrice());
            s.setPrevPrice(closes[bars - 1]);
        }
        // Build matching ETF history as exact average of the 6 stocks
        StockState etf = stocks.get(StockId.ETF);
        etf.getHistory().clear();
        List<List<Candle>> allH = new ArrayList<>();
        for (StockId id : StockId.individualStocks()) {
            allH.add(stocks.get(id).getRecentHistory(bars));
        }
        for (int i = 0; i < bars; i++) {
            double o = 0, h = 0, l = 0, c = 0;
            for (List<Candle> hist : allH) {
                Candle k = hist.get(i);
                o += k.open(); h += k.high(); l += k.low(); c += k.close();
            }
            etf.appendCandle(new Candle(o / 6.0, h / 6.0, l / 6.0, c / 6.0, 20.0, 0L));
        }
        etf.setPrice(StockId.ETF.getBasePrice());
        etf.setPrevPrice(etf.getRecentHistory(bars).get(bars - 2).close());

        // Seed 24 smooth historical FX candles ending at neutral spot rate
        for (FxPair pair : FxPair.values()) {
            FxPoolState pool = fxPools.get(pair);
            pool.getHistory().clear();
            double base = cfg.getBaseRate(pair);
            double[] rates = new double[bars + 1];
            rates[bars] = base;
            for (int i = bars - 1; i >= 0; i--) {
                double step = clamp(random.nextGaussian() * 0.008, -0.025, 0.025);
                rates[i] = clamp(rates[i + 1] / (1.0 + step), pair.getMinRate(), pair.getMaxRate());
            }
            for (int i = 0; i < bars; i++) {
                double o = rates[i];
                double c = rates[i + 1];
                double w = Math.max(base * 0.002, Math.abs(c - o) * 0.4);
                pool.appendCandle(new Candle(o, Math.min(pair.getMaxRate(), Math.max(o, c) + w),
                        Math.max(pair.getMinRate(), Math.min(o, c) - w), c, 1.0, 0L));
            }
            pool.setImbalance(0.0);
            pool.setPrevSpotRate(rates[bars - 1]);
        }
    }

    public Map<StockId, StockState> getStocks() {
        return stocks;
    }

    public StockState getStock(StockId id) {
        return stocks.get(id);
    }

    public Map<FxPair, FxPoolState> getFxPools() {
        return fxPools;
    }

    public FxPoolState getFxPool(FxPair pair) {
        return fxPools.get(pair);
    }

    public Map<UUID, PlayerAccount> getAccounts() {
        return accounts;
    }

    public PlayerAccount getOrCreateAccount(UUID uuid, String playerName, EngineConfig cfg) {
        PlayerAccount account = accounts.computeIfAbsent(uuid, id -> new PlayerAccount(id, playerName, cfg.startingCr));
        account.setLastKnownName(playerName);
        return account;
    }

    public long getMarketTick() {
        return marketTick;
    }

    public void setMarketTick(long marketTick) {
        this.marketTick = Math.max(0L, marketTick);
    }

    public void advanceTick(long delta) {
        if (delta > 0) {
            this.marketTick += delta;
        }
    }

    public int getCycleCount() {
        return cycleCount;
    }

    public void setCycleCount(int cycleCount) {
        this.cycleCount = Math.max(0, cycleCount);
    }

    public int getCircuitBreakerRemainingCycles() {
        return circuitBreakerRemainingCycles;
    }

    public void setCircuitBreakerRemainingCycles(int cycles) {
        this.circuitBreakerRemainingCycles = Math.max(0, cycles);
    }

    public boolean isCircuitBreakerActive() {
        return circuitBreakerRemainingCycles > 0 || circuitBreakerRemainingTicks > 0;
    }

    public long getLastProcessedDay() {
        return lastProcessedDay;
    }

    public void setLastProcessedDay(long lastProcessedDay) {
        this.lastProcessedDay = Math.max(0L, lastProcessedDay);
    }

    public long getLastEarningsDay() {
        return lastEarningsDay;
    }

    public void setLastEarningsDay(long lastEarningsDay) {
        this.lastEarningsDay = Math.max(0L, lastEarningsDay);
    }

    public String getLatestHeadline() {
        return latestHeadline;
    }

    public void setLatestHeadline(String latestHeadline) {
        String clean = latestHeadline != null ? latestHeadline.trim() : "";
        this.latestHeadline = clean;
        if (!clean.isEmpty()) {
            recentHeadlines.remove(clean);
            recentHeadlines.add(0, clean);
            while (recentHeadlines.size() > 6) {
                recentHeadlines.remove(recentHeadlines.size() - 1);
            }
        }
    }

    public List<String> getRecentHeadlines() {
        return recentHeadlines;
    }

    public AdaptiveMode resolveAdaptiveMode(int onlinePlayers, EngineConfig cfg) {
        if (cfg.adaptiveMode != null) {
            if ("SOLO".equalsIgnoreCase(cfg.adaptiveMode)) return AdaptiveMode.SOLO;
            if ("SMALL".equalsIgnoreCase(cfg.adaptiveMode)) return AdaptiveMode.SMALL;
            if ("MULTI".equalsIgnoreCase(cfg.adaptiveMode)) return AdaptiveMode.MULTI;
        }
        if (onlinePlayers <= 1) return AdaptiveMode.SOLO;
        if (onlinePlayers <= 5) return AdaptiveMode.SMALL;
        return AdaptiveMode.MULTI;
    }

    /**
     * Injects sentiment from a player action with 60s rolling diminishing returns + per-cycle adaptive cap.
     */
    public double injectPlayerSentiment(UUID playerId, String playerName, StockId stockId, double rawDelta,
                                        int onlinePlayers, EngineConfig cfg) {
        if (stockId.isIndexFund() || !Double.isFinite(rawDelta) || rawDelta == 0.0) {
            return 0.0;
        }
        AdaptiveMode mode = resolveAdaptiveMode(onlinePlayers, cfg);
        PlayerAccount account = getOrCreateAccount(playerId, playerName, cfg);
        double diminished = account.applyRolling60sDiminishing(stockId, rawDelta, marketTick);
        if (Math.abs(diminished) < 1e-6) {
            return 0.0;
        }
        double currentContrib = account.getCycleSentimentContribution(stockId);
        double cap = mode.getPerPlayerCycleCap();

        double clampedTarget = Math.max(-cap, Math.min(cap, currentContrib + diminished));
        double actualDelta = clampedTarget - currentContrib;
        if (Math.abs(actualDelta) < 1e-6) {
            return 0.0;
        }

        account.addCycleSentimentContribution(stockId, actualDelta);
        StockState state = stocks.get(stockId);
        double effectiveDelta = actualDelta;
        if (effectiveDelta < 0.0 && state.getBoardDefenseDays() > 0) {
            effectiveDelta *= 0.5;
        }
        if (isTradingHaltedForNight(cfg)) {
            state.addOvernightSentiment(effectiveDelta);
        } else {
            state.addSentiment(effectiveDelta);
        }
        state.addWeeklyEventScore(effectiveDelta);
        totalCycleSentimentMagnitude.put(stockId,
                totalCycleSentimentMagnitude.getOrDefault(stockId, 0.0) + Math.abs(effectiveDelta));
        return effectiveDelta;
    }

    /**
     * Injects system/world/AI/external-mod sentiment without per-player capping.
     * During night closure, automatically accumulates into overnightSentiment for next dawn's Opening Gap!
     */
    public void injectSystemSentiment(StockId stockId, double delta, boolean countTowardEarnings) {
        if (stockId.isIndexFund() || !Double.isFinite(delta) || delta == 0.0) {
            return;
        }
        StockState state = stocks.get(stockId);
        double eff = (delta < 0.0 && state.getBoardDefenseDays() > 0) ? (delta * 0.5) : delta;
        if (!marketOpen) {
            state.addOvernightSentiment(eff);
        } else {
            state.addSentiment(eff);
        }
        if (countTowardEarnings) {
            state.addWeeklyEventScore(eff);
        }
        totalCycleSentimentMagnitude.put(stockId,
                totalCycleSentimentMagnitude.getOrDefault(stockId, 0.0) + Math.abs(eff));
    }

    /**
     * v2.0.0 Morning Market Open (06:00 / dayTime == 0 or after sleeping through the night):
     * - Discharges accumulated overnightSentiment into an authentic Opening Gap (+-6% max)
     * - Opens a brand-new Daily OHLC K-line candle for every stock and ETF
     * - Records daily net worth snapshots for all accounts (for Profit Curve Frame)
     */
    public record DayOpenReport(int tradingDay, StockId biggestGapStock, double biggestGapPct, double etfOpenPrice) {}

    public DayOpenReport openTradingDay(EngineConfig cfg) {
        this.marketOpen = true;
        this.tradingDayCount++;
        this.cycleCount++;
        this.circuitBreakerTriggeredToday = false;
        this.circuitBreakerRemainingTicks = 0;
        this.circuitBreakerRemainingCycles = 0;

        // Rotate hot/cold sector every 2 trading days
        rotationCyclesRemaining--;
        if (rotationCyclesRemaining <= 0) {
            rollSectorRotation();
            rotationCyclesRemaining = 2;
        }

        StockId topGapStock = StockId.DSM;
        double topGapAbs = -1.0;
        double topGapPct = 0.0;
        double etfSum = 0.0;

        for (StockId id : StockId.individualStocks()) {
            StockState state = stocks.get(id);
            double prevClose = state.getPrice();
            state.setPrevPrice(prevClose);

            // Regime shifts every 2-4 trading days for smooth multi-day bull/bear waves
            int rem = state.getRegimeCyclesRemaining() - 1;
            if (rem <= 0) {
                state.setRegime(MarketRegime.pickRandom(random));
                state.setRegimeCyclesRemaining(2 + random.nextInt(3));
            } else {
                state.setRegimeCyclesRemaining(rem);
            }

            double overnight = state.getOvernightSentiment();
            state.setOvernightSentiment(0.0);
            double gapNoise = clamp(random.nextGaussian() * 0.008, -0.02, 0.02);
            double gapSent = 0.06 * Math.tanh(overnight / 45.0);
            double limit = state.isStStatus() ? cfg.stLimitPct : cfg.normalLimitPct;
            double gapPct = clamp(gapSent + gapNoise, -Math.min(0.06, limit * 0.6), Math.min(0.06, limit * 0.6));
            if (gapPct < 0.0 && state.getBuybackBufferDays() > 0) {
                gapPct *= 0.75;
            }

            double openPrice = Math.max(StockState.MIN_PRICE, prevClose * (1.0 + gapPct));
            state.setDayOpenPrice(openPrice);
            state.setPrice(openPrice);
            // Carry a gentle fraction of overnight sentiment into morning momentum
            state.addSentiment(overnight * 0.25);
            state.resetCycleVolume();
            state.appendCandle(new Candle(openPrice, openPrice, openPrice, openPrice, 0.0, marketTick));

            if (Math.abs(gapPct) > topGapAbs) {
                topGapAbs = Math.abs(gapPct);
                topGapPct = gapPct;
                topGapStock = id;
            }
            etfSum += openPrice;
        }

        StockState etf = stocks.get(StockId.ETF);
        double etfPrevClose = etf.getPrice();
        etf.setPrevPrice(etfPrevClose);
        double etfOpen = etfSum / 6.0;
        etf.setDayOpenPrice(etfOpen);
        etf.setPrice(etfOpen);
        etf.resetCycleVolume();
        etf.appendCandle(new Candle(etfOpen, etfOpen, etfOpen, etfOpen, 0.0, marketTick));

        // Open fresh daily FX candles
        for (FxPair pair : FxPair.values()) {
            FxPoolState pool = fxPools.get(pair);
            double r = pool.getCurrentSpotRate(cfg);
            pool.setPrevSpotRate(r);
            pool.appendCandle(Candle.singlePoint(r, marketTick));
        }

        // Snapshot player net worths for Profit Curve Frame
        for (PlayerAccount acc : accounts.values()) {
            acc.recordNetWorthSample(acc.getTotalNetWorth(stocks));
            acc.resetCycleContributionsAndDecaySelfSentiment();
        }
        for (StockId id : StockId.values()) {
            totalCycleSentimentMagnitude.put(id, totalCycleSentimentMagnitude.getOrDefault(id, 0.0) * 0.25);
        }

        return new DayOpenReport(tradingDayCount, topGapStock, topGapPct, etfOpen);
    }

    /**
     * v2.0.0 Evening Market Close (19:00 / dayTime == 13,000):
     * - Locks today's Daily OHLC candle close price
     * - Evaluates ST Warning (3 consecutive days < 10 CR) and Bankruptcy (3 consecutive days < 6 CR)
     * - Decays daily Board Defense / Buyback shields and settles FX daily close
     * - Switches marketOpen = false when enableNightMarketClose is enabled
     */
    public CycleResult closeTradingDay(EngineConfig cfg) {
        List<CycleEvent> events = new ArrayList<>();
        if (cfg.enableNightMarketClose) {
            this.marketOpen = false;
        }
        this.circuitBreakerRemainingTicks = 0;

        for (StockId id : StockId.individualStocks()) {
            StockState state = stocks.get(id);
            double close = state.getPrice();
            state.updateLiveFormingCandle(close, 0.0, marketTick);
            state.setSentiment(state.getSentiment() * 0.35);

            if (state.getBoardDefenseDays() > 0) state.setBoardDefenseDays(state.getBoardDefenseDays() - 1);
            if (state.getBuybackBufferDays() > 0) state.setBuybackBufferDays(state.getBuybackBufferDays() - 1);

            if (cfg.enableStBankruptcy) {
                if (!state.isStStatus()) {
                    if (close < 10.0) {
                        state.setBelowStThresholdCycles(state.getBelowStThresholdCycles() + 1);
                        if (state.getBelowStThresholdCycles() >= 3) {
                            state.setStStatus(true);
                            state.setBelowBankruptcyThresholdCycles(0);
                            events.add(new CycleEvent("ST_WARN", "news.mc_stock_market.st_tagged", id.getCode()));
                        }
                    } else {
                        state.setBelowStThresholdCycles(0);
                    }
                } else {
                    if (close >= 15.0) {
                        state.setStStatus(false);
                        state.setBelowStThresholdCycles(0);
                        state.setBelowBankruptcyThresholdCycles(0);
                        events.add(new CycleEvent("ST_CLEARED", "news.mc_stock_market.st_cleared", id.getCode()));
                    } else if (close < 6.0) {
                        state.setBelowBankruptcyThresholdCycles(state.getBelowBankruptcyThresholdCycles() + 1);
                        if (state.getBelowBankruptcyThresholdCycles() >= 3) {
                            performBankruptcyRestructuring(id, state, events);
                        }
                    } else {
                        state.setBelowBankruptcyThresholdCycles(0);
                    }
                }
            }
        }

        StockState etf = stocks.get(StockId.ETF);
        double etfSum = 0.0;
        for (StockId id : StockId.individualStocks()) {
            etfSum += stocks.get(id).getPrice();
        }
        double etfClose = etfSum / 6.0;
        etf.setPrice(etfClose);
        etf.updateLiveFormingCandle(etfClose, 0.0, marketTick);

        // Daily FX close & safe-haven settlement
        double etfChg = etf.getChangePercent();
        double diamondSafeHaven = etfChg <= -0.04 ? -6.0 : (etfChg >= 0.04 ? +3.0 : 0.0);
        double vagChg = stocks.get(StockId.VAG).getChangePercent();
        double dsmChg = stocks.get(StockId.DSM).getChangePercent();
        double rstChg = stocks.get(StockId.RST).getChangePercent();
        for (FxPair pair : FxPair.values()) {
            double sh = (pair == FxPair.DIA_CR) ? diamondSafeHaven : 0.0;
            double sectorLink = switch (pair) {
                case EMR_CR -> -vagChg * pair.getScale() * 0.45;
                case DIA_CR -> -dsmChg * pair.getScale() * 0.40;
                case NET_CR -> -rstChg * pair.getScale() * 0.45;
            };
            double organicNoise = random.nextGaussian() * pair.getScale() * 0.055;
            FxPoolState pool = fxPools.get(pair);
            pool.setImbalance(pool.getImbalance() * FxPoolState.DECAY_FACTOR + sh + sectorLink + organicNoise);
            pool.updateLiveFormingCandle(pool.getCurrentSpotRate(cfg), marketTick);
        }

        for (PlayerAccount acc : accounts.values()) {
            acc.recordNetWorthSample(acc.getTotalNetWorth(stocks));
        }
        captureYesterdayCloseSnapshot();

        return new CycleResult(tradingDayCount, false, false, events);
    }

    /**
     * Seals the current live intraday bar and opens a fresh intraday bar at the current live price
     * (called every candlePeriodTicks during open trading hours so a single MC trading day plots ~40 rich bars!).
     */
    public void sealIntradayCandle(EngineConfig cfg) {
        if (isTradingHaltedForNight(cfg) || circuitBreakerRemainingTicks > 0) return;
        this.cycleCount++;
        for (StockId id : StockId.values()) {
            StockState s = stocks.get(id);
            double p = s.getPrice();
            s.updateLiveFormingCandle(p, 0.0, marketTick);
            s.appendCandle(new Candle(p, p, p, p, 0.0, marketTick));
        }
        for (FxPair pair : FxPair.values()) {
            FxPoolState pool = fxPools.get(pair);
            double r = pool.getCurrentSpotRate(cfg);
            pool.updateLiveFormingCandle(r, marketTick);
            pool.appendCandle(Candle.singlePoint(r, marketTick));
        }
    }

    /**
     * v2.0.0 Realistic Intraday 2-Second Tick (called every 40 ticks while marketOpen):
     * Smoothly evolves today's Daily K-line OHLC within daily limit bounds (+-12% normal / +-6% ST)
     * and checks for intraday circuit breaker (1-minute pause).
     */
    public CycleResult stepIntradayTick(EngineConfig cfg) {
        List<CycleEvent> events = new ArrayList<>();
        if (isTradingHaltedForNight(cfg)) {
            return new CycleResult(tradingDayCount, false, false, events);
        }
        if (circuitBreakerRemainingTicks > 0) {
            circuitBreakerRemainingTicks = Math.max(0, circuitBreakerRemainingTicks - Math.max(10, cfg.realtimeTickTicks));
            if (circuitBreakerRemainingTicks == 0) {
                events.add(new CycleEvent("BREAKER_END", "news.mc_stock_market.breaker_end"));
            }
            return new CycleResult(tradingDayCount, false, true, events);
        }

        int severeDropCount = 0;
        double etfSum = 0.0;
        double macroVol = macroSeason != null ? macroSeason.getVolatilityMultiplier() : 1.0;
        double macroDrift = macroSeason != null ? macroSeason.getDriftBonus() : 0.0;

        for (StockId id : StockId.individualStocks()) {
            StockState state = stocks.get(id);
            double cur = state.getPrice();
            double refClose = state.getPrevPrice() > 0.0 ? state.getPrevPrice() : id.getBasePrice();
            double effBase = state.getEffectiveBasePrice();
            double volMult = state.getRegime().getVolatilityMultiplier() * macroVol;
            if (state.getBoardDefenseDays() > 0) {
                volMult *= 0.65;
            }

            double rNoise = clamp(random.nextGaussian() * 0.0042 * volMult, -0.014, 0.014);
            double rRegime = (state.getRegime().getDrift() * 0.85 + macroDrift + 0.0020) / 260.0;
            double rRotation = ((id == hotStock) ? 0.010 : (id == coldStock ? -0.007 : 0.0)) / 260.0;
            double rSentiment = 0.012 * Math.tanh(state.getSentiment() / 50.0);
            double revWeight = cur >= effBase ? 0.0024 : 0.0105;
            double rReversion = (revWeight * Math.log(effBase / Math.max(StockState.MIN_PRICE, cur))) / 220.0;
            double rInst = 0.0;
            if (cur > 380.0) {
                rInst = -Math.min(0.026, (cur - 380.0) / 3600.0) / 220.0;
            } else if (cur < 45.0 && !state.isStStatus()) {
                rInst = Math.min(0.028, (45.0 - cur) / 850.0) / 220.0;
            }

            double stepDelta = clamp(rNoise + rRegime + rRotation + rSentiment + rReversion + rInst, -0.018, 0.018);
            if (stepDelta < 0.0 && state.getBuybackBufferDays() > 0) {
                stepDelta *= 0.75;
            }

            double limit = state.isStStatus() ? cfg.stLimitPct : cfg.normalLimitPct;
            double minAllowed = Math.max(StockState.MIN_PRICE, refClose * (1.0 - limit));
            double maxAllowed = refClose * (1.0 + limit);
            double next = clamp(cur * (1.0 + stepDelta), minAllowed, maxAllowed);
            if (Double.isFinite(next)) {
                state.setPrice(next);
                state.updateLiveFormingCandle(next, 0.0, marketTick);
            }
            state.setSentiment(state.getSentiment() * 0.94);

            double dayChg = (state.getPrice() - refClose) / refClose;
            if (dayChg <= cfg.circuitBreakerStockDrop) {
                severeDropCount++;
            }
            etfSum += state.getPrice();
        }

        StockState etf = stocks.get(StockId.ETF);
        double etfLive = etfSum / 6.0;
        etf.setPrice(etfLive);
        etf.updateLiveFormingCandle(etfLive, 0.0, marketTick);

        // Gentle live FX micro-movement
        for (FxPair pair : FxPair.values()) {
            FxPoolState pool = fxPools.get(pair);
            double microFx = random.nextGaussian() * pair.getScale() * 0.006;
            pool.setImbalance(pool.getImbalance() + microFx);
            pool.updateLiveFormingCandle(pool.getCurrentSpotRate(cfg), marketTick);
        }

        boolean breakerTriggered = false;
        double etfDayChg = etf.getChangePercent();
        if (!circuitBreakerTriggeredToday && (severeDropCount >= cfg.circuitBreakerStockCount
                || etfDayChg <= cfg.circuitBreakerEtfDrop)) {
            breakerTriggered = true;
            circuitBreakerTriggeredToday = true;
            circuitBreakerRemainingTicks = INTRADAY_BREAKER_TICKS;
            events.add(new CycleEvent("BREAKER_START", "news.mc_stock_market.breaker_start",
                    1, INTRADAY_BREAKER_TICKS / 20));
        }
        return new CycleResult(tradingDayCount, breakerTriggered, false, events);
    }

    /**
     * 2-second real-time live micro-tick (retained for compatibility with headless simulation tests).
     */
    public void stepMicroTick(EngineConfig cfg) {
        stepIntradayTick(cfg);
    }

    /**
     * Executes one full K-line candle close & settlement cycle (default every 15 seconds = 300 ticks).
     */
    public CycleResult stepCycle(EngineConfig cfg) {
        cycleCount++;
        List<CycleEvent> events = new ArrayList<>();

        if (circuitBreakerRemainingCycles > 0) {
            circuitBreakerRemainingCycles--;
            for (FxPair pair : FxPair.values()) {
                double safeHaven = (pair == FxPair.DIA_CR) ? -6.0 : 0.0;
                fxPools.get(pair).settleCycle(safeHaven, 0.0, marketTick, cfg);
            }
            if (circuitBreakerRemainingCycles == 0) {
                events.add(new CycleEvent("BREAKER_END", "news.mc_stock_market.breaker_end"));
            }
            return new CycleResult(cycleCount, false, true, events);
        }

        // Autonomous System Sector Rotation (switches hot/cold sector every ~2.5-4 minutes)
        rotationCyclesRemaining--;
        if (rotationCyclesRemaining <= 0) {
            rollSectorRotation();
            events.add(new CycleEvent("SECTOR_ROTATION", "news.mc_stock_market.sector_rotation",
                    hotStock.getCode(), coldStock.getCode()));
        }

        int severeDropCount = 0;

        for (StockId id : StockId.individualStocks()) {
            StockState state = stocks.get(id);
            double open = state.getPrice();
            state.setPrevPrice(open);

            // 1. Regime switching (longer 12~23 candle waves so major bull & bear trends really develop!)
            int rem = state.getRegimeCyclesRemaining() - 1;
            if (rem <= 0) {
                state.setRegime(MarketRegime.pickRandom(random));
                state.setRegimeCyclesRemaining(12 + random.nextInt(12));
            } else {
                state.setRegimeCyclesRemaining(rem);
            }

            // 2. Dual-Engine Price Components (Allows genuine 200-450+ CR bull rallies while protecting floors)
            double macroVol = macroSeason != null ? macroSeason.getVolatilityMultiplier() : 1.0;
            double macroDrift = macroSeason != null ? macroSeason.getDriftBonus() : 0.0;
            double volMult = state.getRegime().getVolatilityMultiplier() * macroVol;
            double rNoise = clamp(random.nextGaussian() * 0.016 * volMult, -0.055, 0.055);
            double rRegime = state.getRegime().getDrift() * 0.85 + macroDrift;
            double rSecular = 0.0020; // Offsets geometric Brownian drag for realistic equity growth
            double rRotation = (id == hotStock) ? 0.010 : (id == coldStock ? -0.007 : 0.0);
            double rSentiment = 0.095 * Math.tanh(state.getSentiment() / 52.0);
            // Asymmetric mean reversion: gentle pull above 100 so winners can run, supportive pull below 100
            double revWeight = open >= id.getBasePrice() ? 0.0024 : 0.0105;
            double rReversion = revWeight * Math.log(id.getBasePrice() / Math.max(StockState.MIN_PRICE, open));
            // Institutional profit-taking only at true high valuations (>380 CR), bargain rebound below 45 CR
            double rInst = 0.0;
            if (open > 380.0) {
                rInst = -Math.min(0.026, (open - 380.0) / 3600.0);
            } else if (open < 45.0 && !state.isStStatus()) {
                rInst = Math.min(0.028, (45.0 - open) / 850.0);
            }

            double rawDeltaR = rNoise + rRegime + rSecular + rRotation + rSentiment + rReversion + rInst;
            double limit = state.isStStatus() ? cfg.stLimitPct : cfg.normalLimitPct;
            double deltaR = clamp(rawDeltaR, -limit, limit);

            double close = Math.max(StockState.MIN_PRICE, open * (1.0 + deltaR));
            if (!Double.isFinite(close)) {
                close = id.getBasePrice();
            }
            state.setPrice(close);

            // Synthetic intra-cycle wick for authentic K-line rendering
            double wickScale = Math.max(0.004, Math.abs(rNoise) * 0.45);
            double high = Math.max(open, close) * (1.0 + wickScale);
            double low = Math.max(StockState.MIN_PRICE, Math.min(open, close) * (1.0 - wickScale));
            state.appendCandle(new Candle(open, high, low, close, state.getCurrentCycleVolume(), marketTick));
            state.resetCycleVolume();

            // 3. Sentiment inertia (retains 55% across 5s candles so waves last 20-45s)
            state.setSentiment(state.getSentiment() * 0.55);

            // 4. Severe drop counter for circuit breaker
            if (deltaR <= cfg.circuitBreakerStockDrop) {
                severeDropCount++;
            }

            // 5. ST warning and bankruptcy restructuring
            if (cfg.enableStBankruptcy) {
                if (!state.isStStatus()) {
                    if (close < 10.0) {
                        state.setBelowStThresholdCycles(state.getBelowStThresholdCycles() + 1);
                        if (state.getBelowStThresholdCycles() >= 10) {
                            state.setStStatus(true);
                            state.setBelowBankruptcyThresholdCycles(0);
                            events.add(new CycleEvent("ST_WARN", "news.mc_stock_market.st_tagged", id.getCode()));
                        }
                    } else {
                        state.setBelowStThresholdCycles(0);
                    }
                } else {
                    if (close >= 15.0) {
                        state.setStStatus(false);
                        state.setBelowStThresholdCycles(0);
                        state.setBelowBankruptcyThresholdCycles(0);
                        events.add(new CycleEvent("ST_CLEARED", "news.mc_stock_market.st_cleared", id.getCode()));
                    } else if (close < 6.0) {
                        state.setBelowBankruptcyThresholdCycles(state.getBelowBankruptcyThresholdCycles() + 1);
                        if (state.getBelowBankruptcyThresholdCycles() >= 10) {
                            performBankruptcyRestructuring(id, state, events);
                        }
                    } else {
                        state.setBelowBankruptcyThresholdCycles(0);
                    }
                }
            }
        }

        // 6. Recalculate MC-600 ETF equal-weight index
        StockState etf = stocks.get(StockId.ETF);
        double etfOpen = etf.getPrice();
        etf.setPrevPrice(etfOpen);
        double etfSum = 0.0;
        for (StockId id : StockId.individualStocks()) {
            etfSum += stocks.get(id).getPrice();
        }
        double etfClose = etfSum / 6.0;
        etf.setPrice(etfClose);
        etf.appendCandle(new Candle(etfOpen, Math.max(etfOpen, etfClose), Math.min(etfOpen, etfClose),
                etfClose, etf.getCurrentCycleVolume(), marketTick));
        etf.resetCycleVolume();

        double etfChange = etfOpen > 0.0 ? (etfClose - etfOpen) / etfOpen : 0.0;

        // 7. Circuit breaker check
        boolean breakerTriggered = severeDropCount >= cfg.circuitBreakerStockCount
                || etfChange <= cfg.circuitBreakerEtfDrop;
        if (breakerTriggered) {
            circuitBreakerRemainingCycles = cfg.circuitBreakerPausePeriods;
            events.add(new CycleEvent("BREAKER_START", "news.mc_stock_market.breaker_start",
                    cfg.circuitBreakerPausePeriods, cfg.circuitBreakerPausePeriods * cfg.candlePeriodTicks / 20));
        }

        // 8. FX pool settlement + organic market-linked currency dynamics & safe-haven diamond demand
        double diamondSafeHaven = 0.0;
        if (breakerTriggered) {
            diamondSafeHaven = -14.0;
        } else if (etfChange <= -0.04) {
            diamondSafeHaven = -6.0;
        } else if (etfChange >= 0.04) {
            diamondSafeHaven = +3.0;
        }
        double vagChg = stocks.get(StockId.VAG).getChangePercent();
        double dsmChg = stocks.get(StockId.DSM).getChangePercent();
        double rstChg = stocks.get(StockId.RST).getChangePercent();

        for (FxPair pair : FxPair.values()) {
            double sh = (pair == FxPair.DIA_CR) ? diamondSafeHaven : 0.0;
            double sectorLink = switch (pair) {
                case EMR_CR -> -vagChg * pair.getScale() * 0.45;
                case DIA_CR -> -dsmChg * pair.getScale() * 0.40;
                case NET_CR -> -rstChg * pair.getScale() * 0.45;
            };
            double organicNoise = random.nextGaussian() * pair.getScale() * 0.065;
            fxPools.get(pair).settleCycle(sh, sectorLink + organicNoise, marketTick, cfg);
        }

        // 9. Reset per-cycle sentiment trackers
        for (StockId id : StockId.values()) {
            totalCycleSentimentMagnitude.put(id, totalCycleSentimentMagnitude.getOrDefault(id, 0.0) * 0.4);
        }
        for (PlayerAccount acc : accounts.values()) {
            acc.resetCycleContributionsAndDecaySelfSentiment();
        }

        return new CycleResult(cycleCount, breakerTriggered, false, events);
    }

    private void performBankruptcyRestructuring(StockId id, StockState state, List<CycleEvent> events) {
        double payoutPrice = state.getPrice() * 0.5;
        for (PlayerAccount acc : accounts.values()) {
            int shares = acc.getTotalShares(id);
            if (shares > 0) {
                double avgCost = acc.getAverageCost(id);
                double payout = shares * payoutPrice;
                double pnl = payout - (shares * avgCost);
                acc.getLots(id).clear();
                acc.addBalance(payout);
                acc.addRealizedPnl(pnl);
                acc.addTradeRecord(new TradeRecord(marketTick, "BANKRUPT", id.getCode(), shares, payoutPrice, payout, pnl));
                acc.addOfflineSummary(String.format("[BANKRUPT] %s x%d -> %.2f CR", id.getCode(), shares, payout));
            }
            acc.getOrders().removeIf(o -> o.getStockId() == id);
            // v2.0.0 Fix: Settle ALL leveraged LONG & SHORT positions at restructuring payoutPrice
            // so profitable short sellers collect their full profit + margin!
            Iterator<LeveragedPosition> levIt = acc.getLeveragedPositions().iterator();
            while (levIt.hasNext()) {
                LeveragedPosition pos = levIt.next();
                if (pos.getStockId() != id) continue;
                levIt.remove();
                double pnl = pos.computeUnrealizedPnl(payoutPrice);
                double equity = Math.max(0.0, pos.getMargin() + pnl);
                if (equity > 0.0) {
                    acc.addBalance(equity);
                }
                acc.addRealizedPnl(pnl);
                acc.addTradeRecord(new TradeRecord(marketTick, pos.isShort() ? "BK_SHORT" : "BK_LONG",
                        id.getCode(), pos.getShares(), payoutPrice, equity, pnl));
                acc.addOfflineSummary(String.format("[BANKRUPT %s] %s x%d -> %.2f CR (PnL %+.2f)",
                        pos.isShort() ? "SHORT" : "LONG", id.getCode(), pos.getShares(), equity, pnl));
            }
            // Settle active options on the bankrupt stock at payoutPrice (PUT options win big!)
            Iterator<OptionContract> optIt = acc.getOptionContracts().iterator();
            while (optIt.hasNext()) {
                OptionContract opt = optIt.next();
                if (opt.getStockId() != id) continue;
                optIt.remove();
                if (opt.isInTheMoney(payoutPrice)) {
                    double win = opt.getPotentialPayoutCr();
                    acc.addBalance(win);
                    acc.addRealizedPnl(win - opt.getPremiumCr());
                    acc.addTradeRecord(new TradeRecord(marketTick, "OPT_WIN", id.getCode(), 1, payoutPrice, win, win - opt.getPremiumCr()));
                } else {
                    acc.addRealizedPnl(-opt.getPremiumCr());
                }
            }
        }
        state.setStStatus(false);
        state.setBelowStThresholdCycles(0);
        state.setBelowBankruptcyThresholdCycles(0);
        state.setSentiment(0.0);
        state.setOvernightSentiment(0.0);
        state.setPrice(id.getBasePrice());
        state.setPrevPrice(id.getBasePrice());
        state.setDayOpenPrice(id.getBasePrice());
        events.add(new CycleEvent("BANKRUPTCY", "news.mc_stock_market.bankruptcy", id.getCode(), id.getBasePrice()));
    }

    /**
     * Buys spot shares for a player (T+0 instant unlock by default).
     */
    public TradeResult buySpot(UUID playerId, String playerName, StockId stockId, int shares, EngineConfig cfg) {
        if (shares <= 0) {
            return TradeResult.fail("msg.mc_stock_market.invalid_quantity");
        }
        if (isTradingHaltedForNight(cfg)) {
            return TradeResult.fail("msg.mc_stock_market.market_closed_night");
        }
        if (isCircuitBreakerActive()) {
            int remSec = circuitBreakerRemainingTicks > 0 ? Math.max(1, circuitBreakerRemainingTicks / 20) : circuitBreakerRemainingCycles;
            return TradeResult.fail("msg.mc_stock_market.circuit_breaker_halted", remSec);
        }
        StockState stock = stocks.get(stockId);
        PlayerAccount acc = getOrCreateAccount(playerId, playerName, cfg);
        double price = stock.getPrice();
        double gross = price * shares;
        double tax = gross * cfg.buyTaxRate * Math.max(0.1, cfg.relicFeeMultiplier);
        double totalCost = gross + tax;

        if (acc.getBalance() + 1e-6 < totalCost) {
            return TradeResult.fail("msg.mc_stock_market.insufficient_balance",
                    String.format("%.2f", totalCost), String.format("%.2f", acc.getBalance()));
        }

        acc.addBalance(-totalCost);
        long unlockTick = marketTick + (long) cfg.lockPeriods * cfg.candlePeriodTicks;
        double effectiveCostPerShare = totalCost / shares;
        acc.getLots(stockId).add(new HoldingLot(shares, effectiveCostPerShare, marketTick, unlockTick));
        stock.addVolume(shares);
        acc.addTradeRecord(new TradeRecord(marketTick, "BUY", stockId.getCode(), shares, price, totalCost, 0.0));

        return TradeResult.ok("msg.mc_stock_market.buy_success", totalCost, tax, 0.0, false, 0.0,
                stockId.getCode(), shares, String.format("%.2f", price), String.format("%.2f", totalCost));
    }

    /**
     * Sells unlocked spot shares (FIFO) with rank stamp duty discount and gentle balanced SEC windfall tax.
     */
    public TradeResult sellSpot(UUID playerId, String playerName, StockId stockId, int shares,
                                boolean bypassLock, EngineConfig cfg) {
        if (shares <= 0) {
            return TradeResult.fail("msg.mc_stock_market.invalid_quantity");
        }
        if (isTradingHaltedForNight(cfg) && !bypassLock) {
            return TradeResult.fail("msg.mc_stock_market.market_closed_night");
        }
        if (isCircuitBreakerActive() && !bypassLock) {
            int remSec = circuitBreakerRemainingTicks > 0 ? Math.max(1, circuitBreakerRemainingTicks / 20) : circuitBreakerRemainingCycles;
            return TradeResult.fail("msg.mc_stock_market.circuit_breaker_halted", remSec);
        }
        StockState stock = stocks.get(stockId);
        PlayerAccount acc = getOrCreateAccount(playerId, playerName, cfg);
        int available = bypassLock ? acc.getTotalShares(stockId) : acc.getUnlockedShares(stockId, marketTick);

        if (available < shares) {
            int total = acc.getTotalShares(stockId);
            if (!bypassLock && total >= shares) {
                long remSec = Math.max(1L, acc.getRemainingLockTicks(stockId, marketTick) / 20L);
                return TradeResult.fail("msg.mc_stock_market.shares_locked", remSec);
            }
            return TradeResult.fail("msg.mc_stock_market.insufficient_shares", stockId.getCode(), available);
        }

        double price = stock.getPrice();
        double gross = price * shares;

        double sellTaxRate = cfg.sellTaxRate * acc.getRank().getSellTaxMultiplier() * Math.max(0.1, cfg.relicFeeMultiplier);
        double tax = gross * sellTaxRate;
        double netProceeds = gross - tax;

        // Consume FIFO lots
        int remainingToSell = shares;
        double costBasis = 0.0;
        long newestSoldBuyTick = 0L;
        Iterator<HoldingLot> it = acc.getLots(stockId).iterator();
        while (it.hasNext() && remainingToSell > 0) {
            HoldingLot lot = it.next();
            if (!bypassLock && !lot.isUnlocked(marketTick)) {
                continue;
            }
            int take = Math.min(remainingToSell, lot.getShares());
            costBasis += take * lot.getCostPerShare();
            newestSoldBuyTick = Math.max(newestSoldBuyTick, lot.getBoughtTick());
            lot.setShares(lot.getShares() - take);
            remainingToSell -= take;
            if (lot.getShares() <= 0) {
                it.remove();
            }
        }

        double realizedPnl = netProceeds - costBasis;
        boolean insiderTriggered = false;
        double confiscated = 0.0;

        // Gentle Balanced SEC Windfall Tax: normal survival swings (<= 400 CR profit) are 100% penalty-free!
        // Only triggers on extreme single-player self-pump windfalls (>400 CR profit & >=80% self sentiment),
        // charging a mild 25% adjustment tax (halved to 12.5% with Hedging Talisman).
        long insiderWindowTicks = 6L * cfg.candlePeriodTicks;
        if (!bypassLock && !stockId.isIndexFund() && realizedPnl > 400.0
                && (marketTick - newestSoldBuyTick) <= insiderWindowTicks) {
            double selfSent = acc.getRecentSelfSentiment(stockId);
            double totalMag = Math.max(1e-6, totalCycleSentimentMagnitude.getOrDefault(stockId, 0.0));
            if (selfSent >= 25.0 && (selfSent / totalMag) >= 0.80) {
                insiderTriggered = true;
                confiscated = realizedPnl * 0.25 * Math.max(0.1, cfg.relicSecPenaltyMultiplier);
                netProceeds -= confiscated;
                realizedPnl -= confiscated;
            }
        }

        acc.addBalance(Math.max(0.0, netProceeds));
        acc.addRealizedPnl(realizedPnl);
        stock.addVolume(shares);
        acc.addTradeRecord(new TradeRecord(marketTick, "SELL", stockId.getCode(), shares, price, netProceeds, realizedPnl));

        return TradeResult.ok("msg.mc_stock_market.sell_success", netProceeds, tax, realizedPnl,
                insiderTriggered, confiscated,
                stockId.getCode(), shares, String.format("%.2f", price),
                String.format("%.2f", netProceeds), String.format("%+.2f", realizedPnl));
    }

    /**
     * Executes an FX deposit (gems -> CR) with stepped slippage, soft-cap penalty, and stock sentiment linkage.
     */
    public FxPoolState.FxQuote executeFxDeposit(UUID playerId, String playerName, FxPair pair, int quantity,
                                                int onlinePlayers, EngineConfig cfg) {
        long currentDay = marketTick / TICKS_PER_DAY;
        PlayerAccount acc = getOrCreateAccount(playerId, playerName, cfg);
        acc.checkDailyReset(currentDay);
        int alreadyToday = acc.getDailyFxDeposited(pair);

        FxPoolState pool = fxPools.get(pair);
        FxPoolState.FxQuote quote = pool.executeDeposit(quantity, alreadyToday, cfg);
        acc.addDailyFxDeposited(pair, quantity);
        acc.addBalance(quote.totalCr());
        acc.addTradeRecord(new TradeRecord(marketTick, "FX_IN", pair.getCode(), quantity,
                quote.avgRatePerUnit(), quote.totalCr(), 0.0));

        // Bidirectional FX <-> Stock linkage
        if (pair == FxPair.DIA_CR) {
            injectPlayerSentiment(playerId, playerName, StockId.DSM, -2.0 * quantity, onlinePlayers, cfg);
        } else if (pair == FxPair.EMR_CR) {
            injectPlayerSentiment(playerId, playerName, StockId.VAG, +0.2 * quantity, onlinePlayers, cfg);
        }
        return quote;
    }

    /**
     * Executes an FX withdrawal (CR -> gems) with stepped slippage. Caller must verify player inventory space first!
     */
    public FxPoolState.FxQuote executeFxWithdraw(UUID playerId, String playerName, FxPair pair, int quantity,
                                                 EngineConfig cfg) {
        PlayerAccount acc = getOrCreateAccount(playerId, playerName, cfg);
        FxPoolState pool = fxPools.get(pair);
        FxPoolState.FxQuote preview = pool.quoteWithdraw(quantity, cfg);
        if (acc.getBalance() + 1e-6 < preview.totalCr()) {
            return null;
        }
        FxPoolState.FxQuote executed = pool.executeWithdraw(quantity, cfg);
        acc.addBalance(-executed.totalCr());
        acc.addTradeRecord(new TradeRecord(marketTick, "FX_OUT", pair.getCode(), quantity,
                executed.avgRatePerUnit(), executed.totalCr(), 0.0));
        return executed;
    }

    public List<PlayerAccount> getRankingsDescending() {
        List<PlayerAccount> list = new ArrayList<>(accounts.values());
        list.sort(Comparator.comparingDouble(PlayerAccount::getRealizedPnl).reversed());
        return list;
    }

    public void resetAll(EngineConfig cfg) {
        for (StockId id : StockId.values()) {
            stocks.put(id, new StockState(id));
            totalCycleSentimentMagnitude.put(id, 0.0);
        }
        for (FxPair pair : FxPair.values()) {
            fxPools.put(pair, new FxPoolState(pair));
        }
        circuitBreakerRemainingCycles = 0;
        circuitBreakerRemainingTicks = 0;
        latestHeadline = "";
        seedInitialHistory();
        captureYesterdayCloseSnapshot();
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }
}
