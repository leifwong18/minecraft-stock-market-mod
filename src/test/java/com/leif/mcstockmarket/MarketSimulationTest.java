package com.leif.mcstockmarket;

import com.leif.mcstockmarket.core.EngineConfig;
import com.leif.mcstockmarket.core.FxPair;
import com.leif.mcstockmarket.core.FxPoolState;
import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.PlayerAccount;
import com.leif.mcstockmarket.core.StockId;
import com.leif.mcstockmarket.core.StockState;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class MarketSimulationTest {

    @Test
    void runTenThousandCycleHeadlessSimulation() {
        Random rng = new Random(20261227L);
        MarketEngine engine = new MarketEngine(rng);
        EngineConfig cfg = EngineConfig.defaults();

        UUID whaleId = UUID.randomUUID();
        PlayerAccount whale = engine.getOrCreateAccount(whaleId, "SimWhale", cfg);
        whale.addBalance(1_000_000.0);

        Map<StockId, Double> minPrice = new EnumMap<>(StockId.class);
        Map<StockId, Double> maxPrice = new EnumMap<>(StockId.class);
        Map<StockId, Double> sumPrice = new EnumMap<>(StockId.class);
        Map<StockId, Integer> floorTicks = new EnumMap<>(StockId.class);
        for (StockId id : StockId.values()) {
            minPrice.put(id, Double.MAX_VALUE);
            maxPrice.put(id, 0.0);
            sumPrice.put(id, 0.0);
            floorTicks.put(id, 0);
        }

        int totalCycles = 10_000;
        int breakerCount = 0;

        for (int c = 0; c < totalCycles; c++) {
            engine.advanceTick(cfg.settlementTicks);

            // Inject realistic random world/AI sentiment shocks
            if (rng.nextDouble() < 0.08) {
                StockId target = StockId.individualStocks().get(rng.nextInt(6));
                double shock = (rng.nextBoolean() ? 1.0 : -1.0) * (20.0 + rng.nextDouble() * 70.0);
                engine.injectSystemSentiment(target, shock, true);
            }

            // Inject random large FX deposits and withdrawals
            if (rng.nextDouble() < 0.15) {
                FxPair pair = FxPair.values()[rng.nextInt(FxPair.values().length)];
                int qty = 1 + rng.nextInt(pair == FxPair.EMR_CR ? 160 : (pair == FxPair.DIA_CR ? 40 : 12));
                if (rng.nextBoolean()) {
                    FxPoolState.FxQuote q = engine.executeFxDeposit(whaleId, "SimWhale", pair, qty, 3, cfg);
                    assertTrue(Double.isFinite(q.totalCr()) && q.totalCr() > 0.0, "FX deposit must be finite positive");
                } else {
                    FxPoolState.FxQuote q = engine.executeFxWithdraw(whaleId, "SimWhale", pair, qty, cfg);
                    if (q != null) {
                        assertTrue(Double.isFinite(q.totalCr()) && q.totalCr() > 0.0, "FX withdraw must be finite positive");
                    }
                }
            }

            MarketEngine.CycleResult res = engine.stepCycle(cfg);
            if (res.circuitBreakerTriggered()) {
                breakerCount++;
            }

            for (StockId id : StockId.values()) {
                StockState s = engine.getStock(id);
                double p = s.getPrice();
                assertTrue(Double.isFinite(p), "Stock " + id + " produced non-finite price at cycle " + c);
                assertTrue(p >= StockState.MIN_PRICE, "Stock " + id + " fell below MIN_PRICE");
                assertTrue(p < 20_000.0, "Stock " + id + " exploded to runaway price: " + p);
                assertTrue(s.getHistory().size() <= StockState.MAX_HISTORY, "Stock history exceeded cap");

                minPrice.put(id, Math.min(minPrice.get(id), p));
                maxPrice.put(id, Math.max(maxPrice.get(id), p));
                sumPrice.put(id, sumPrice.get(id) + p);
                if (p <= StockState.MIN_PRICE + 0.01) {
                    floorTicks.put(id, floorTicks.get(id) + 1);
                }
            }

            for (FxPair pair : FxPair.values()) {
                FxPoolState pool = engine.getFxPool(pair);
                double spot = pool.getCurrentSpotRate(cfg);
                double bid = pool.getCurrentBidRate(cfg);
                double ask = pool.getCurrentAskRate(cfg);
                assertTrue(Double.isFinite(spot) && Double.isFinite(bid) && Double.isFinite(ask),
                        "FX rate non-finite for " + pair);
                assertTrue(spot >= pair.getMinRate() - 1e-6 && spot <= pair.getMaxRate() + 1e-6,
                        "FX spot out of bounds for " + pair + ": " + spot);
                assertTrue(bid < ask, "FX bid must always be strictly below ask for " + pair);
                assertTrue(pool.getHistory().size() <= FxPoolState.MAX_HISTORY, "FX history exceeded cap");
            }
        }

        // Verify healthy long-run distribution (not permanently pinned at floor or runaway)
        for (StockId id : StockId.values()) {
            double avg = sumPrice.get(id) / totalCycles;
            assertTrue(avg > 30.0 && avg < 400.0,
                    "Stock " + id + " long-run average out of healthy range: " + avg);
            assertTrue(floorTicks.get(id) < totalCycles * 0.05,
                    "Stock " + id + " stuck at floor too long: " + floorTicks.get(id));
            System.out.printf("SIM %-3s | min=%6.2f | avg=%6.2f | max=%7.2f | floorTicks=%d%n",
                    id.getCode(), minPrice.get(id), avg, maxPrice.get(id), floorTicks.get(id));
        }
        System.out.printf("SIM Circuit breakers triggered across %d cycles: %d%n", totalCycles, breakerCount);
    }

    @Test
    void fxRoundTripIsAlwaysStrictlyLossMakingAndStepped() {
        EngineConfig cfg = EngineConfig.defaults();
        double[] imbalances = {-200.0, -50.0, 0.0, 50.0, 200.0};
        int[] quantities = {1, 5, 16, 64, 150};

        for (FxPair pair : FxPair.values()) {
            for (double startImb : imbalances) {
                for (int qty : quantities) {
                    // 1. Deposit then immediately Withdraw
                    FxPoolState pool1 = new FxPoolState(pair);
                    pool1.setImbalance(startImb);
                    FxPoolState.FxQuote dep = pool1.executeDeposit(qty, 0, cfg);
                    FxPoolState.FxQuote wdr = pool1.executeWithdraw(qty, cfg);
                    assertTrue(dep.totalCr() < wdr.totalCr(),
                            String.format("Arbitrage detected (dep->wdr) on %s imb=%.1f qty=%d: dep=%.4f wdr=%.4f",
                                    pair, startImb, qty, dep.totalCr(), wdr.totalCr()));

                    // 2. Withdraw then immediately Deposit
                    FxPoolState pool2 = new FxPoolState(pair);
                    pool2.setImbalance(startImb);
                    FxPoolState.FxQuote wdr2 = pool2.executeWithdraw(qty, cfg);
                    FxPoolState.FxQuote dep2 = pool2.executeDeposit(qty, 0, cfg);
                    assertTrue(dep2.totalCr() < wdr2.totalCr(),
                            String.format("Arbitrage detected (wdr->dep) on %s imb=%.1f qty=%d: dep=%.4f wdr=%.4f",
                                    pair, startImb, qty, dep2.totalCr(), wdr2.totalCr()));
                }
            }

            // 3. Stepped slippage check from neutral pool
            FxPoolState neutral = new FxPoolState(pair);
            FxPoolState.FxQuote singleDep = neutral.quoteDeposit(1, 0, cfg);
            FxPoolState.FxQuote bulkDep = neutral.quoteDeposit(10, 0, cfg);
            assertTrue(bulkDep.avgRatePerUnit() < singleDep.avgRatePerUnit(),
                    "Bulk deposit avg rate must be strictly worse than single unit for " + pair);

            FxPoolState.FxQuote singleWdr = neutral.quoteWithdraw(1, cfg);
            FxPoolState.FxQuote bulkWdr = neutral.quoteWithdraw(10, cfg);
            assertTrue(bulkWdr.avgRatePerUnit() > singleWdr.avgRatePerUnit(),
                    "Bulk withdraw avg rate must be strictly higher than single unit for " + pair);

            // 4. Daily soft cap surcharge check
            FxPoolState capped = new FxPoolState(pair);
            capped.setImbalance(10.0);
            int softCap = cfg.getDailySoftCap(pair);
            FxPoolState.FxQuote underCap = capped.quoteDeposit(5, 0, cfg);
            FxPoolState.FxQuote overCap = capped.quoteDeposit(5, softCap, cfg);
            assertTrue(overCap.avgRatePerUnit() < underCap.avgRatePerUnit(),
                    "Over-soft-cap deposit must receive strictly less CR/unit for " + pair);
            assertEquals(5, overCap.unitsOverSoftCap());
        }
    }

    @Test
    void startingBalanceT0InstantSellAndInsiderAuditWork() {
        MarketEngine engine = new MarketEngine(new Random(42L));
        EngineConfig cfg = EngineConfig.defaults();
        UUID pid = UUID.randomUUID();
        PlayerAccount acc = engine.getOrCreateAccount(pid, "Steve", cfg);

        assertEquals(200.0, acc.getBalance(), 1e-6);

        // Buy 1 share of DSM (~100.3 CR)
        MarketEngine.TradeResult buyRes = engine.buySpot(pid, "Steve", StockId.DSM, 1, cfg);
        assertTrue(buyRes.success());
        assertEquals(1, acc.getTotalShares(StockId.DSM));

        // T+0: Immediate sell succeeds without any T+1 lock!
        MarketEngine.TradeResult instantSell = engine.sellSpot(pid, "Steve", StockId.DSM, 1, false, cfg);
        assertTrue(instantSell.success());
        assertEquals(0, acc.getTotalShares(StockId.DSM));

        // Normal 35 CR profit is NOT taxed by v1.4.0 gentle SEC rule (only > 400 CR windfalls!)
        assertTrue(engine.buySpot(pid, "Steve", StockId.DSM, 1, cfg).success());
        engine.injectPlayerSentiment(pid, "Steve", StockId.DSM, 50.0, 1, cfg);
        engine.advanceTick(cfg.candlePeriodTicks);
        engine.stepCycle(cfg);
        engine.getStock(StockId.DSM).setPrice(135.0);
        MarketEngine.TradeResult smallSell = engine.sellSpot(pid, "Steve", StockId.DSM, 1, false, cfg);
        assertTrue(smallSell.success());
        assertFalse(smallSell.insiderPenaltyTriggered(), "Small 35 CR gain should not trigger gentle v1.4.0 SEC tax");

        // Large self-pumped profit (> 400 CR & >= 80% self sentiment) triggers gentle 25% SEC windfall tax
        acc.addBalance(2000.0);
        engine.advanceTick(1300L); // new 60s window
        engine.getStock(StockId.DSM).setPrice(100.0);
        assertTrue(engine.buySpot(pid, "Steve", StockId.DSM, 15, cfg).success());
        engine.injectPlayerSentiment(pid, "Steve", StockId.DSM, 60.0, 1, cfg);
        engine.advanceTick(cfg.candlePeriodTicks);
        engine.stepCycle(cfg);
        engine.getStock(StockId.DSM).setPrice(140.0);
        MarketEngine.TradeResult bigSell = engine.sellSpot(pid, "Steve", StockId.DSM, 15, false, cfg);
        assertTrue(bigSell.success());
        assertTrue(bigSell.insiderPenaltyTriggered(), "Gentle 25% SEC windfall tax should trigger on >400 CR self-pumped profit");
        assertTrue(bigSell.confiscatedProfit() > 100.0);
    }

    @Test
    void v140RealtimeHistorySectorRotationAndCorporateSupplyOrdersWork() {
        MarketEngine engine = new MarketEngine(new Random(20261228L));
        EngineConfig cfg = EngineConfig.defaults();

        // 1. Pre-seeded 24 historical candles on fresh world start (no sparse chart!)
        for (StockId id : StockId.values()) {
            assertEquals(24, engine.getStock(id).getHistory().size(),
                    "Fresh stock " + id + " must start with 24 pre-seeded historical candles");
        }
        for (FxPair pair : FxPair.values()) {
            assertEquals(24, engine.getFxPool(pair).getHistory().size(),
                    "Fresh FX pair " + pair + " must start with 24 pre-seeded historical candles");
        }

        // 2. 1-second real-time micro-ticks stream live prices without adding premature closed candles
        double dsmBefore = engine.getStock(StockId.DSM).getPrice();
        boolean moved = false;
        for (int i = 0; i < 10; i++) {
            engine.advanceTick(cfg.realtimeTickTicks);
            engine.stepMicroTick(cfg);
            if (Math.abs(engine.getStock(StockId.DSM).getPrice() - dsmBefore) > 1e-4) {
                moved = true;
            }
        }
        assertTrue(moved, "1s stepMicroTick must move live prices autonomously");
        assertEquals(24, engine.getStock(StockId.DSM).getHistory().size(),
                "Micro-ticks update forming candle without inflating candle count");

        // 3. Autonomous System Sector Rotation fires within 25 cycles (10..16 candle cadence)
        boolean rotated = false;
        for (int i = 0; i < 25; i++) {
            engine.advanceTick(cfg.candlePeriodTicks);
            MarketEngine.CycleResult res = engine.stepCycle(cfg);
            if (res.events().stream().anyMatch(e -> "SECTOR_ROTATION".equals(e.type()))) {
                rotated = true;
                break;
            }
        }
        assertTrue(rotated, "Autonomous system sector rotation should emit SECTOR_ROTATION event");

        // 4. Corporate Physical Supply Order rewards CR, pumps stock sentiment, and caps at 2/day
        UUID pid = UUID.randomUUID();
        PlayerAccount acc = engine.getOrCreateAccount(pid, "Builder", cfg);
        double bal0 = acc.getBalance();
        double sent0 = engine.getStock(StockId.DSM).getSentiment();

        var d1 = com.leif.mcstockmarket.core.CorporateOrderService.executeDelivery(engine, pid, "Builder", StockId.DSM, cfg);
        assertTrue(d1.success());
        assertEquals(bal0 + 95.0, acc.getBalance(), 1e-6);
        assertTrue(engine.getStock(StockId.DSM).getSentiment() > sent0 + 40.0);

        var d2 = com.leif.mcstockmarket.core.CorporateOrderService.executeDelivery(engine, pid, "Builder", StockId.DSM, cfg);
        assertTrue(d2.success());
        var d3 = com.leif.mcstockmarket.core.CorporateOrderService.executeDelivery(engine, pid, "Builder", StockId.DSM, cfg);
        assertFalse(d3.success(), "Third supply delivery on same day must be blocked by daily cap (2/day)");

        // Next MC day resets quota
        engine.advanceTick(MarketEngine.TICKS_PER_DAY);
        var dNextDay = com.leif.mcstockmarket.core.CorporateOrderService.executeDelivery(engine, pid, "Builder", StockId.DSM, cfg);
        assertTrue(dNextDay.success(), "Supply order daily cap must reset next MC day");
    }

    @Test
    void stWarningAndBankruptcyRestructuringTriggerProperly() {
        MarketEngine engine = new MarketEngine(new Random(99L));
        EngineConfig cfg = EngineConfig.defaults();
        UUID pid = UUID.randomUUID();
        PlayerAccount acc = engine.getOrCreateAccount(pid, "Holder", cfg);
        acc.addBalance(1000.0);

        engine.getStock(StockId.DSM).setPrice(8.0);
        engine.buySpot(pid, "Holder", StockId.DSM, 10, cfg);

        boolean taggedSt = false;
        for (int i = 0; i < 20; i++) {
            engine.setCircuitBreakerRemainingCycles(0);
            engine.getStock(StockId.DSM).setPrice(7.0);
            engine.getStock(StockId.DSM).setSentiment(-250.0);
            engine.advanceTick(cfg.settlementTicks);
            MarketEngine.CycleResult res = engine.stepCycle(cfg);
            if (res.events().stream().anyMatch(e -> "ST_WARN".equals(e.type()))) {
                taggedSt = true;
                break;
            }
        }
        assertTrue(taggedSt, "DSM should be tagged ST after 10 cycles below 10 CR");
        assertTrue(engine.getStock(StockId.DSM).isStStatus());

        boolean bankrupted = false;
        for (int i = 0; i < 20; i++) {
            engine.setCircuitBreakerRemainingCycles(0);
            engine.getStock(StockId.DSM).setPrice(5.2);
            engine.getStock(StockId.DSM).setSentiment(-350.0);
            engine.advanceTick(cfg.settlementTicks);
            MarketEngine.CycleResult res = engine.stepCycle(cfg);
            if (res.events().stream().anyMatch(e -> "BANKRUPTCY".equals(e.type()))) {
                bankrupted = true;
                break;
            }
        }
        assertTrue(bankrupted, "DSM should undergo bankruptcy restructuring after 10 ST cycles below 6 CR");
        assertFalse(engine.getStock(StockId.DSM).isStStatus());
        assertEquals(100.0, engine.getStock(StockId.DSM).getPrice(), 1e-6);
        assertEquals(0, acc.getTotalShares(StockId.DSM));
    }
}
