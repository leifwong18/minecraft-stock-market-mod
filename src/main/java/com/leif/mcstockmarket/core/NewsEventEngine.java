package com.leif.mcstockmarket.core;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Pure-Java AI Macro News, Global Policy, FX Shock, and Two-Stage Rumor engine.
 * Supports 6 news streams:
 * 1) GLOBAL_MACRO (8 server-wide macro events affecting all 6 stocks + FX)
 * 2) SECTOR_NEWS (4 bull + 4 bear breaking stories per stock = 48 templates)
 * 3) FX_NEWS (6 Central Bank FX liquidity shocks)
 * 4) RUMOR -> CONFIRM / DEBUNK (two-stage rumors resolving after 4 cycles)
 * Also pre-generates upcoming truth so Securities Broker villagers can sell 75%-accurate insider tips.
 */
public class NewsEventEngine {

    public record ActiveRumor(
            StockId stockId,
            boolean initialBullish,
            boolean willConfirm,
            int rumorTemplateIndex,
            int resolveAtCycle
    ) {}

    public record NewsBroadcast(
            String kind, // "GLOBAL", "MACRO", "FX", "RUMOR", "CONFIRM", "DEBUNK"
            StockId stockId,
            double sentimentDelta,
            String translationKey,
            Object... args
    ) {}

    private final List<ActiveRumor> activeRumors = new ArrayList<>();
    private final Random random;
    // Start rapidly (2 cycles) so the AI Macro ticker comes alive immediately!
    private int cyclesUntilNextNews = 2;
    private StockId nextScheduledStock = StockId.DSM;
    private boolean nextScheduledBullish = true;
    private boolean prioritizeScheduledStockNews = false;

    public NewsEventEngine() {
        this(new Random());
    }

    public NewsEventEngine(Random random) {
        this.random = random;
        rollNextForecast();
    }

    public List<ActiveRumor> getActiveRumors() {
        return activeRumors;
    }

    public StockId getNextScheduledStock() {
        return nextScheduledStock;
    }

    public void setNextScheduledStock(StockId stock) {
        if (stock != null && !stock.isIndexFund()) {
            this.nextScheduledStock = stock;
        }
    }

    public boolean isNextScheduledBullish() {
        return nextScheduledBullish;
    }

    public void setNextScheduledBullish(boolean bullish) {
        this.nextScheduledBullish = bullish;
    }

    public int getCyclesUntilNextNews() {
        return cyclesUntilNextNews;
    }

    public void setCyclesUntilNextNews(int cycles) {
        this.cyclesUntilNextNews = Math.max(1, cycles);
    }

    public boolean isPrioritizeScheduledStockNews() {
        return prioritizeScheduledStockNews;
    }

    public void setPrioritizeScheduledStockNews(boolean prioritize) {
        this.prioritizeScheduledStockNews = prioritize;
    }

    private void rollNextForecast() {
        List<StockId> stocks = StockId.individualStocks();
        this.nextScheduledStock = stocks.get(random.nextInt(stocks.size()));
        this.nextScheduledBullish = random.nextBoolean();
    }

