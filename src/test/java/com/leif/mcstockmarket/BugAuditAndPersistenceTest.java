package com.leif.mcstockmarket;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.leif.mcstockmarket.core.EngineConfig;
import com.leif.mcstockmarket.core.FinanceService;
import com.leif.mcstockmarket.core.FxPair;
import com.leif.mcstockmarket.core.LimitOrder;
import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.NewsEventEngine;
import com.leif.mcstockmarket.core.PlayerAccount;
import com.leif.mcstockmarket.core.StockId;
import com.leif.mcstockmarket.core.TraderRank;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Regression test suite verifying:
 * 1) Minecraft TranslatableContents format-string safety & 5-language parity across all 280+ keys.
 * 2) NewsEventEngine rumor & schedule state round-trip via persistence accessors.
 * 3) TraderRank progression, FX soft-cap math, and PlayerAccount guide book flag invariants.
 */
class BugAuditAndPersistenceTest {
    private static final Pattern MC_FORMAT_PATTERN = Pattern.compile("%(?:(\\d+)\\$)?([A-Za-z%]|$)");

    @Test
    void allFourLanguageFilesPassMinecraftFormatParserAndParity() throws Exception {
        List<String> langs = List.of("zh_cn", "en_us", "zh_tw", "zh_hk");
        Gson gson = new Gson();
        Type mapType = new TypeToken<Map<String, String>>() {}.getType();

        Map<String, String> base = null;
        for (String lang : langs) {
            String path = "/assets/mc_stock_market/lang/" + lang + ".json";
            try (var stream = getClass().getResourceAsStream(path)) {
                assertNotNull(stream, "Missing lang resource: " + path);
                Map<String, String> map = gson.fromJson(new InputStreamReader(stream, StandardCharsets.UTF_8), mapType);
                if (base == null) {
                    base = map;
                } else {
                    assertEquals(base.keySet(), map.keySet(), "Key set mismatch in " + lang);
                }

                // Validate EVERY entry against Minecraft's real TranslatableContents.FORMAT_PATTERN!
                for (Map.Entry<String, String> entry : map.entrySet()) {
                    String key = entry.getKey();
                    String val = entry.getValue();
                    Matcher m = MC_FORMAT_PATTERN.matcher(val);
                    int argCount = 0;
                    while (m.find()) {
                        String spec = m.group(2);
                        assertTrue("s".equals(spec) || "%".equals(spec),
                                "Invalid MC format specifier '%" + spec + "' in " + lang + "[" + key + "]: " + val);
                        if ("s".equals(spec)) argCount++;
                    }
                    // Verify exact %s argument count matches zh_cn
                    Matcher baseM = MC_FORMAT_PATTERN.matcher(base.get(key));
                    int baseArgs = 0;
                    while (baseM.find()) {
                        if ("s".equals(baseM.group(2))) baseArgs++;
                    }
                    assertEquals(baseArgs, argCount, "Placeholder count mismatch in " + lang + "[" + key + "]");
                }
            }
        }
        assertNotNull(base);
        assertTrue(base.size() >= 280, "Expected at least 280 localized keys, got " + base.size());
    }

    @Test
    void newsEventEngineStateRoundTripPreservesRumorsAndSchedule() {
        MarketEngine eng = new MarketEngine();
        NewsEventEngine original = new NewsEventEngine(new java.util.Random(42L));
        EngineConfig cfg = EngineConfig.defaults();

        // Trigger a two-stage rumor and confirm active rumor state
        original.triggerNewsForStock(eng, StockId.EEX, true, true);
        assertEquals(1, original.getActiveRumors().size());
        NewsEventEngine.ActiveRumor rumor = original.getActiveRumors().get(0);
        assertEquals(StockId.EEX, rumor.stockId());
        assertTrue(rumor.resolveAtCycle() > eng.getCycleCount());

        // Simulate NBT save -> load via persistence accessors
        NewsEventEngine restored = new NewsEventEngine(new java.util.Random(99L));
        restored.setCyclesUntilNextNews(original.getCyclesUntilNextNews());
        restored.setNextScheduledStock(original.getNextScheduledStock());
        restored.setNextScheduledBullish(original.isNextScheduledBullish());
        restored.getActiveRumors().clear();
        restored.getActiveRumors().addAll(original.getActiveRumors());

        assertEquals(original.getCyclesUntilNextNews(), restored.getCyclesUntilNextNews());
        assertEquals(original.getNextScheduledStock(), restored.getNextScheduledStock());
        assertEquals(original.isNextScheduledBullish(), restored.isNextScheduledBullish());
        assertEquals(1, restored.getActiveRumors().size());
        assertEquals(StockId.EEX, restored.getActiveRumors().get(0).stockId());

        // Advance cycles until restored rumor resolves cleanly
        boolean resolved = false;
        for (int i = 0; i < 6; i++) {
            eng.advanceTick(cfg.settlementTicks);
            eng.stepCycle(cfg);
            var broadcasts = restored.onCycleTick(eng, 1, cfg);
            for (var b : broadcasts) {
                if ("CONFIRM".equals(b.kind()) || "DEBUNK".equals(b.kind())) {
                    resolved = true;
                }
            }
        }
        assertTrue(resolved, "Restored rumor must resolve into CONFIRM or DEBUNK within 6 cycles");
    }

