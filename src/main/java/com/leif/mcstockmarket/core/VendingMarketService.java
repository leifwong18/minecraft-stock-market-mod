package com.leif.mcstockmarket.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * Pure-Java Dual-Mode CR Vending Market & Consolidated Online Express Engine (v1.8.1):
 * 1) System Daily Market (singleplayer & multiplayer):
 *    - 72 curated items across 4 categories (Building, Mining/Tech, Farm/Supply, Rare/Luxury).
 *    - Automatically rotates 28 daily sell offers (7 per category!) + 14 daily buyback offers each MC day.
 *    - Fixed rotation monotonicity so manual refreshes never roll back during snapshot sync.
 *    - Strict anti-arbitrage spread: buyback ratio 0.75x < sell price >= 1.00x.
 * 2) Server-Wide Player Free Market:
 *    - Global cloud consignment board shared across ALL CR Vending Machines on the server.
 * 3) Handheld Online Express Shop with Same-Day Parcel Consolidation:
 *    - Modest 5% shipping fee (min 3 CR, max 25 CR); 100% refundable anytime before delivery.
 *    - Multiple orders placed on the SAME Minecraft day align to the same arrival time, consolidate
 *      into ONE single 1-slot Express Parcel containing all items, and automatically refund 50% of
 *      the extra orders' shipping fees back to the player's CR balance!
 */
public class VendingMarketService {
    public static final int DAILY_SELL_SLOTS = 28;    // 7 per category
    public static final int DAILY_BUYBACK_SLOTS = 14; // 14 daily buybacks
    public static final int MAX_LISTINGS_PER_PLAYER = 8;
    public static final int MAX_PENDING_ORDERS_PER_PLAYER = 16;
    public static final double FREE_MARKET_TAX_RATE = 0.02;
    public static final double BUYBACK_RATIO = 0.75;
    public static final long DELIVERY_DELAY_TICKS = 24_000L; // 1 Minecraft day
    public static final double SHIPPING_RATE = 0.05;
    public static final double MIN_SHIPPING_CR = 3.0;
    public static final double MAX_SHIPPING_CR = 25.0;
    public static final double BUNDLE_SHIPPING_REFUND_RATE = 0.50; // 50% refund on extra same-day orders' shipping

    public enum VendingCategory {
        BUILDING("building"),
        MINING_TECH("mining_tech"),
        FARM_SUPPLY("farm_supply"),
        RARE_LUXURY("rare_luxury");

        private final String code;

        VendingCategory(String code) {
            this.code = code;
        }

        public String getCode() { return code; }

        public String getTranslationKey() {
            return "gui.mc_stock_market.vending.cat." + code;
        }

        public static VendingCategory fromCode(String s) {
            if (s != null) {
                for (VendingCategory c : values()) {
                    if (c.code.equalsIgnoreCase(s) || c.name().equalsIgnoreCase(s)) return c;
                }
            }
            return MINING_TECH;
        }
    }

    public record CatalogItem(
            String id,
            String itemId,
            int bundleQty,
            StockId linkedStock,
            VendingCategory category,
            double baseCr,
            int dailyMaxStock
    ) {}

    public static class DailyOffer {
        private final String offerId;
        private final String itemId;
        private final int bundleQty;
        private final StockId linkedStock;
        private final VendingCategory category;
        private final double baseCr;
        private final int maxStock;
        private final boolean buyback;
        private int usedStock;

        public DailyOffer(String offerId, String itemId, int bundleQty, StockId linkedStock,
                          double baseCr, int maxStock, boolean buyback, int usedStock) {
            this(offerId, itemId, bundleQty, linkedStock, inferCategory(offerId, linkedStock),
                    baseCr, maxStock, buyback, usedStock);
        }

        public DailyOffer(String offerId, String itemId, int bundleQty, StockId linkedStock,
                          VendingCategory category, double baseCr, int maxStock, boolean buyback, int usedStock) {
            this.offerId = offerId;
            this.itemId = itemId;
            this.bundleQty = Math.max(1, bundleQty);
            this.linkedStock = linkedStock;
            this.category = category != null ? category : inferCategory(offerId, linkedStock);
            this.baseCr = Math.max(1.0, baseCr);
            this.maxStock = Math.max(1, maxStock);
            this.buyback = buyback;
            this.usedStock = Math.max(0, Math.min(maxStock, usedStock));
        }

        public String getOfferId() { return offerId; }
        public String getItemId() { return itemId; }
        public int getBundleQty() { return bundleQty; }
        public StockId getLinkedStock() { return linkedStock; }
        public VendingCategory getCategory() { return category; }
        public double getBaseCr() { return baseCr; }
        public int getMaxStock() { return maxStock; }
        public boolean isBuyback() { return buyback; }
        public int getUsedStock() { return usedStock; }
        public int getRemainingStock() { return Math.max(0, maxStock - usedStock); }
        public void incrementUsed() { if (usedStock < maxStock) usedStock++; }
        public void decrementUsed() { if (usedStock > 0) usedStock--; }