    /**
     * Advances rumor countdowns and triggers scheduled Global Macro, Sector, FX Shock, or Two-Stage Rumor events.
     */
    public List<NewsBroadcast> onCycleTick(MarketEngine engine, int onlinePlayers, EngineConfig cfg) {
        List<NewsBroadcast> broadcasts = new ArrayList<>();
        int currentCycle = engine.getCycleCount();

        // 1. Resolve due rumors (after 3-4 cycles)
        Iterator<ActiveRumor> it = activeRumors.iterator();
        while (it.hasNext()) {
            ActiveRumor rumor = it.next();
            if (currentCycle >= rumor.resolveAtCycle()) {
                it.remove();
                double delta;
                String key;
                String kind;
                if (rumor.willConfirm()) {
                    delta = rumor.initialBullish() ? 95.0 : -95.0;
                    kind = "CONFIRM";
                    key = rumor.initialBullish()
                            ? "news.mc_stock_market.rumor.confirm_bull." + rumor.stockId().getCode().toLowerCase()
                            : "news.mc_stock_market.rumor.confirm_bear." + rumor.stockId().getCode().toLowerCase();
                } else {
                    delta = rumor.initialBullish() ? -85.0 : 85.0;
                    kind = "DEBUNK";
                    key = rumor.initialBullish()
                            ? "news.mc_stock_market.rumor.debunk_bull." + rumor.stockId().getCode().toLowerCase()
                            : "news.mc_stock_market.rumor.debunk_bear." + rumor.stockId().getCode().toLowerCase();
                }
                engine.injectSystemSentiment(rumor.stockId(), delta, false);
                broadcasts.add(new NewsBroadcast(kind, rumor.stockId(), delta, key));
            }
        }

        // 2. Scheduled AI news stream based on adaptive mode interval
        MarketEngine.AdaptiveMode mode = engine.resolveAdaptiveMode(onlinePlayers, cfg);
        cyclesUntilNextNews--;
        if (cyclesUntilNextNews <= 0) {
            int interval = mode.getNewsIntervalCycles();
            int jitter = Math.max(1, interval / 4);
            cyclesUntilNextNews = Math.max(2, interval - jitter + random.nextInt(jitter * 2 + 1));

            if (prioritizeScheduledStockNews) {
                // Guaranteed on-time landing for a player-purchased broker tip!
                prioritizeScheduledStockNews = false;
                broadcasts.add(triggerNewsForStock(engine, nextScheduledStock, nextScheduledBullish, false));
                rollNextForecast();
            } else {
                double roll = random.nextDouble();
                if (roll < 0.24) {
                    // Global Macro Economy Event (moves ALL stocks + FX!)
                    broadcasts.add(triggerGlobalMacroNews(engine));
                } else if (roll < 0.40) {
                    // Central Bank FX Shock Event (moves FX pool + linked stock!)
                    broadcasts.add(triggerFxNews(engine));
                } else {
                    // Sector Breaking News or Two-Stage Rumor for nextScheduledStock
                    boolean asRumor = random.nextDouble() < 0.38;
                    broadcasts.add(triggerNewsForStock(engine, nextScheduledStock, nextScheduledBullish, asRumor));
                    rollNextForecast();
                }
            }
        }

        return broadcasts;
    }

    /**
     * Triggers a server-wide Global Macro Economy headline affecting all 6 individual stocks and FX pools.
     */
    public NewsBroadcast triggerGlobalMacroNews(MarketEngine engine) {
        int idx = random.nextInt(8);
        boolean bullish = (idx % 2 == 0);
        double baseDelta = bullish ? (45.0 + random.nextDouble() * 35.0) : -(45.0 + random.nextDouble() * 35.0);

        for (StockId id : StockId.individualStocks()) {
            double stockScale = 0.75 + random.nextDouble() * 0.55;
            engine.injectSystemSentiment(id, baseDelta * stockScale, false);
        }
        // Global macro shifts safe-haven Diamond FX inversely!
        engine.getFxPool(FxPair.DIA_CR).setImbalance(
                engine.getFxPool(FxPair.DIA_CR).getImbalance() + (bullish ? 5.0 : -8.0));

        String key = "news.mc_stock_market.global." + idx;
        return new NewsBroadcast("GLOBAL", StockId.ETF, baseDelta, key);
    }

