package com.leif.mcstockmarket.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Pure-Java Dual-Mode CR Vending Market Engine (v1.7.0):
 * 1) System Daily Market (singleplayer & multiplayer):
 *    - Automatically rotates 6 daily sell offers + 4 daily buyback offers each Minecraft day (24,000 ticks).
 *    - Prices are 100% driven by live linked stock prices (NEVER manually editable by placer or OP!).
 *    - Strict anti-arbitrage spread: buyback price is 0.68x of base market curve while sell price is >= 1.00x.
 * 2) Server-Wide Player Free Market:
 *    - Global cloud consignment board shared across ALL CR Vending Machines on the server.
 *    - Preserves full serialized item data (enchantments, shulker contents, stock certificates, relic durability).
 *    - Max 8 active listings per player, 2% clearing fee on sale, instant offline seller payout.
 */
public class VendingMarketService {
    public static final int DAILY_SELL_SLOTS = 6;
    public static final int DAILY_BUYBACK_SLOTS = 4;
    public static final int MAX_LISTINGS_PER_PLAYER = 8;
    public static final double FREE_MARKET_TAX_RATE = 0.02;
    public static final double BUYBACK_RATIO = 0.75;

    public record CatalogItem(
            String id,
            String itemId,
            int bundleQty,
            StockId linkedStock,
            double baseCr,
            int dailyMaxStock
    ) {}

    public static class DailyOffer {
        private final String offerId;
        private final String itemId;
        private final int bundleQty;
        private final StockId linkedStock;
        private final double baseCr;
        private final int maxStock;
        private final boolean buyback;
        private int usedStock;

        public DailyOffer(String offerId, String itemId, int bundleQty, StockId linkedStock,
                          double baseCr, int maxStock, boolean buyback, int usedStock) {
            this.offerId = offerId;
            this.itemId = itemId;
            this.bundleQty = Math.max(1, bundleQty);
            this.linkedStock = linkedStock;
            this.baseCr = Math.max(1.0, baseCr);
            this.maxStock = Math.max(1, maxStock);
            this.buyback = buyback;
            this.usedStock = Math.max(0, Math.min(maxStock, usedStock));
        }

        public String getOfferId() { return offerId; }
        public String getItemId() { return itemId; }
        public int getBundleQty() { return bundleQty; }
        public StockId getLinkedStock() { return linkedStock; }
        public double getBaseCr() { return baseCr; }
        public int getMaxStock() { return maxStock; }
        public boolean isBuyback() { return buyback; }
        public int getUsedStock() { return usedStock; }
        public int getRemainingStock() { return Math.max(0, maxStock - usedStock); }
        public void incrementUsed() { if (usedStock < maxStock) usedStock++; }

        /**
         * Live stock-anchored price. Anchored to 1 Emerald = 10 CR with a smooth elasticity curve
         * so prices respond dynamically to stock trends without exploding during bull runs.
         */
        public double computeLivePrice(MarketEngine engine) {
            double stockPrice = engine.getStock(linkedStock).getPrice();
            double ratio = Math.max(0.45, Math.min(2.20, stockPrice / 100.0));
            double marketCurve = Math.pow(ratio, 0.55);
            if (buyback) {
                // Slight scarcity discount as more players dump into buyback quota
                double fillRatio = (double) usedStock / Math.max(1, maxStock);
                double dumpAdj = 1.0 - 0.08 * fillRatio;
                return Math.max(1.0, round2(baseCr * marketCurve * BUYBACK_RATIO * dumpAdj));
            } else {
                // Slight demand premium as daily sell stock gets bought down
                double soldRatio = (double) usedStock / Math.max(1, maxStock);
                double demandMult = 1.0 + 0.14 * soldRatio;
                return Math.max(1.0, round2(baseCr * marketCurve * demandMult));
            }
        }
    }

    public static class FreeListing {
        private final UUID listingId;
        private final UUID sellerId;
        private final String sellerName;
        private final String itemId;
        private final String displayName;
        private final int count;
        private final double priceCr;
        private final long createdTick;
        private final String serializedNbt; // Full ItemStack NBT (SNBT) preserving all components/enchantments

        public FreeListing(UUID listingId, UUID sellerId, String sellerName, String itemId,
                           String displayName, int count, double priceCr, long createdTick, String serializedNbt) {
            this.listingId = listingId;
            this.sellerId = sellerId;
            this.sellerName = sellerName != null ? sellerName : "Unknown";
            this.itemId = itemId != null ? itemId : "minecraft:stone";
            this.displayName = displayName != null ? displayName : itemId;
            this.count = Math.max(1, count);
            this.priceCr = Math.max(1.0, round2(priceCr));
            this.createdTick = createdTick;
            this.serializedNbt = serializedNbt != null ? serializedNbt : "";
        }

