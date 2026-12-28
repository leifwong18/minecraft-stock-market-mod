package com.leif.mcstockmarket;

import com.leif.mcstockmarket.core.EngineConfig;
import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.NewsEventEngine;
import com.leif.mcstockmarket.core.StockId;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class NewsAndEventEngineTest {

    @Test
    void twoStageRumorResolvesAfterThreeCycles() {
        MarketEngine engine = new MarketEngine(new Random(7L));
        NewsEventEngine news = new NewsEventEngine(new Random(7L));
        EngineConfig cfg = EngineConfig.defaults();

        NewsEventEngine.NewsBroadcast start = news.triggerNewsForStock(engine, StockId.EEX, false, true);
        assertEquals("RUMOR", start.kind());
        assertEquals(-38.0, start.sentimentDelta(), 1e-6);
        assertEquals(1, news.getActiveRumors().size());

        // Cycles 1 and 2: rumor still pending
        for (int i = 0; i < 2; i++) {
            engine.advanceTick(cfg.settlementTicks);
            engine.stepCycle(cfg);
            List<NewsEventEngine.NewsBroadcast> res = news.onCycleTick(engine, 1, cfg);
            assertTrue(res.stream().noneMatch(b -> "CONFIRM".equals(b.kind()) || "DEBUNK".equals(b.kind())));
        }

        // Cycle 3: rumor resolves as CONFIRM or DEBUNK
        engine.advanceTick(cfg.settlementTicks);
        engine.stepCycle(cfg);
        List<NewsEventEngine.NewsBroadcast> resolved = news.onCycleTick(engine, 1, cfg);
        assertTrue(resolved.stream().anyMatch(b -> "CONFIRM".equals(b.kind()) || "DEBUNK".equals(b.kind())),
                "Rumor must resolve on cycle 3");
        assertTrue(news.getActiveRumors().isEmpty());
    }

    @Test
    void globalMacroAndFxShockNewsMoveMarkets() {
        MarketEngine engine = new MarketEngine(new Random(21L));
        NewsEventEngine news = new NewsEventEngine(new Random(21L));

        var g = news.triggerGlobalMacroNews(engine);
        assertEquals("GLOBAL", g.kind());
        assertTrue(Math.abs(engine.getStock(StockId.DSM).getSentiment()) > 10.0);
        assertTrue(Math.abs(engine.getStock(StockId.RST).getSentiment()) > 10.0);

        var fx = news.triggerFxNews(engine);
        assertEquals("FX", fx.kind());
        assertTrue(fx.translationKey().startsWith("news.mc_stock_market.fx."));
    }

    @Test
    void adaptivePerPlayerSentimentCapEnforced() {
        MarketEngine engine = new MarketEngine(new Random(11L));
        EngineConfig cfg = EngineConfig.defaults();
        UUID player = UUID.randomUUID();

        // Solo cap is +-65.0
        double applied1 = engine.injectPlayerSentiment(player, "SoloGuy", StockId.DSM, 120.0, 1, cfg);
        assertEquals(65.0, applied1, 1e-6);
        double applied2 = engine.injectPlayerSentiment(player, "SoloGuy", StockId.DSM, 20.0, 1, cfg);
        assertEquals(0.0, applied2, 1e-6);

        // Step cycle resets per-cycle player cap, but 60s rolling anti-farm window still blocks same-minute spam
        engine.stepCycle(cfg);
        assertEquals(0.0, engine.injectPlayerSentiment(player, "SoloGuy", StockId.DSM, 100.0, 8, cfg), 1e-6);

        // After 60 seconds (1200 ticks), rolling window resets and Multi mode (8 players) cap is +-30.0
        engine.advanceTick(1200L);
        engine.stepCycle(cfg);
        double appliedMulti = engine.injectPlayerSentiment(player, "SoloGuy", StockId.DSM, 100.0, 8, cfg);
        assertEquals(30.0, appliedMulti, 1e-6);
    }

    @Test
    void brokerTipMatches75PercentAccuracyStatistically() {
        MarketEngine engine = new MarketEngine(new Random(123L));
        NewsEventEngine news = new NewsEventEngine(new Random(123L));
        int accurate = 0;
        int trials = 1000;

        for (int i = 0; i < trials; i++) {
            StockId trueStock = news.getNextScheduledStock();
            boolean trueBullish = news.isNextScheduledBullish();
            NewsEventEngine.InsiderTip tip = news.generateBrokerTip();
            assertEquals(trueStock, tip.stockId());
            if (tip.predictedBullish() == trueBullish) {
                accurate++;
            }
        }
        double ratio = (double) accurate / trials;
        assertTrue(ratio > 0.68 && ratio < 0.82, "Broker tip accuracy should be ~75%, got " + ratio);
    }
}