    /**
     * Triggers a Central Bank FX liquidity / monetary policy headline affecting FX pools directly.
     */
    public NewsBroadcast triggerFxNews(MarketEngine engine) {
        int idx = random.nextInt(6);
        FxPair pair = switch (idx / 2) {
            case 0 -> FxPair.EMR_CR;
            case 1 -> FxPair.DIA_CR;
            default -> FxPair.NET_CR;
        };
        boolean strengthenGem = (idx % 2 == 0); // negative imbalance = gem becomes scarcer / pricier in CR
        double shift = (strengthenGem ? -0.35 : 0.35) * pair.getScale();
        FxPoolState pool = engine.getFxPool(pair);
        pool.setImbalance(pool.getImbalance() + shift);

        StockId linked = switch (pair) {
            case EMR_CR -> StockId.VAG;
            case DIA_CR -> StockId.DSM;
            case NET_CR -> StockId.RST;
        };
        double delta = strengthenGem ? 30.0 : -25.0;
        engine.injectSystemSentiment(linked, delta, false);
        return new NewsBroadcast("FX", linked, delta, "news.mc_stock_market.fx." + idx);
    }

    /**
     * Immediately triggers either a one-shot AI sector breaking news or a two-stage rumor for the given stock.
     */
    public NewsBroadcast triggerNewsForStock(MarketEngine engine, StockId stockId, boolean bullish, boolean asRumor) {
        if (stockId.isIndexFund()) {
            stockId = StockId.DSM;
        }
        String codeLower = stockId.getCode().toLowerCase();
        if (asRumor) {
            boolean willConfirm = random.nextDouble() < 0.55;
            double initialDelta = bullish ? 38.0 : -38.0;
            engine.injectSystemSentiment(stockId, initialDelta, false);
            activeRumors.add(new ActiveRumor(stockId, bullish, willConfirm, 0, engine.getCycleCount() + 3));
            String key = bullish
                    ? "news.mc_stock_market.rumor.start_bull." + codeLower
                    : "news.mc_stock_market.rumor.start_bear." + codeLower;
            return new NewsBroadcast("RUMOR", stockId, initialDelta, key);
        } else {
            double magnitude = 55.0 + random.nextDouble() * 65.0; // 55..120 for dramatic swings!
            double delta = bullish ? magnitude : -magnitude;
            engine.injectSystemSentiment(stockId, delta, false);
            int variant = random.nextInt(4); // 4 bull + 4 bear variants per stock!
            String key = (bullish ? "news.mc_stock_market.macro.bull." : "news.mc_stock_market.macro.bear.")
                    + codeLower + "." + variant;
            return new NewsBroadcast("MACRO", stockId, delta, key);
        }
    }

    public static final double BASE_TIP_ACCURACY = 0.70;
    public static final double WATCH_TIP_ACCURACY = 0.85;

    /**
     * Produces a 70%-accurate insider tip (default without Insider Pocket Watch).
     */
    public InsiderTip generateBrokerTip() {
        return generateBrokerTip(BASE_TIP_ACCURACY, 0);
    }

    /**
     * Produces an insider tip with configurable accuracy (70% base, 85% with Insider Pocket Watch)
     * and exact ETA cycles until landing.
     */
    public InsiderTip generateBrokerTip(double accuracy, int currentCycle) {
        double clampedAcc = Math.max(0.50, Math.min(0.95, accuracy));
        boolean truthful = random.nextDouble() < clampedAcc;
        if (!activeRumors.isEmpty()) {
            ActiveRumor rumor = activeRumors.get(0);
            boolean realFinalBullish = rumor.willConfirm() ? rumor.initialBullish() : !rumor.initialBullish();
            boolean reportedBullish = truthful ? realFinalBullish : !realFinalBullish;
            boolean reportedConfirm = truthful ? rumor.willConfirm() : !rumor.willConfirm();
            int eta = Math.max(1, rumor.resolveAtCycle() - currentCycle);
            return new InsiderTip(true, rumor.stockId(), reportedBullish, reportedConfirm, eta);
        }
        prioritizeScheduledStockNews = true;
        boolean reportedBullish = truthful ? nextScheduledBullish : !nextScheduledBullish;
        int eta = Math.max(1, cyclesUntilNextNews);
        return new InsiderTip(false, nextScheduledStock, reportedBullish, true, eta);
    }

    public record InsiderTip(boolean aboutActiveRumor, StockId stockId, boolean predictedBullish,
                             boolean predictedConfirm, int etaCycles) {}
}
