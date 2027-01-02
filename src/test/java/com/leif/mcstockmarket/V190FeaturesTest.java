package com.leif.mcstockmarket;

import com.leif.mcstockmarket.core.EngineConfig;
import com.leif.mcstockmarket.core.FinanceService;
import com.leif.mcstockmarket.core.MacroSeason;
import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.PlayerAccount;
import com.leif.mcstockmarket.core.StockId;
import com.leif.mcstockmarket.core.VendingMarketService;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies v1.9.0 features:
 * - 4-Season Macro Economy Cycle (Recovery -> Boom -> Bubble -> Winter) scaling loan rates & vending discounts
 * - Online shopping impacting EEX (End Express / 顺丰) stock price probabilistically UP or DOWN
 * - Black Market Short Sniper buff (0% opening fee + 15% wider liquidation buffer)
 * - All 22 vanilla Advancement JSON files valid on disk
 */
public class V190FeaturesTest {

    @Test
    void macroSeasonCyclesAndScalesLoanRatesAndVendingPrices() {
        MarketEngine eng = new MarketEngine(new Random(190L));
        EngineConfig cfg = EngineConfig.defaults();
        VendingMarketService vm = new VendingMarketService();
        vm.ensureDailyRotation(0L);

        assertEquals(MacroSeason.RECOVERY, eng.getMacroSeason());
        var offer = vm.getDailySellOffers().get(0);
        double recoveryPrice = offer.computeLivePrice(eng);

        // Advance past RECOVERY (3 days) -> transitions to BOOM!
        assertFalse(eng.onNewDayMacroCheck(2L));
        assertTrue(eng.onNewDayMacroCheck(3L));
        assertEquals(MacroSeason.BOOM, eng.getMacroSeason());

        // Switch to WINTER -> 18% clearance discount (0.82x)!
        eng.setMacroSeason(MacroSeason.WINTER, 10L);
        double winterPrice = offer.computeLivePrice(eng);
        assertTrue(winterPrice < recoveryPrice * 0.88,
                "Winter recession must discount vending prices (~0.82x): winter=" + winterPrice + " rec=" + recoveryPrice);

        // Verify loan interest scales with MacroSeason (BOOM 0.8x vs BUBBLE 1.3x)
        UUID pBoom = UUID.randomUUID();
        UUID pBubble = UUID.randomUUID();
        PlayerAccount a1 = eng.getOrCreateAccount(pBoom, "BoomBorrower", cfg);
        PlayerAccount a2 = eng.getOrCreateAccount(pBubble, "BubbleBorrower", cfg);
        a1.getLoan().setPrincipal(1000.0);
        a1.getLoan().setDueTick(999_999L);
        a1.getLoan().setLastInterestDay(0L);
        eng.setMacroSeason(MacroSeason.BOOM, 0L);
        FinanceService.accrueDailyLoanInterest(eng, 1L, cfg);
        double boomInterest = a1.getLoan().getAccruedInterest();

        a2.getLoan().setPrincipal(1000.0);
        a2.getLoan().setDueTick(999_999L);
        a2.getLoan().setLastInterestDay(0L);
        eng.setMacroSeason(MacroSeason.BUBBLE, 0L);
        FinanceService.accrueDailyLoanInterest(eng, 1L, cfg);
        double bubbleInterest = a2.getLoan().getAccruedInterest();

        assertTrue(bubbleInterest > boomInterest * 1.5,
                "Bubble interest (1.3x) must be >1.5x Boom interest (0.8x): boom=" + boomInterest + " bubble=" + bubbleInterest);
    }

    @Test
    void onlineShoppingImpactsEexExpressBothUpAndDown() {
        MarketEngine eng = new MarketEngine(new Random(2027L));
        EngineConfig cfg = EngineConfig.defaults();
        VendingMarketService vm = new VendingMarketService();
        vm.ensureDailyRotation(0L);

        int upHits = 0;
        int downHits = 0;
        for (int i = 0; i < 40; i++) {
            UUID pid = UUID.randomUUID();
            PlayerAccount acc = eng.getOrCreateAccount(pid, "Shopper" + i, cfg);
            acc.setBalance(50_000.0);
            vm.forceRotate();
            double beforeSent = eng.getStock(StockId.EEX).getSentiment();
            var offer = vm.getDailySellOffers().get(0);
            var res = vm.placeOnlineOrder(eng, pid, "Shopper" + i, offer.getOfferId(), cfg);
            assertTrue(res.success());
            double afterSent = eng.getStock(StockId.EEX).getSentiment();
            double delta = afterSent - beforeSent;
            if (delta > 0.5) upHits++;
            if (delta < -0.5) downHits++;
        }
        assertTrue(upHits >= 5, "Online orders should sometimes push EEX UP (hits=" + upHits + ")");
        assertTrue(downHits >= 2, "Online orders should sometimes push EEX DOWN via congestion (hits=" + downHits + ")");
    }