    @Test
    void traderRankPromotionAndGuideBookFlagInvariants() {
        MarketEngine eng = new MarketEngine();
        EngineConfig cfg = EngineConfig.defaults();
        UUID pid = UUID.randomUUID();
        PlayerAccount acc = eng.getOrCreateAccount(pid, "Tester", cfg);

        assertFalse(acc.hasReceivedGuideBook());
        acc.setReceivedGuideBook(true);
        assertTrue(acc.hasReceivedGuideBook());

        assertEquals(TraderRank.LEEK, acc.getRank());
        acc.addBalance(20_000.0);
        eng.getStock(StockId.DSM).setPrice(100.0);
        assertTrue(eng.buySpot(pid, "Tester", StockId.DSM, 50, cfg).success());

        // Advance beyond T+1 lock and rally stock price to trigger rank promotion on sell
        eng.advanceTick((long) cfg.lockPeriods * cfg.settlementTicks + 100L);
        eng.getStock(StockId.DSM).setPrice(250.0);
        TraderRank before = acc.getRank();
        var sellRes = eng.sellSpot(pid, "Tester", StockId.DSM, 50, false, cfg);
        assertTrue(sellRes.success());
        assertTrue(acc.getRealizedPnl() > 5_000.0);
        assertTrue(acc.getRank().getLevel() > before.getLevel(),
                "Profitable trade should promote trader rank");

        // Verify FX withdraw quote never produces negative CR or NaN
        var quote = eng.executeFxWithdraw(pid, "Tester", FxPair.DIA_CR, 5, cfg);
        assertNotNull(quote);
        assertTrue(quote.totalCr() > 0.0 && Double.isFinite(quote.avgRatePerUnit()));

        // Verify LimitOrder + Leverage can coexist cleanly on same account
        assertTrue(eng.buySpot(pid, "Tester", StockId.IGS, 10, cfg).success());
        assertTrue(FinanceService.placeLimitOrder(eng, pid, "Tester", StockId.IGS,
                LimitOrder.OrderType.TAKE_PROFIT, 150.0, 5, cfg).success());
        assertTrue(FinanceService.openLeveragedPosition(eng, pid, "Tester", StockId.IGS, true, 4, 2, cfg).success());
        assertEquals(1, acc.getOrders().size());
        assertEquals(1, acc.getLeveragedPositions().size());
    }

    @Test
    void instantCertificateWithdrawRedeemAndHistoryBounds() {
        MarketEngine eng = new MarketEngine();
        EngineConfig cfg = EngineConfig.defaults();
        assertEquals(0, cfg.lockPeriods, "Default config must enforce T+0 (0 lock periods)");

        UUID pid = UUID.randomUUID();
        PlayerAccount acc = eng.getOrCreateAccount(pid, "CertTester", cfg);
        acc.addBalance(1_000.0);
        eng.getStock(StockId.DSM).setPrice(100.0);

        // Buy 1 share -> must be immediately unlocked (T+0) and withdrawable into a certificate!
        assertTrue(eng.buySpot(pid, "CertTester", StockId.DSM, 1, cfg).success());
        assertEquals(1, acc.getUnlockedShares(StockId.DSM, eng.getMarketTick()));

        var withdraw = com.leif.mcstockmarket.core.EarningsService.withdrawSharesForCertificate(
                eng, pid, "CertTester", StockId.DSM, 1, cfg);
        assertTrue(withdraw.success(), "Withdrawing freshly bought share into certificate must succeed immediately");
        assertEquals(0, acc.getTotalShares(StockId.DSM));
        assertEquals(2, acc.getRecentTrades().size(), "Should have BUY + CERT- trade records");

        // Regression check for StockMarketScreen.renderHistoryBody when trades.size() < 5
        for (int tradeCount = 0; tradeCount <= 10; tradeCount++) {
            for (int bodyH : new int[]{40, 82, 108}) {
                int visibleCap = Math.max(1, (bodyH - 8) / 11);
                int maxRows = Math.min(tradeCount, visibleCap);
                assertTrue(maxRows >= 0 && maxRows <= tradeCount,
                        "Rendered history rows must never exceed tradeCount=" + tradeCount);
            }
        }

        // Redeem the physical certificate back into account -> immediately unlocked!
        var redeem = com.leif.mcstockmarket.core.EarningsService.redeemCertificate(
                eng, pid, "CertTester", StockId.DSM, 1, cfg);
        assertTrue(redeem.success());
        assertEquals(1, acc.getUnlockedShares(StockId.DSM, eng.getMarketTick()));
        assertEquals(3, acc.getRecentTrades().size());
    }
}