        public UUID getListingId() { return listingId; }
        public UUID getSellerId() { return sellerId; }
        public String getSellerName() { return sellerName; }
        public String getItemId() { return itemId; }
        public String getDisplayName() { return displayName; }
        public int getCount() { return count; }
        public double getPriceCr() { return priceCr; }
        public long getCreatedTick() { return createdTick; }
        public String getSerializedNbt() { return serializedNbt; }
    }

    // Rebalanced survival goods pool (16 items anchored cleanly to 1 Emerald = 10 CR, 1 Diamond = 100 CR)
    private static final List<CatalogItem> SELL_CATALOG = List.of(
            new CatalogItem("sell_iron", "minecraft:iron_ingot", 8, StockId.DSM, 18.0, 12),
            new CatalogItem("sell_gold", "minecraft:gold_ingot", 6, StockId.DSM, 22.0, 10),
            new CatalogItem("sell_coal", "minecraft:coal", 16, StockId.DSM, 10.0, 16),
            new CatalogItem("sell_quartz", "minecraft:quartz", 16, StockId.RST, 16.0, 12),
            new CatalogItem("sell_redstone", "minecraft:redstone", 24, StockId.RST, 16.0, 12),
            new CatalogItem("sell_xp", "minecraft:experience_bottle", 4, StockId.RST, 24.0, 10),
            new CatalogItem("sell_slime", "minecraft:slime_ball", 6, StockId.RST, 24.0, 8),
            new CatalogItem("sell_pearl", "minecraft:ender_pearl", 4, StockId.EEX, 24.0, 10),
            new CatalogItem("sell_firework", "minecraft:firework_rocket", 16, StockId.EEX, 14.0, 14),
            new CatalogItem("sell_gapple", "minecraft:golden_apple", 1, StockId.VAG, 40.0, 6),
            new CatalogItem("sell_carrot", "minecraft:golden_carrot", 8, StockId.VAG, 16.0, 12),
            new CatalogItem("sell_bricks", "minecraft:stone_bricks", 32, StockId.BKC, 10.0, 16),
            new CatalogItem("sell_lantern", "minecraft:sea_lantern", 4, StockId.BKC, 20.0, 10),
            new CatalogItem("sell_blaze", "minecraft:blaze_rod", 3, StockId.IGS, 28.0, 8),
            new CatalogItem("sell_arrow", "minecraft:arrow", 24, StockId.IGS, 12.0, 14),
            new CatalogItem("sell_nametag", "minecraft:name_tag", 1, StockId.EEX, 45.0, 4)
    );

    // Rebalanced buyback demand pool (12 common survival outputs across all 6 stocks)
    private static final List<CatalogItem> BUYBACK_CATALOG = List.of(
            new CatalogItem("buy_iron", "minecraft:iron_ingot", 8, StockId.DSM, 18.0, 10),
            new CatalogItem("buy_copper", "minecraft:copper_ingot", 16, StockId.DSM, 14.0, 12),
            new CatalogItem("buy_gold", "minecraft:gold_ingot", 6, StockId.DSM, 22.0, 8),
            new CatalogItem("buy_wheat", "minecraft:wheat", 24, StockId.VAG, 14.0, 12),
            new CatalogItem("buy_beef", "minecraft:cooked_beef", 12, StockId.VAG, 18.0, 10),
            new CatalogItem("buy_stone_bricks", "minecraft:stone_bricks", 32, StockId.BKC, 10.0, 12),
            new CatalogItem("buy_glass", "minecraft:glass", 32, StockId.BKC, 14.0, 10),
            new CatalogItem("buy_redstone", "minecraft:redstone", 24, StockId.RST, 16.0, 10),
            new CatalogItem("buy_quartz", "minecraft:quartz", 16, StockId.RST, 16.0, 10),
            new CatalogItem("buy_pearl", "minecraft:ender_pearl", 4, StockId.EEX, 24.0, 8),
            new CatalogItem("buy_gunpowder", "minecraft:gunpowder", 12, StockId.IGS, 20.0, 10),
            new CatalogItem("buy_bone", "minecraft:bone", 16, StockId.IGS, 14.0, 12)
    );

    private long currentRotationDay = -1L;
    private final List<DailyOffer> dailySellOffers = new ArrayList<>();
    private final List<DailyOffer> dailyBuybackOffers = new ArrayList<>();
    private final List<FreeListing> freeListings = new ArrayList<>();

    public VendingMarketService() {
        ensureDailyRotation(0L);
    }

    public long getCurrentRotationDay() { return currentRotationDay; }
    public List<DailyOffer> getDailySellOffers() { return dailySellOffers; }
    public List<DailyOffer> getDailyBuybackOffers() { return dailyBuybackOffers; }
    public List<FreeListing> getFreeListings() { return freeListings; }