    @Test
    void shortSniperOrderGivesZeroFeeAndWiderLiquidationCushion() {
        MarketEngine eng = new MarketEngine(new Random(42L));
        EngineConfig cfg = EngineConfig.defaults();
        UUID pid = UUID.randomUUID();
        PlayerAccount acc = eng.getOrCreateAccount(pid, "Sniper", cfg);
        acc.setBalance(5000.0);
        acc.setShortSniperActive(true);

        double entry = eng.getStock(StockId.DSM).getPrice();
        var res = FinanceService.openLeveragedPosition(eng, pid, "Sniper", StockId.DSM, true, 10, 2, cfg);
        assertTrue(res.success());
        assertFalse(acc.isShortSniperActive(), "Short Sniper buff should be consumed once used");

        double expectedMargin = (entry * 10.0) / 2.0;
        // 0% opening fee -> exact margin deducted!
        assertEquals(5000.0 - expectedMargin, acc.getBalance(), 0.01);

        var pos = acc.getLeveragedPositions().get(0);
        assertTrue(pos.isSniperProtected());
        // At 90% margin loss: normal short liquidates (>=85%), sniper-protected short survives (<100%)!
        double priceAt90PctLoss = entry + (expectedMargin * 0.90) / 10.0;
        assertFalse(pos.shouldForceLiquidate(priceAt90PctLoss), "Sniper-protected short must survive 90% margin loss");
        double priceAt101PctLoss = entry + (expectedMargin * 1.01) / 10.0;
        assertTrue(pos.shouldForceLiquidate(priceAt101PctLoss), "Sniper-protected short still liquidates at >100% margin loss");
    }

    @Test
    void allTwentyTwoAdvancementJsonFilesExist() throws Exception {
        Path advDir = Path.of("src/main/resources/data/mc_stock_market/advancement");
        long count = Files.list(advDir).filter(p -> p.toString().endsWith(".json")).count();
        assertEquals(22, count, "Expected all 22 vanilla L-key financial advancements");
        assertTrue(Files.exists(Path.of("src/main/resources/data/mc_stock_market/recipe/daily_newspaper.json")));
    }

    @Test
    void allClientScreensOverrideRenderBackgroundSafely() throws Exception {
        Path clientDir = Path.of("src/main/java/com/leif/mcstockmarket/client");
        try (var stream = Files.list(clientDir)) {
            var screens = stream.filter(p -> p.getFileName().toString().endsWith("Screen.java")).toList();
            assertTrue(screens.size() >= 14, "Expected all client Screen classes");
            for (Path s : screens) {
                String src = Files.readString(s);
                assertTrue(src.contains("void renderBackground("),
                        "Screen MUST override renderBackground to prevent MC 1.21.1 Gaussian blur fog: " + s.getFileName());
                assertFalse(src.contains("this.renderBackground(") && src.contains("super.render("),
                        "Screen MUST NOT call both this.renderBackground() and super.render() (double-blur bug): " + s.getFileName());
            }
        }
    }

    @Test
    void blackMarketSyncPersistenceAndPurchaseMessageRegressionCheck() throws Exception {
        String cmdSrc = Files.readString(Path.of("src/main/java/com/leif/mcstockmarket/client/ClientMarketData.java"));
        assertTrue(cmdSrc.contains("private static CompoundTag latestBlackMarket"),
                "ClientMarketData must persist latestBlackMarket separately from latestSnapshot");
        assertTrue(cmdSrc.contains("snapshot.contains(\"black_market\", Tag.TAG_COMPOUND)")
                        && cmdSrc.contains("latestBlackMarket = snapshot.getCompound(\"black_market\").copy()"),
                "ClientMarketData.update() must only overwrite latestBlackMarket when snapshot includes black_market");
        assertTrue(cmdSrc.contains("latestBlackMarket.getInt(\"entity_id\")")
                        && cmdSrc.contains("latestBlackMarket.getList(\"offers\", Tag.TAG_COMPOUND)"),
                "bmEntityId() and bmOffers() must read from latestBlackMarket so 2s live syncs never wipe offers");

        String bmSrc = Files.readString(Path.of("src/main/java/com/leif/mcstockmarket/events/BlackMarketHandler.java"));
        int hoverIdx = bmSrc.indexOf("stack.getHoverName()");
        int addIdx = bmSrc.indexOf("player.getInventory().add(stack)");
        assertTrue(hoverIdx > 0 && addIdx > 0 && hoverIdx < addIdx,
                "BlackMarketHandler must capture stack.getHoverName() BEFORE player.getInventory().add(stack) to prevent 'Air'/'空气' bug");

        for (String lang : new String[]{"en_us.json", "zh_cn.json", "zh_tw.json", "zh_hk.json"}) {
            String json = Files.readString(Path.of("src/main/resources/assets/mc_stock_market/lang/" + lang));
            int keyIdx = json.indexOf("\"msg.mc_stock_market.bm.buy_ok\"");
            assertTrue(keyIdx > 0, "Missing msg.mc_stock_market.bm.buy_ok in " + lang);
            String line = json.substring(keyIdx, json.indexOf('\n', keyIdx));
            int itemPos = line.indexOf("§d%s");
            int pricePos = line.indexOf("§6%s CR");
            assertTrue(itemPos > 0 && pricePos > 0 && itemPos < pricePos,
                    "msg.mc_stock_market.bm.buy_ok in " + lang + " must place item (%s) before price (%s CR): " + line);
        }
    }
}
