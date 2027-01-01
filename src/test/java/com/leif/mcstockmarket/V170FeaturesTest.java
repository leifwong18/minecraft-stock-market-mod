package com.leif.mcstockmarket;

import com.leif.mcstockmarket.core.EngineConfig;
import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.PlayerAccount;
import com.leif.mcstockmarket.core.StockId;
import com.leif.mcstockmarket.core.VendingMarketService;
import org.junit.jupiter.api.Test;

import java.util.Random;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit test suite for v1.7.0 features:
 * - Golden Abacus 30% fee cut & Hedging Talisman 50% SEC penalty halving
 * - Dual-mode CR Vending Machine stock-anchored dynamic pricing & strict anti-arbitrage spread
 * - Server-Wide Free Market listing, purchase (with 2% tax & offline payout), and cancel/reclaim
 * - IGS Security Guard pricing & Major Shareholder 25% discount
 */
class V170FeaturesTest {

    @Test
    void goldenAbacusCutsFeesBy30PercentAndTalismanHalvesSecPenalty() {
        MarketEngine eng = new MarketEngine(new Random(9L));
        EngineConfig baseCfg = EngineConfig.defaults();
        EngineConfig abacusCfg = EngineConfig.defaults();
        abacusCfg.relicFeeMultiplier = 0.70;

        UUID p1 = UUID.randomUUID();
        UUID p2 = UUID.randomUUID();
        eng.getOrCreateAccount(p1, "NoRelic", baseCfg).addBalance(5000.0);
        eng.getOrCreateAccount(p2, "Abacus", abacusCfg).addBalance(5000.0);
        eng.getStock(StockId.DSM).setPrice(100.0);

        var r1 = eng.buySpot(p1, "NoRelic", StockId.DSM, 10, baseCfg);
        var r2 = eng.buySpot(p2, "Abacus", StockId.DSM, 10, abacusCfg);
        assertTrue(r1.success() && r2.success());
        assertEquals(r1.taxPaid() * 0.70, r2.taxPaid(), 1e-4, "Golden Abacus must cut buy tax by 30%");

        // Trigger SEC windfall audit (>400 CR profit & >=80% self sentiment) and verify Talisman halves confiscation
        eng.injectPlayerSentiment(p1, "NoRelic", StockId.DSM, 40.0, 1, baseCfg);
        eng.getStock(StockId.DSM).setPrice(200.0);
        var s1 = eng.sellSpot(p1, "NoRelic", StockId.DSM, 10, false, baseCfg);
        assertTrue(s1.success() && s1.insiderPenaltyTriggered());

        MarketEngine eng2 = new MarketEngine(new Random(9L));
        EngineConfig talismanCfg = EngineConfig.defaults();
        talismanCfg.relicSecPenaltyMultiplier = 0.50;
        eng2.getOrCreateAccount(p2, "Talisman", talismanCfg).addBalance(5000.0);
        eng2.getStock(StockId.DSM).setPrice(100.0);
        eng2.buySpot(p2, "Talisman", StockId.DSM, 10, talismanCfg);
        eng2.injectPlayerSentiment(p2, "Talisman", StockId.DSM, 40.0, 1, talismanCfg);
        eng2.getStock(StockId.DSM).setPrice(200.0);
        var s2 = eng2.sellSpot(p2, "Talisman", StockId.DSM, 10, false, talismanCfg);
        assertTrue(s2.success() && s2.insiderPenaltyTriggered());
        assertEquals(s1.confiscatedProfit() * 0.50, s2.confiscatedProfit(), 1e-3,
                "Hedging Talisman must halve SEC windfall confiscation");
    }