    public void setCurrentRotationDay(long day) {
        this.currentRotationDay = day;
    }

    /**
     * Rotates daily system sell & buyback offers deterministically when the Minecraft day advances.
     */
    public boolean ensureDailyRotation(long currentDay) {
        if (currentDay == currentRotationDay && !dailySellOffers.isEmpty() && !dailyBuybackOffers.isEmpty()) {
            return false;
        }
        this.currentRotationDay = currentDay;
        this.dailySellOffers.clear();
        this.dailyBuybackOffers.clear();

        Random rng = new Random(0x5A17_BEEFL ^ (currentDay * 1_000_003L));

        List<CatalogItem> sellPool = new ArrayList<>(SELL_CATALOG);
        Collections.shuffle(sellPool, rng);
        for (int i = 0; i < Math.min(DAILY_SELL_SLOTS, sellPool.size()); i++) {
            CatalogItem c = sellPool.get(i);
            dailySellOffers.add(new DailyOffer(c.id(), c.itemId(), c.bundleQty(), c.linkedStock(),
                    c.baseCr(), c.dailyMaxStock(), false, 0));
        }

        List<CatalogItem> buyPool = new ArrayList<>(BUYBACK_CATALOG);
        Collections.shuffle(buyPool, rng);
        for (int i = 0; i < Math.min(DAILY_BUYBACK_SLOTS, buyPool.size()); i++) {
            CatalogItem c = buyPool.get(i);
            dailyBuybackOffers.add(new DailyOffer(c.id(), c.itemId(), c.bundleQty(), c.linkedStock(),
                    c.baseCr(), c.dailyMaxStock(), true, 0));
        }
        return true;
    }

    public DailyOffer findSellOffer(String offerId) {
        for (DailyOffer o : dailySellOffers) {
            if (o.getOfferId().equals(offerId)) return o;
        }
        return null;
    }

    public DailyOffer findBuybackOffer(String offerId) {
        for (DailyOffer o : dailyBuybackOffers) {
            if (o.getOfferId().equals(offerId)) return o;
        }
        return null;
    }

    /**
     * Executes a purchase from the System Daily Market (CR deducted from buyer account).
     */
    public FinanceService.ActionResult buyFromSystem(MarketEngine engine, UUID playerId, String playerName,
                                                     String offerId, EngineConfig cfg) {
        ensureDailyRotation(engine.getMarketTick() / MarketEngine.TICKS_PER_DAY);
        DailyOffer offer = findSellOffer(offerId);
        if (offer == null) {
            return FinanceService.ActionResult.fail("msg.mc_stock_market.vending.offer_expired");
        }
        if (offer.getRemainingStock() <= 0) {
            return FinanceService.ActionResult.fail("msg.mc_stock_market.vending.sold_out");
        }
        PlayerAccount acc = engine.getOrCreateAccount(playerId, playerName, cfg);
        double price = offer.computeLivePrice(engine);
        if (acc.getBalance() + 1e-6 < price) {
            return FinanceService.ActionResult.fail("msg.mc_stock_market.insufficient_balance",
                    String.format("%.2f", price), String.format("%.2f", acc.getBalance()));
        }
        acc.addBalance(-price);
        offer.incrementUsed();
        acc.addTradeRecord(new TradeRecord(engine.getMarketTick(), "SHOP-", offer.getLinkedStock().getCode(),
                offer.getBundleQty(), price / offer.getBundleQty(), price, 0.0));
        // Mild real-economy demand pulse on linked stock
        engine.injectSystemSentiment(offer.getLinkedStock(), 1.5, false);
        return FinanceService.ActionResult.ok("msg.mc_stock_market.vending.buy_ok",
                offer.getBundleQty(), String.format("%.2f", price));
    }

    /**
     * Executes a sale to the System Daily Buyback Market (CR credited to seller account; caller removes items first).
     */
    public FinanceService.ActionResult sellToSystem(MarketEngine engine, UUID playerId, String playerName,
                                                    String offerId, EngineConfig cfg) {
        ensureDailyRotation(engine.getMarketTick() / MarketEngine.TICKS_PER_DAY);
        DailyOffer offer = findBuybackOffer(offerId);
        if (offer == null) {
            return FinanceService.ActionResult.fail("msg.mc_stock_market.vending.offer_expired");
        }
        if (offer.getRemainingStock() <= 0) {
            return FinanceService.ActionResult.fail("msg.mc_stock_market.vending.quota_full");
        }
        PlayerAccount acc = engine.getOrCreateAccount(playerId, playerName, cfg);
        double payout = offer.computeLivePrice(engine);
        acc.addBalance(payout);
        offer.incrementUsed();
        acc.addTradeRecord(new TradeRecord(engine.getMarketTick(), "SHOP+", offer.getLinkedStock().getCode(),
                offer.getBundleQty(), payout / offer.getBundleQty(), payout, 0.0));
        // Mild supply impulse on linked stock
        engine.injectSystemSentiment(offer.getLinkedStock(), 1.0, false);
        return FinanceService.ActionResult.ok("msg.mc_stock_market.vending.sell_ok",
                offer.getBundleQty(), String.format("%.2f", payout));
    }

