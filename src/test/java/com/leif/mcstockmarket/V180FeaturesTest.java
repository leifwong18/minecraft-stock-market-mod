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
 * Verifies v1.8.0 features:
 * - Expanded 4-category CR Vending catalog (16 daily sells = 4 per category, 8 buybacks)
 * - Handheld Online Shop shipping fee formula (5%, clamped 3..25 CR)
 * - Online ordering, 100% refund before arrival (restoring stock & balance), and 24,000-tick delivery maturity
 */
public class V180FeaturesTest {

    @Test
    void expandedDailyRotationCoversAllFourCategoriesEvenly() {
        VendingMarketService vm = new VendingMarketService();
        vm.ensureDailyRotation(1L);

        assertEquals(VendingMarketService.DAILY_SELL_SLOTS, vm.getDailySellOffers().size());
        assertEquals(VendingMarketService.DAILY_BUYBACK_SLOTS, vm.getDailyBuybackOffers().size());

        Map<VendingMarketService.VendingCategory, Integer> counts = new EnumMap<>(VendingMarketService.VendingCategory.class);
        for (var o : vm.getDailySellOffers()) {
            counts.merge(o.getCategory(), 1, Integer::sum);
        }
        for (var cat : VendingMarketService.VendingCategory.values()) {
            assertEquals(4, counts.getOrDefault(cat, 0), "Each category should have 4 daily offers: " + cat);
        }
    }

    @Test
    void onlineShopShippingOrderRefundAndOneDayDeliveryWork() {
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
        acc.setBalance(5000.0);

        var offer = vm.getDailySellOffers().get(0);
        int stockBefore = offer.getRemainingStock();
        double itemPrice = offer.computeLivePrice(eng);
        double shipFee = VendingMarketService.computeShippingFee(itemPrice);

        // Place order #1 -> deducts item + shipping, decrements stock
        var r1 = vm.placeOnlineOrder(eng, pid, "OnlineBuyer", offer.getOfferId(), cfg);
        assertTrue(r1.success());
        assertEquals(stockBefore - 1, offer.getRemainingStock());
        assertEquals(5000.0 - itemPrice - shipFee, acc.getBalance(), 0.02);
        assertEquals(1, vm.getPlayerPendingOrders(pid).size());

        // Refund order #1 before delivery -> 100% refunded & stock restored!
        UUID oid1 = vm.getPlayerPendingOrders(pid).get(0).getOrderId();
        var refRes = vm.refundOnlineOrder(eng, pid, "OnlineBuyer", oid1, cfg);
        assertTrue(refRes.success());
        assertEquals(5000.0, acc.getBalance(), 0.02);
        assertEquals(stockBefore, offer.getRemainingStock());
        assertTrue(vm.getPlayerPendingOrders(pid).isEmpty());

        // Place order #2 -> NOT due before 24,000 ticks, DUE at +24,000 ticks!
        assertTrue(vm.placeOnlineOrder(eng, pid, "OnlineBuyer", offer.getOfferId(), cfg).success());
        long orderedTick = eng.getMarketTick();
        assertTrue(vm.pollDueOrdersForPlayer(pid, orderedTick + 23_999L).isEmpty());
        var due = vm.pollDueOrdersForPlayer(pid, orderedTick + VendingMarketService.DELIVERY_DELAY_TICKS);
        assertEquals(1, due.size());
        assertEquals(offer.getItemId(), due.get(0).getItemId());
        assertEquals(offer.getBundleQty(), due.get(0).getCount());
        assertTrue(vm.getPlayerPendingOrders(pid).isEmpty());
    }
}