        public double computeLivePrice(MarketEngine engine) {
            double stockPrice = engine.getStock(linkedStock).getPrice();
            double ratio = Math.max(0.45, Math.min(2.20, stockPrice / 100.0));
            double exponent = (category == VendingCategory.RARE_LUXURY) ? 0.25 : 0.55;
            double marketCurve = Math.pow(ratio, exponent);
            if (buyback) {
                double fillRatio = (double) usedStock / Math.max(1, maxStock);
                double dumpAdj = 1.0 - 0.08 * fillRatio;
                double macroMult = engine.getMacroSeason() != null ? engine.getMacroSeason().getVendingBuybackMultiplier() : 1.0;
                return Math.max(1.0, round2(baseCr * marketCurve * BUYBACK_RATIO * dumpAdj * macroMult));
            } else {
                double soldRatio = (double) usedStock / Math.max(1, maxStock);
                double demandMult = 1.0 + 0.12 * soldRatio;
                double macroMult = engine.getMacroSeason() != null ? engine.getMacroSeason().getVendingSellMultiplier() : 1.0;
                return Math.max(1.0, round2(baseCr * marketCurve * demandMult * macroMult));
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
        private final String serializedNbt;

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

    public static class OnlineOrder {
        private final UUID orderId;
        private final UUID buyerId;
        private final String buyerName;
        private final String offerId;
        private final String itemId;
        private final int count;
        private final double itemPriceCr;
        private final double shippingFeeCr;
        private final long orderedTick;
        private long deliverAtTick;

        public OnlineOrder(UUID orderId, UUID buyerId, String buyerName, String offerId,
                           String itemId, int count, double itemPriceCr, double shippingFeeCr,
                           long orderedTick, long deliverAtTick) {
            this.orderId = orderId;
            this.buyerId = buyerId;
            this.buyerName = buyerName != null ? buyerName : "Player";
            this.offerId = offerId != null ? offerId : "";
            this.itemId = itemId != null ? itemId : "minecraft:stone";
            this.count = Math.max(1, count);
            this.itemPriceCr = Math.max(1.0, round2(itemPriceCr));
            this.shippingFeeCr = Math.max(0.0, round2(shippingFeeCr));
            this.orderedTick = orderedTick;
            this.deliverAtTick = deliverAtTick;
        }

        public UUID getOrderId() { return orderId; }
        public UUID getBuyerId() { return buyerId; }
        public String getBuyerName() { return buyerName; }
        public String getOfferId() { return offerId; }
        public String getItemId() { return itemId; }
        public int getCount() { return count; }
        public double getItemPriceCr() { return itemPriceCr; }
        public double getShippingFeeCr() { return shippingFeeCr; }
        public double getTotalPaidCr() { return round2(itemPriceCr + shippingFeeCr); }
        public long getOrderedTick() { return orderedTick; }
        public long getDeliverAtTick() { return deliverAtTick; }
        public void setDeliverAtTick(long tick) { this.deliverAtTick = tick; }
        public long getRemainingTicks(long currentTick) { return Math.max(0L, deliverAtTick - currentTick); }
    }

    public record ConsolidatedShipment(
            List<OnlineOrder> orders,
            double netPaidCr,
            double shippingRefundCr
    ) {}

    // =========================================================================
    // 72-ITEM EXPANDED CATEGORIZED SELL CATALOG (20 Build / 18 Tech / 16 Supply / 18 Rare)
    // =========================================================================
    private static final List<CatalogItem> SELL_CATALOG = List.of(
            // --- 1. BUILDING & ARCHITECTURE (20 items) ---
            new CatalogItem("bld_bricks",      "minecraft:stone_bricks",          32, StockId.BKC, VendingCategory.BUILDING, 10.0, 16),
            new CatalogItem("bld_deepslate",   "minecraft:deepslate_bricks",      32, StockId.BKC, VendingCategory.BUILDING, 12.0, 16),
            new CatalogItem("bld_quartz",      "minecraft:quartz_block",          16, StockId.BKC, VendingCategory.BUILDING, 18.0, 14),
            new CatalogItem("bld_smooth",      "minecraft:smooth_stone",          32, StockId.BKC, VendingCategory.BUILDING, 12.0, 16),
            new CatalogItem("bld_concrete",    "minecraft:white_concrete",        32, StockId.BKC, VendingCategory.BUILDING, 14.0, 14),
            new CatalogItem("bld_black_conc",  "minecraft:black_concrete",        32, StockId.BKC, VendingCategory.BUILDING, 14.0, 14),
            new CatalogItem("bld_terracotta",  "minecraft:terracotta",            32, StockId.BKC, VendingCategory.BUILDING, 12.0, 14),
            new CatalogItem("bld_calcite",     "minecraft:calcite",               32, StockId.BKC, VendingCategory.BUILDING, 16.0, 14),
            new CatalogItem("bld_dark_oak",    "minecraft:dark_oak_log",          32, StockId.BKC, VendingCategory.BUILDING, 14.0, 14),
            new CatalogItem("bld_spruce",      "minecraft:spruce_log",            32, StockId.BKC, VendingCategory.BUILDING, 12.0, 14),
            new CatalogItem("bld_cherry",      "minecraft:cherry_log",            32, StockId.BKC, VendingCategory.BUILDING, 16.0, 14),
            new CatalogItem("bld_moss",        "minecraft:moss_block",            32, StockId.VAG, VendingCategory.BUILDING, 12.0, 14),
            new CatalogItem("bld_lantern",     "minecraft:lantern",                8, StockId.BKC, VendingCategory.BUILDING, 14.0, 12),
            new CatalogItem("bld_soul_lant",   "minecraft:soul_lantern",           8, StockId.BKC, VendingCategory.BUILDING, 16.0, 12),
            new CatalogItem("bld_sea_lantern", "minecraft:sea_lantern",            6, StockId.BKC, VendingCategory.BUILDING, 24.0, 10),
            new CatalogItem("bld_froglight",   "minecraft:pearlescent_froglight",  6, StockId.BKC, VendingCategory.BUILDING, 28.0, 10),
            new CatalogItem("bld_prismarine",  "minecraft:prismarine_bricks",     24, StockId.BKC, VendingCategory.BUILDING, 22.0, 12),
            new CatalogItem("bld_tinted",      "minecraft:tinted_glass",          16, StockId.BKC, VendingCategory.BUILDING, 20.0, 12),
            new CatalogItem("bld_copper",      "minecraft:copper_block",           8, StockId.DSM, VendingCategory.BUILDING, 18.0, 12),
            new CatalogItem("bld_obsidian",    "minecraft:obsidian",               8, StockId.BKC, VendingCategory.BUILDING, 26.0, 10),

            // --- 2. MINING & REDSTONE TECH (18 items) ---
            new CatalogItem("tec_coal",        "minecraft:coal",                  16, StockId.DSM, VendingCategory.MINING_TECH, 10.0, 16),
            new CatalogItem("tec_iron",        "minecraft:iron_ingot",             8, StockId.DSM, VendingCategory.MINING_TECH, 18.0, 14),
            new CatalogItem("tec_gold",        "minecraft:gold_ingot",             6, StockId.DSM, VendingCategory.MINING_TECH, 22.0, 12),
            new CatalogItem("tec_redstone",    "minecraft:redstone",              24, StockId.RST, VendingCategory.MINING_TECH, 16.0, 14),
            new CatalogItem("tec_quartz",      "minecraft:quartz",                16, StockId.RST, VendingCategory.MINING_TECH, 16.0, 14),
            new CatalogItem("tec_lapis",       "minecraft:lapis_lazuli",          16, StockId.DSM, VendingCategory.MINING_TECH, 16.0, 14),
            new CatalogItem("tec_amethyst",    "minecraft:amethyst_shard",        16, StockId.DSM, VendingCategory.MINING_TECH, 18.0, 12),
            new CatalogItem("tec_glowstone",   "minecraft:glowstone",              8, StockId.RST, VendingCategory.MINING_TECH, 18.0, 12),
            new CatalogItem("tec_slime",       "minecraft:slime_ball",             6, StockId.RST, VendingCategory.MINING_TECH, 24.0, 10),
            new CatalogItem("tec_observer",    "minecraft:observer",               4, StockId.RST, VendingCategory.MINING_TECH, 22.0, 10),
            new CatalogItem("tec_hopper",      "minecraft:hopper",                 4, StockId.RST, VendingCategory.MINING_TECH, 28.0, 10),
            new CatalogItem("tec_piston",      "minecraft:sticky_piston",          4, StockId.RST, VendingCategory.MINING_TECH, 24.0, 10),
            new CatalogItem("tec_sculk",       "minecraft:sculk_sensor",           2, StockId.RST, VendingCategory.MINING_TECH, 34.0, 8),
            new CatalogItem("tec_rail",        "minecraft:powered_rail",           8, StockId.EEX, VendingCategory.MINING_TECH, 24.0, 12),
            new CatalogItem("tec_xp",          "minecraft:experience_bottle",      4, StockId.RST, VendingCategory.MINING_TECH, 24.0, 12),
            new CatalogItem("tec_pearl",       "minecraft:ender_pearl",            4, StockId.EEX, VendingCategory.MINING_TECH, 24.0, 12),
            new CatalogItem("tec_blaze",       "minecraft:blaze_rod",              3, StockId.IGS, VendingCategory.MINING_TECH, 28.0, 10),
            new CatalogItem("tec_breeze",      "minecraft:breeze_rod",             3, StockId.IGS, VendingCategory.MINING_TECH, 36.0, 8),

            // --- 3. FARMING, FOOD & COMBAT SUPPLIES (16 items) ---
            new CatalogItem("sup_arrow",       "minecraft:arrow",                 24, StockId.IGS, VendingCategory.FARM_SUPPLY, 12.0, 16),
            new CatalogItem("sup_spectral",    "minecraft:spectral_arrow",        16, StockId.IGS, VendingCategory.FARM_SUPPLY, 18.0, 12),
            new CatalogItem("sup_firework",    "minecraft:firework_rocket",       16, StockId.EEX, VendingCategory.FARM_SUPPLY, 14.0, 16),
            new CatalogItem("sup_wind_chg",    "minecraft:wind_charge",           16, StockId.EEX, VendingCategory.FARM_SUPPLY, 20.0, 12),
            new CatalogItem("sup_carrot",      "minecraft:golden_carrot",          8, StockId.VAG, VendingCategory.FARM_SUPPLY, 16.0, 14),
            new CatalogItem("sup_steak",       "minecraft:cooked_beef",           12, StockId.VAG, VendingCategory.FARM_SUPPLY, 14.0, 14),
            new CatalogItem("sup_pork",        "minecraft:cooked_porkchop",       12, StockId.VAG, VendingCategory.FARM_SUPPLY, 14.0, 14),
            new CatalogItem("sup_bonemeal",    "minecraft:bone_meal",             32, StockId.VAG, VendingCategory.FARM_SUPPLY, 12.0, 16),
            new CatalogItem("sup_bamboo",      "minecraft:bamboo_block",          16, StockId.VAG, VendingCategory.FARM_SUPPLY, 12.0, 14),
            new CatalogItem("sup_honey",       "minecraft:honey_bottle",           4, StockId.VAG, VendingCategory.FARM_SUPPLY, 18.0, 10),
            new CatalogItem("sup_leather",     "minecraft:leather",               12, StockId.VAG, VendingCategory.FARM_SUPPLY, 16.0, 12),
            new CatalogItem("sup_bookshelf",   "minecraft:bookshelf",              6, StockId.BKC, VendingCategory.FARM_SUPPLY, 22.0, 10),
            new CatalogItem("sup_tnt",         "minecraft:tnt",                    4, StockId.IGS, VendingCategory.FARM_SUPPLY, 26.0, 10),
            new CatalogItem("sup_phantom",     "minecraft:phantom_membrane",       4, StockId.IGS, VendingCategory.FARM_SUPPLY, 26.0, 10),
            new CatalogItem("sup_crying_obs",  "minecraft:crying_obsidian",        4, StockId.EEX, VendingCategory.FARM_SUPPLY, 32.0, 8),
            new CatalogItem("sup_gapple",      "minecraft:golden_apple",           1, StockId.VAG, VendingCategory.FARM_SUPPLY, 40.0, 8),

            // --- 4. RARE & LUXURY TREASURES (18 high-value CR sinks!) ---
            new CatalogItem("rar_nametag",     "minecraft:name_tag",               1, StockId.EEX, VendingCategory.RARE_LUXURY, 45.0, 4),
            new CatalogItem("rar_saddle",      "minecraft:saddle",                 1, StockId.VAG, VendingCategory.RARE_LUXURY, 55.0, 4),
            new CatalogItem("rar_lead",        "minecraft:lead",                   4, StockId.VAG, VendingCategory.RARE_LUXURY, 26.0, 6),
            new CatalogItem("rar_sponge",      "minecraft:sponge",                 2, StockId.BKC, VendingCategory.RARE_LUXURY, 90.0, 4),
            new CatalogItem("rar_end_rod",     "minecraft:end_rod",                8, StockId.BKC, VendingCategory.RARE_LUXURY, 64.0, 6),
            new CatalogItem("rar_chorus",      "minecraft:chorus_fruit",          16, StockId.EEX, VendingCategory.RARE_LUXURY, 38.0, 6),
            new CatalogItem("rar_nautilus",    "minecraft:nautilus_shell",         2, StockId.BKC, VendingCategory.RARE_LUXURY, 85.0, 4),
            new CatalogItem("rar_endcrystal",  "minecraft:end_crystal",            1, StockId.EEX, VendingCategory.RARE_LUXURY, 120.0, 3),
            new CatalogItem("rar_echo_shard",  "minecraft:echo_shard",             2, StockId.RST, VendingCategory.RARE_LUXURY, 140.0, 3),
            new CatalogItem("rar_trial_key",   "minecraft:ominous_trial_key",      1, StockId.IGS, VendingCategory.RARE_LUXURY, 180.0, 2),
            new CatalogItem("rar_shulker",     "minecraft:shulker_shell",          2, StockId.EEX, VendingCategory.RARE_LUXURY, 260.0, 3),
            new CatalogItem("rar_heart_sea",   "minecraft:heart_of_the_sea",       1, StockId.BKC, VendingCategory.RARE_LUXURY, 320.0, 2),
            new CatalogItem("rar_wither_sk",   "minecraft:wither_skeleton_skull",  1, StockId.IGS, VendingCategory.RARE_LUXURY, 420.0, 2),
            new CatalogItem("rar_totem",       "minecraft:totem_of_undying",       1, StockId.IGS, VendingCategory.RARE_LUXURY, 480.0, 2),
            new CatalogItem("rar_upgrade",     "minecraft:netherite_upgrade_smithing_template", 1, StockId.DSM, VendingCategory.RARE_LUXURY, 580.0, 2),
            new CatalogItem("rar_egapple",     "minecraft:enchanted_golden_apple", 1, StockId.VAG, VendingCategory.RARE_LUXURY, 650.0, 2),
            new CatalogItem("rar_trident",     "minecraft:trident",                1, StockId.IGS, VendingCategory.RARE_LUXURY, 720.0, 1),
            new CatalogItem("rar_nether_star", "minecraft:nether_star",            1, StockId.RST, VendingCategory.RARE_LUXURY, 1200.0, 1)
    );

    // 28 survival outputs bought back daily by the System Market
    private static final List<CatalogItem> BUYBACK_CATALOG = List.of(
            new CatalogItem("buy_iron",         "minecraft:iron_ingot",        8, StockId.DSM, VendingCategory.MINING_TECH, 18.0, 12),
            new CatalogItem("buy_copper",       "minecraft:copper_ingot",     16, StockId.DSM, VendingCategory.MINING_TECH, 14.0, 14),
            new CatalogItem("buy_gold",         "minecraft:gold_ingot",        6, StockId.DSM, VendingCategory.MINING_TECH, 22.0, 10),
            new CatalogItem("buy_coal",         "minecraft:coal",             16, StockId.DSM, VendingCategory.MINING_TECH, 10.0, 16),
            new CatalogItem("buy_lapis",        "minecraft:lapis_lazuli",     16, StockId.DSM, VendingCategory.MINING_TECH, 16.0, 12),
            new CatalogItem("buy_amethyst",     "minecraft:amethyst_shard",   16, StockId.DSM, VendingCategory.MINING_TECH, 18.0, 10),
            new CatalogItem("buy_wheat",        "minecraft:wheat",            24, StockId.VAG, VendingCategory.FARM_SUPPLY, 14.0, 14),
            new CatalogItem("buy_carrot",       "minecraft:carrot",           32, StockId.VAG, VendingCategory.FARM_SUPPLY, 12.0, 14),
            new CatalogItem("buy_potato",       "minecraft:baked_potato",     24, StockId.VAG, VendingCategory.FARM_SUPPLY, 14.0, 12),
            new CatalogItem("buy_beef",         "minecraft:cooked_beef",      12, StockId.VAG, VendingCategory.FARM_SUPPLY, 14.0, 12),
            new CatalogItem("buy_leather",      "minecraft:leather",          12, StockId.VAG, VendingCategory.FARM_SUPPLY, 16.0, 12),
            new CatalogItem("buy_wool",         "minecraft:white_wool",       24, StockId.VAG, VendingCategory.FARM_SUPPLY, 14.0, 12),
            new CatalogItem("buy_sugar_cane",   "minecraft:sugar_cane",       32, StockId.VAG, VendingCategory.FARM_SUPPLY, 12.0, 14),
            new CatalogItem("buy_stone_bricks", "minecraft:stone_bricks",     32, StockId.BKC, VendingCategory.BUILDING,    10.0, 14),
            new CatalogItem("buy_deepslate",    "minecraft:deepslate_bricks", 32, StockId.BKC, VendingCategory.BUILDING,    12.0, 14),
            new CatalogItem("buy_glass",        "minecraft:glass",            32, StockId.BKC, VendingCategory.BUILDING,    14.0, 12),
            new CatalogItem("buy_oak_log",      "minecraft:oak_log",          32, StockId.BKC, VendingCategory.BUILDING,    12.0, 14),
            new CatalogItem("buy_spruce_log",   "minecraft:spruce_log",       32, StockId.BKC, VendingCategory.BUILDING,    12.0, 14),
            new CatalogItem("buy_bricks",       "minecraft:bricks",           24, StockId.BKC, VendingCategory.BUILDING,    16.0, 12),
            new CatalogItem("buy_redstone",     "minecraft:redstone",         24, StockId.RST, VendingCategory.MINING_TECH, 16.0, 12),
            new CatalogItem("buy_quartz",       "minecraft:quartz",           16, StockId.RST, VendingCategory.MINING_TECH, 16.0, 12),
            new CatalogItem("buy_glowstone",    "minecraft:glowstone_dust",   24, StockId.RST, VendingCategory.MINING_TECH, 16.0, 12),
            new CatalogItem("buy_slime",        "minecraft:slime_ball",        6, StockId.RST, VendingCategory.MINING_TECH, 24.0, 10),
            new CatalogItem("buy_pearl",        "minecraft:ender_pearl",       4, StockId.EEX, VendingCategory.MINING_TECH, 24.0, 10),
            new CatalogItem("buy_gunpowder",    "minecraft:gunpowder",        12, StockId.IGS, VendingCategory.FARM_SUPPLY, 20.0, 12),
            new CatalogItem("buy_bone",         "minecraft:bone",             16, StockId.IGS, VendingCategory.FARM_SUPPLY, 14.0, 14),
            new CatalogItem("buy_string",       "minecraft:string",           24, StockId.IGS, VendingCategory.FARM_SUPPLY, 14.0, 12),
            new CatalogItem("buy_blaze_rod",    "minecraft:blaze_rod",         3, StockId.IGS, VendingCategory.MINING_TECH, 28.0, 8)
    );

    private long currentRotationDay = -1L;
    private final List<DailyOffer> dailySellOffers = new ArrayList<>();
    private final List<DailyOffer> dailyBuybackOffers = new ArrayList<>();
    private final List<FreeListing> freeListings = new ArrayList<>();
    private final List<OnlineOrder> pendingOnlineOrders = new ArrayList<>();

    public VendingMarketService() {
        ensureDailyRotation(0L);
    }

    public long getCurrentRotationDay() { return currentRotationDay; }
    public List<DailyOffer> getDailySellOffers() { return dailySellOffers; }
    public List<DailyOffer> getDailyBuybackOffers() { return dailyBuybackOffers; }
    public List<FreeListing> getFreeListings() { return freeListings; }
    public List<OnlineOrder> getPendingOnlineOrders() { return pendingOnlineOrders; }

    public void setCurrentRotationDay(long day) {
        this.currentRotationDay = day;
    }

    public static VendingCategory inferCategory(String offerId, StockId stockId) {
        if (offerId != null) {
            if (offerId.startsWith("bld_")) return VendingCategory.BUILDING;
            if (offerId.startsWith("tec_")) return VendingCategory.MINING_TECH;
            if (offerId.startsWith("sup_")) return VendingCategory.FARM_SUPPLY;
            if (offerId.startsWith("rar_")) return VendingCategory.RARE_LUXURY;
        }
        return switch (stockId) {
            case BKC -> VendingCategory.BUILDING;
            case VAG -> VendingCategory.FARM_SUPPLY;
            default -> VendingCategory.MINING_TECH;
        };
    }

    public static double computeShippingFee(double itemPriceCr) {
        double raw = itemPriceCr * SHIPPING_RATE;
        return round2(Math.max(MIN_SHIPPING_CR, Math.min(MAX_SHIPPING_CR, raw)));
    }

    /**
     * Rotates daily system sell (28 slots: 7 per category!) & buyback (14 slots) offers.
     * Strictly monotonic: never rolls backwards if a manual refresh advanced currentRotationDay!
     */
    public boolean ensureDailyRotation(long currentDay) {
        if (currentDay <= currentRotationDay
                && dailySellOffers.size() >= DAILY_SELL_SLOTS
                && dailyBuybackOffers.size() >= DAILY_BUYBACK_SLOTS) {
            return false;
        }
        return rotateToDay(Math.max(currentDay, currentRotationDay + 1L));
    }

    /**
     * Forces an immediate fresh daily rotation (used by /stock admin vendrefresh).
     */
    public long forceRotate() {
        long nextDay = Math.max(1L, currentRotationDay + 1L);
        rotateToDay(nextDay);
        return nextDay;
    }

    private boolean rotateToDay(long targetDay) {
        this.currentRotationDay = targetDay;
        this.dailySellOffers.clear();
        this.dailyBuybackOffers.clear();

        Random rng = new Random(0x5A17_BEEFL ^ (targetDay * 1_000_003L));

        int perCategory = DAILY_SELL_SLOTS / VendingCategory.values().length;
        for (VendingCategory cat : VendingCategory.values()) {
            List<CatalogItem> bucket = new ArrayList<>();
            for (CatalogItem c : SELL_CATALOG) {
                if (c.category() == cat) bucket.add(c);
            }
            Collections.shuffle(bucket, rng);
            for (int i = 0; i < Math.min(perCategory, bucket.size()); i++) {
                CatalogItem c = bucket.get(i);
                dailySellOffers.add(new DailyOffer(c.id(), c.itemId(), c.bundleQty(), c.linkedStock(),
                        c.category(), c.baseCr(), c.dailyMaxStock(), false, 0));
            }
        }

        List<CatalogItem> buyPool = new ArrayList<>(BUYBACK_CATALOG);
        Collections.shuffle(buyPool, rng);
        for (int i = 0; i < Math.min(DAILY_BUYBACK_SLOTS, buyPool.size()); i++) {
            CatalogItem c = buyPool.get(i);
            dailyBuybackOffers.add(new DailyOffer(c.id(), c.itemId(), c.bundleQty(), c.linkedStock(),
                    c.category(), c.baseCr(), c.dailyMaxStock(), true, 0));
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
        engine.injectSystemSentiment(offer.getLinkedStock(), 1.5, false);
        return FinanceService.ActionResult.ok("msg.mc_stock_market.vending.buy_ok",
                offer.getBundleQty(), String.format("%.2f", price));
    }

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
        engine.injectSystemSentiment(offer.getLinkedStock(), 1.0, false);
        return FinanceService.ActionResult.ok("msg.mc_stock_market.vending.sell_ok",
                offer.getBundleQty(), String.format("%.2f", payout));
    }

    // =========================================================================
    // HANDHELD ONLINE EXPRESS SHOP (Same-Day Parcel Bundling + 50% Extra Shipping Refund!)
    // =========================================================================
    public int countPlayerPendingOrders(UUID buyerId) {
        int c = 0;
        for (OnlineOrder o : pendingOnlineOrders) {
            if (o.getBuyerId().equals(buyerId)) c++;
        }
        return c;
    }

    public List<OnlineOrder> getPlayerPendingOrders(UUID buyerId) {
        List<OnlineOrder> out = new ArrayList<>();
        for (OnlineOrder o : pendingOnlineOrders) {
            if (o.getBuyerId().equals(buyerId)) out.add(o);
        }
        return out;
    }

    public FinanceService.ActionResult placeOnlineOrder(MarketEngine engine, UUID buyerId, String buyerName,
                                                        String offerId, EngineConfig cfg) {
        ensureDailyRotation(engine.getMarketTick() / MarketEngine.TICKS_PER_DAY);
        if (countPlayerPendingOrders(buyerId) >= MAX_PENDING_ORDERS_PER_PLAYER) {
            return FinanceService.ActionResult.fail("msg.mc_stock_market.online.max_orders", MAX_PENDING_ORDERS_PER_PLAYER);
        }
        DailyOffer offer = findSellOffer(offerId);
        if (offer == null) {
            return FinanceService.ActionResult.fail("msg.mc_stock_market.vending.offer_expired");
        }
        if (offer.getRemainingStock() <= 0) {
            return FinanceService.ActionResult.fail("msg.mc_stock_market.vending.sold_out");
        }
        PlayerAccount acc = engine.getOrCreateAccount(buyerId, buyerName, cfg);
        double itemPrice = offer.computeLivePrice(engine);
        double shipFee = computeShippingFee(itemPrice);
        double total = round2(itemPrice + shipFee);
        if (acc.getBalance() + 1e-6 < total) {
            return FinanceService.ActionResult.fail("msg.mc_stock_market.insufficient_balance",
                    String.format("%.2f", total), String.format("%.2f", acc.getBalance()));
        }

        long now = engine.getMarketTick();
        long orderDay = now / DELIVERY_DELAY_TICKS;
        long targetDeliverTick = now + DELIVERY_DELAY_TICKS;
        // Align multiple orders placed on the SAME Minecraft day to arrive together in 1 consolidated parcel!
        for (OnlineOrder existing : pendingOnlineOrders) {
            if (existing.getBuyerId().equals(buyerId)
                    && (existing.getOrderedTick() / DELIVERY_DELAY_TICKS) == orderDay) {
                targetDeliverTick = Math.min(targetDeliverTick, existing.getDeliverAtTick());
            }
        }

        acc.addBalance(-total);
        offer.incrementUsed();
        OnlineOrder order = new OnlineOrder(
                UUID.randomUUID(), buyerId, buyerName, offer.getOfferId(),
                offer.getItemId(), offer.getBundleQty(), itemPrice, shipFee,
                now, targetDeliverTick);
        pendingOnlineOrders.add(order);
        acc.addTradeRecord(new TradeRecord(now, "MAIL-", offer.getLinkedStock().getCode(),
                offer.getBundleQty(), total / offer.getBundleQty(), total, 0.0));
        engine.injectSystemSentiment(offer.getLinkedStock(), 1.2, false);

        // v1.9.0 Online Shopping -> EEX (End Express / 顺丰) live stock impact: may surge OR drop!
        double eexDelta = applyOnlineOrderEexImpact(engine, true);
        if (eexDelta > 0.01) {
            return FinanceService.ActionResult.ok("msg.mc_stock_market.online.order_ok_eex_up",
                    offer.getBundleQty(), String.format("%.2f", itemPrice), String.format("%.2f", shipFee));
        } else if (eexDelta < -0.01) {
            return FinanceService.ActionResult.ok("msg.mc_stock_market.online.order_ok_eex_down",
                    offer.getBundleQty(), String.format("%.2f", itemPrice), String.format("%.2f", shipFee));
        }
        return FinanceService.ActionResult.ok("msg.mc_stock_market.online.order_ok",
                offer.getBundleQty(), String.format("%.2f", itemPrice), String.format("%.2f", shipFee));
    }

    /**
     * Online shopping impacts EEX (End Express / 顺丰) stock probabilistically in EITHER direction:
     * - Order placed (65% trigger): 70% parcel-volume surge (+4.5..+11.0), 30% warehouse congestion drop (-3.5..-8.5)
     * - Order refunded (55% trigger): 75% cancellation drag (-3.0..-7.0), 25% cost-cut rebound (+2.0..+4.5)
     */
    private double applyOnlineOrderEexImpact(MarketEngine engine, boolean isOrderPlaced) {
        Random rng = engine.getRandom();
        if (isOrderPlaced) {
            if (rng.nextDouble() >= 0.65) return 0.0;
            double delta = (rng.nextDouble() < 0.70)
                    ? (4.5 + rng.nextDouble() * 6.5)
                    : -(3.5 + rng.nextDouble() * 5.0);
            engine.injectSystemSentiment(StockId.EEX, delta, true);
            return delta;
        } else {
            if (rng.nextDouble() >= 0.55) return 0.0;
            double delta = (rng.nextDouble() < 0.75)
                    ? -(3.0 + rng.nextDouble() * 4.0)
                    : (2.0 + rng.nextDouble() * 2.5);
            engine.injectSystemSentiment(StockId.EEX, delta, true);
            return delta;
        }
    }

    public FinanceService.ActionResult refundOnlineOrder(MarketEngine engine, UUID buyerId, String buyerName,
                                                         UUID orderId, EngineConfig cfg) {
        Iterator<OnlineOrder> it = pendingOnlineOrders.iterator();
        while (it.hasNext()) {
            OnlineOrder order = it.next();
            if (!order.getOrderId().equals(orderId)) continue;
            if (!order.getBuyerId().equals(buyerId)) {
                return FinanceService.ActionResult.fail("msg.mc_stock_market.online.order_not_found");
            }
            PlayerAccount acc = engine.getOrCreateAccount(buyerId, buyerName, cfg);
            double refund = order.getTotalPaidCr();
            acc.addBalance(refund);
            DailyOffer offer = findSellOffer(order.getOfferId());
            if (offer != null) {
                offer.decrementUsed();
            }
            acc.addTradeRecord(new TradeRecord(engine.getMarketTick(), "RFND+", "MAIL",
                    order.getCount(), refund / order.getCount(), refund, 0.0));
            it.remove();
            applyOnlineOrderEexImpact(engine, false);
            return FinanceService.ActionResult.ok("msg.mc_stock_market.online.refund_ok",
                    String.format("%.2f", refund));
        }
        return FinanceService.ActionResult.fail("msg.mc_stock_market.online.order_not_found");
    }

    public List<OnlineOrder> pollDueOrdersForPlayer(UUID buyerId, long currentTick) {
        List<OnlineOrder> due = new ArrayList<>();
        Iterator<OnlineOrder> it = pendingOnlineOrders.iterator();
        while (it.hasNext()) {
            OnlineOrder o = it.next();
            if (o.getBuyerId().equals(buyerId) && o.getDeliverAtTick() <= currentTick) {
                due.add(o);
                it.remove();
            }
        }
        return due;
    }

    /**
     * Consolidates all due orders arriving together for a player into ONE single 1-slot Express Parcel
     * and refunds 50% of the extra orders' shipping fees back to the player's CR balance!
     */
    public ConsolidatedShipment pollAndConsolidateDueOrders(MarketEngine engine, UUID buyerId, String buyerName,
                                                            long currentTick, EngineConfig cfg) {
        List<OnlineOrder> due = pollDueOrdersForPlayer(buyerId, currentTick);
        if (due.isEmpty()) return null;

        double totalItemCr = 0.0;
        double totalShipCr = 0.0;
        double maxShipCr = 0.0;
        for (OnlineOrder o : due) {
            totalItemCr += o.getItemPriceCr();
            totalShipCr += o.getShippingFeeCr();
            if (o.getShippingFeeCr() > maxShipCr) {
                maxShipCr = o.getShippingFeeCr();
            }
        }

        double shippingRefund = 0.0;
        if (due.size() >= 2) {
            double extraShip = Math.max(0.0, totalShipCr - maxShipCr);
            shippingRefund = round2(extraShip * BUNDLE_SHIPPING_REFUND_RATE);
            if (shippingRefund > 0.01) {
                PlayerAccount acc = engine.getOrCreateAccount(buyerId, buyerName, cfg);
                acc.addBalance(shippingRefund);
                acc.addTradeRecord(new TradeRecord(currentTick, "SHIP+", "RFND",
                        due.size(), shippingRefund, shippingRefund, 0.0));
            }
        }

        // Delivery completion also moves EEX (End Express) probabilistically up or down
        Random rng = engine.getRandom();
        if (rng.nextDouble() < 0.50) {
            double delDelta = (rng.nextDouble() < 0.65)
                    ? (3.5 + rng.nextDouble() * 4.5)
                    : -(3.0 + rng.nextDouble() * 3.5);
            engine.injectSystemSentiment(StockId.EEX, delDelta, true);
        }

        double netPaid = round2(totalItemCr + totalShipCr - shippingRefund);
        return new ConsolidatedShipment(due, netPaid, shippingRefund);
    }

    public int markPlayerOrdersDueNow(UUID buyerId, long currentTick) {
        int count = 0;
        for (OnlineOrder o : pendingOnlineOrders) {
            if (o.getBuyerId().equals(buyerId)) {
                o.setDeliverAtTick(currentTick);
                count++;
            }
        }
        return count;
    }

    // =========================================================================
    // SERVER-WIDE PLAYER FREE MARKET
    // =========================================================================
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