    @Test
    void vendingSystemMarketTracksStocksAndPreventsArbitrage() {
        MarketEngine eng = new MarketEngine(new Random(42L));
        EngineConfig cfg = EngineConfig.defaults();
        VendingMarketService vm = new VendingMarketService();
        vm.ensureDailyRotation(0L);

        assertEquals(VendingMarketService.DAILY_SELL_SLOTS, vm.getDailySellOffers().size());
        assertEquals(VendingMarketService.DAILY_BUYBACK_SLOTS, vm.getDailyBuybackOffers().size());

        // Price tracks linked stock dynamically!
        var firstSell = vm.getDailySellOffers().get(0);
        StockId linked = firstSell.getLinkedStock();
        eng.getStock(linked).setPrice(60.0);
        double dipPrice = firstSell.computeLivePrice(eng);
        eng.getStock(linked).setPrice(160.0);
        double rallyPrice = firstSell.computeLivePrice(eng);
        assertTrue(rallyPrice > dipPrice * 1.55, "System vending offer must dynamically track linked stock price");

        // Strict anti-arbitrage: for identical baseCr and stock price, buyback < sell
        VendingMarketService.DailyOffer mockSell = new VendingMarketService.DailyOffer(
                "s", "minecraft:iron_ingot", 8, StockId.DSM, 40.0, 10, false, 0);
        VendingMarketService.DailyOffer mockBuy = new VendingMarketService.DailyOffer(
                "b", "minecraft:iron_ingot", 8, StockId.DSM, 40.0, 10, true, 0);
        for (double p : new double[]{40.0, 100.0, 220.0}) {
            eng.getStock(StockId.DSM).setPrice(p);
            assertTrue(mockBuy.computeLivePrice(eng) < mockSell.computeLivePrice(eng),
                    "Buyback price must stay strictly below sell price at stock price=" + p);
        }

        // Buying deducts stock & CR; selling credits CR
        UUID pid = UUID.randomUUID();
        PlayerAccount acc = eng.getOrCreateAccount(pid, "Shopper", cfg);
        acc.addBalance(1000.0);
        int remBefore = firstSell.getRemainingStock();
        assertTrue(vm.buyFromSystem(eng, pid, "Shopper", firstSell.getOfferId(), cfg).success());
        assertEquals(remBefore - 1, firstSell.getRemainingStock());

        var firstBuy = vm.getDailyBuybackOffers().get(0);
        double balBeforeSell = acc.getBalance();
        assertTrue(vm.sellToSystem(eng, pid, "Shopper", firstBuy.getOfferId(), cfg).success());
        assertTrue(acc.getBalance() > balBeforeSell);
    }

    @Test
    void vendingFreeMarketListingBuyOfflinePayoutAndCancelWork() {
        MarketEngine eng = new MarketEngine(new Random(55L));
        EngineConfig cfg = EngineConfig.defaults();
        VendingMarketService vm = new VendingMarketService();

        UUID seller = UUID.randomUUID();
        UUID buyer = UUID.randomUUID();
        PlayerAccount sellerAcc = eng.getOrCreateAccount(seller, "Seller", cfg);
        PlayerAccount buyerAcc = eng.getOrCreateAccount(buyer, "Buyer", cfg);
        buyerAcc.addBalance(1000.0);

        var listed = vm.createFreeListing(seller, "Seller", "minecraft:diamond_pickaxe",
                "God Pickaxe", 1, 500.0, 100L, "{id:\"minecraft:diamond_pickaxe\",count:1}");
        assertTrue(listed.success());
        assertEquals(1, vm.getFreeListings().size());

        UUID lid = vm.getFreeListings().get(0).getListingId();

        // Seller cannot buy own listing
        assertFalse(vm.buyFreeListing(eng, seller, "Seller", lid, true, cfg).success());

        // Buyer purchases while seller is offline -> 2% tax (10 CR), seller gets 490 CR + offline summary!
        double sellerBefore = sellerAcc.getBalance();
        var outcome = vm.buyFreeListing(eng, buyer, "Buyer", lid, false, cfg);
        assertTrue(outcome.success());
        assertEquals(10.0, outcome.taxCr(), 1e-4);
        assertEquals(490.0, outcome.sellerNetCr(), 1e-4);
        assertEquals(sellerBefore + 490.0, sellerAcc.getBalance(), 1e-4);
        assertFalse(sellerAcc.getPendingOfflineSummary().isEmpty());
        assertTrue(vm.getFreeListings().isEmpty());

        // Listing + Cancel returns listing cleanly
        assertTrue(vm.createFreeListing(seller, "Seller", "minecraft:elytra", "Elytra", 1, 800.0, 200L, "").success());
        UUID lid2 = vm.getFreeListings().get(0).getListingId();
        assertNull(vm.cancelFreeListing(buyer, lid2, false), "Non-owner non-OP cannot cancel another player's listing");
        assertNotNull(vm.cancelFreeListing(seller, lid2, false));
        assertTrue(vm.getFreeListings().isEmpty());
    }

    @Test
    void igsSecurityGuardPricingAndMajorDiscount() {
        assertEquals(250.0, com.leif.mcstockmarket.core.FinanceService.computeIgsGuardCost(false, false), 1e-6);
        assertEquals(187.5, com.leif.mcstockmarket.core.FinanceService.computeIgsGuardCost(false, true), 1e-6);
        assertEquals(600.0, com.leif.mcstockmarket.core.FinanceService.computeIgsGuardCost(true, false), 1e-6);
        assertEquals(450.0, com.leif.mcstockmarket.core.FinanceService.computeIgsGuardCost(true, true), 1e-6);
    }
}
