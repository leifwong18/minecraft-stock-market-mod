package com.leif.mcstockmarket;

import com.leif.mcstockmarket.core.EngineConfig;
import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.PlayerAccount;
import com.leif.mcstockmarket.core.VendingMarketService;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies v1.8.0 & v1.8.1 features:
 * - Expanded 4-category CR Vending catalog (28 daily sells = 7 per category, 14 buybacks)
 * - Monotonic forceRotate() not rolled back by ensureDailyRotation(0)
 * - Handheld Online Shop shipping fee formula (5%, clamped 3..25 CR)
 * - Online ordering, 100% refund before arrival, and same-day parcel bundling with 50% extra shipping refund
 */
public class V180FeaturesTest {

    @Test
    void expandedDailyRotationCoversAllFourCategoriesEvenlyAndForceRotateSticks() {
        VendingMarketService vm = new VendingMarketService();
        vm.ensureDailyRotation(0L);

        assertEquals(VendingMarketService.DAILY_SELL_SLOTS, vm.getDailySellOffers().size());
        assertEquals(VendingMarketService.DAILY_BUYBACK_SLOTS, vm.getDailyBuybackOffers().size());

        Map<VendingMarketService.VendingCategory, Integer> counts = new EnumMap<>(VendingMarketService.VendingCategory.class);
        for (var o : vm.getDailySellOffers()) {
            counts.merge(o.getCategory(), 1, Integer::sum);
        }
        for (var cat : VendingMarketService.VendingCategory.values()) {
            assertEquals(9, counts.getOrDefault(cat, 0), "Each category should have 9 daily offers (36 total): " + cat);
        }

        // Regression test for v1.8.1: forceRotate advances day to 1, and calling ensureDailyRotation(0)
        // during ModNetwork snapshot sync must NOT roll it back to day 0!
        long beforeDay = vm.getCurrentRotationDay();
        vm.forceRotate();
        assertEquals(beforeDay + 1L, vm.getCurrentRotationDay());
        assertFalse(vm.ensureDailyRotation(0L), "ensureDailyRotation(0) must not roll back a forceRotated day");
        assertEquals(beforeDay + 1L, vm.getCurrentRotationDay());
    }

    @Test
    void onlineShopShippingOrderRefundAndSameDayBundleWork() {
        MarketEngine eng = new MarketEngine(new Random(77L));
        EngineConfig cfg = EngineConfig.defaults();
        VendingMarketService vm = new VendingMarketService();
        vm.ensureDailyRotation(0L);

        // Shipping fee bounds: 5% clamped to [3, 25] CR
        assertEquals(3.0, VendingMarketService.computeShippingFee(10.0), 1e-6);
        assertEquals(10.0, VendingMarketService.computeShippingFee(200.0), 1e-6);
        assertEquals(25.0, VendingMarketService.computeShippingFee(1800.0), 1e-6);

        UUID pid = UUID.randomUUID();
        PlayerAccount acc = eng.getOrCreateAccount(pid, "OnlineBuyer", cfg);
        acc.setBalance(10000.0);

        var offerA = vm.getDailySellOffers().get(0);
        var offerB = vm.getDailySellOffers().get(1);
        int stockBefore = offerA.getRemainingStock();
        double itemPriceA = offerA.computeLivePrice(eng);
        double shipFeeA = VendingMarketService.computeShippingFee(itemPriceA);

        // Place order #1 -> deducts item + shipping, decrements stock
        var r1 = vm.placeOnlineOrder(eng, pid, "OnlineBuyer", offerA.getOfferId(), cfg);
        assertTrue(r1.success());
        assertEquals(stockBefore - 1, offerA.getRemainingStock());
        assertEquals(10000.0 - itemPriceA - shipFeeA, acc.getBalance(), 0.02);
        assertEquals(1, vm.getPlayerPendingOrders(pid).size());

        // Refund order #1 before delivery -> 100% item price + 80% shipping refunded (20% min 1 CR cancel fee)!
        UUID oid1 = vm.getPlayerPendingOrders(pid).get(0).getOrderId();
        var refRes = vm.refundOnlineOrder(eng, pid, "OnlineBuyer", oid1, cfg);
        assertTrue(refRes.success());
        double expectedCancelFee = Math.min(shipFeeA, Math.max(1.0, Math.round(shipFeeA * VendingMarketService.ONLINE_REFUND_SHIPPING_PENALTY * 100.0) / 100.0));
        assertEquals(10000.0 - expectedCancelFee, acc.getBalance(), 0.02);
        assertEquals(stockBefore, offerA.getRemainingStock());
        assertTrue(vm.getPlayerPendingOrders(pid).isEmpty());

        // Place 2 orders on the SAME Minecraft day -> aligned delivery time, consolidated into 1 shipment
        // with 50% of the smaller shipping fee refunded!
        double balBeforeBundle = acc.getBalance();
        assertTrue(vm.placeOnlineOrder(eng, pid, "OnlineBuyer", offerA.getOfferId(), cfg).success());
        long firstDeliverTick = vm.getPlayerPendingOrders(pid).get(0).getDeliverAtTick();
        // Advance 200 ticks within the same day
        eng.advanceTick(200L);
        assertTrue(vm.placeOnlineOrder(eng, pid, "OnlineBuyer", offerB.getOfferId(), cfg).success());

        var pending = vm.getPlayerPendingOrders(pid);
        assertEquals(2, pending.size());
        assertEquals(firstDeliverTick, pending.get(1).getDeliverAtTick(),
                "Same-day orders must align to the same consolidated delivery tick");

        double ship0 = pending.get(0).getShippingFeeCr();
        double ship1 = pending.get(1).getShippingFeeCr();
        double expectedRefund = Math.round(((ship0 + ship1) - Math.max(ship0, ship1)) * 0.50 * 100.0) / 100.0;
        double balAfterOrdering = acc.getBalance();

        assertNull(vm.pollAndConsolidateDueOrders(eng, pid, "OnlineBuyer", firstDeliverTick - 1L, cfg));
        var shipment = vm.pollAndConsolidateDueOrders(eng, pid, "OnlineBuyer", firstDeliverTick, cfg);
        assertNotNull(shipment, "Same-day orders should consolidate into ONE single parcel shipment");
        assertEquals(2, shipment.orders().size());
        assertEquals(expectedRefund, shipment.shippingRefundCr(), 0.02);
        assertEquals(balAfterOrdering + expectedRefund, acc.getBalance(), 0.02);
        assertTrue(balBeforeBundle > acc.getBalance());
        assertTrue(vm.getPlayerPendingOrders(pid).isEmpty());
    }
}