    public int countPlayerListings(UUID sellerId) {
        int c = 0;
        for (FreeListing l : freeListings) {
            if (l.getSellerId().equals(sellerId)) c++;
        }
        return c;
    }

    public FinanceService.ActionResult createFreeListing(UUID sellerId, String sellerName, String itemId,
                                                         String displayName, int count, double priceCr,
                                                         long marketTick, String serializedNbt) {
        if (count <= 0 || priceCr < 1.0 || priceCr > 1_000_000.0) {
            return FinanceService.ActionResult.fail("msg.mc_stock_market.vending.invalid_price");
        }
        if (countPlayerListings(sellerId) >= MAX_LISTINGS_PER_PLAYER) {
            return FinanceService.ActionResult.fail("msg.mc_stock_market.vending.max_listings", MAX_LISTINGS_PER_PLAYER);
        }
        FreeListing listing = new FreeListing(UUID.randomUUID(), sellerId, sellerName, itemId,
                displayName, count, priceCr, marketTick, serializedNbt);
        freeListings.add(0, listing);
        return FinanceService.ActionResult.ok("msg.mc_stock_market.vending.listed_ok",
                displayName, count, String.format("%.2f", listing.getPriceCr()));
    }

    public FreeListing findFreeListing(UUID listingId) {
        for (FreeListing l : freeListings) {
            if (l.getListingId().equals(listingId)) return l;
        }
        return null;
    }

    public record FreeTradeOutcome(boolean success, String key, Object[] args, FreeListing listing,
                                   double sellerNetCr, double taxCr) {}

    /**
     * Buys a player's Free Market listing: deducts CR from buyer, credits 98% to seller (even offline!).
     */
    public FreeTradeOutcome buyFreeListing(MarketEngine engine, UUID buyerId, String buyerName,
                                           UUID listingId, boolean sellerOnline, EngineConfig cfg) {
        Iterator<FreeListing> it = freeListings.iterator();
        while (it.hasNext()) {
            FreeListing listing = it.next();
            if (!listing.getListingId().equals(listingId)) continue;
            if (listing.getSellerId().equals(buyerId)) {
                return new FreeTradeOutcome(false, "msg.mc_stock_market.vending.cant_buy_own",
                        new Object[0], null, 0.0, 0.0);
            }
            PlayerAccount buyer = engine.getOrCreateAccount(buyerId, buyerName, cfg);
            double price = listing.getPriceCr();
            if (buyer.getBalance() + 1e-6 < price) {
                return new FreeTradeOutcome(false, "msg.mc_stock_market.insufficient_balance",
                        new Object[]{String.format("%.2f", price), String.format("%.2f", buyer.getBalance())},
                        null, 0.0, 0.0);
            }

            double tax = round2(price * FREE_MARKET_TAX_RATE);
            double net = round2(price - tax);

            buyer.addBalance(-price);
            buyer.addTradeRecord(new TradeRecord(engine.getMarketTick(), "MKT-", "FREE",
                    listing.getCount(), price / listing.getCount(), price, 0.0));

            PlayerAccount seller = engine.getOrCreateAccount(listing.getSellerId(), listing.getSellerName(), cfg);
            seller.addBalance(net);
            seller.addTradeRecord(new TradeRecord(engine.getMarketTick(), "MKT+", "FREE",
                    listing.getCount(), net / listing.getCount(), net, 0.0));
            if (!sellerOnline) {
                seller.addOfflineSummary(String.format("Free Market Sold: %s x%d -> +%.2f CR (Buyer: %s)",
                        listing.getDisplayName(), listing.getCount(), net, buyerName));
            }

            it.remove();
            return new FreeTradeOutcome(true, "msg.mc_stock_market.vending.free_buy_ok",
                    new Object[]{listing.getDisplayName(), listing.getCount(), String.format("%.2f", price)},
                    listing, net, tax);
        }
        return new FreeTradeOutcome(false, "msg.mc_stock_market.vending.listing_gone",
                new Object[0], null, 0.0, 0.0);
    }

    public FreeListing cancelFreeListing(UUID requesterId, UUID listingId, boolean isOp) {
        Iterator<FreeListing> it = freeListings.iterator();
        while (it.hasNext()) {
            FreeListing listing = it.next();
            if (listing.getListingId().equals(listingId)) {
                if (isOp || listing.getSellerId().equals(requesterId)) {
                    it.remove();
                    return listing;
                }
                return null;
            }
        }
        return null;
    }

    public static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
