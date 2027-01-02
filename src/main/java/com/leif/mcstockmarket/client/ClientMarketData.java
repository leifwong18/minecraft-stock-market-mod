package com.leif.mcstockmarket.client;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;

/**
 * Client-side read-only snapshot parsed from server MarketSyncPayload.
 */
public final class ClientMarketData {
    private static CompoundTag latestSnapshot = new CompoundTag();
    private static CompoundTag latestBlackMarket = new CompoundTag();
    private static CompoundTag latestSensor = new CompoundTag();

    public record OptionEntry(String id, String stockCode, String direction, String tier, String tenor,
                              double strike, double premium, double multiplier, long expiryDay, double currentPrice) {
        public boolean inTheMoney() {
            return "CALL".equals(direction) ? (currentPrice + 1e-6 >= strike) : (currentPrice - 1e-6 <= strike);
        }
    }

    public record BoardProposalEntry(String proposalId, String stockCode, String kind,
                                     long expiresDay, int aWeight, int bWeight,
                                     boolean eligible, boolean playerVoted) {}

    public record CandlePoint(double open, double high, double low, double close) {}

    public record StockEntry(
            String code,
            double price,
            double prevPrice,
            boolean st,
            int shares,
            int unlocked,
            double avgCost,
            long lockSec,
            boolean major,
            int supplyUsed,
            int supplyMax,
            int supplyReq,
            double supplyReward,
            int supplyHave,
            List<CandlePoint> candles
    ) {
        public double changePct() {
            return prevPrice > 0.0 ? (price - prevPrice) / prevPrice : 0.0;
        }
    }

    public record FxEntry(
            String pairName,
            String code,
            String alias,
            boolean enabled,
            double spot,
            double bid,
            double ask,
            double spread,
            double change24h,
            String levelKey,
            int dailyUsed,
            int dailyCap,
            List<CandlePoint> candles
    ) {}

    public record OrderEntry(String id, String code, String type, double target, int shares) {}

    public record LeveragedEntry(String id, String code, boolean isShort, int shares, int leverage,
                                 double entry, double margin, double pnl) {}

    public record FxPositionEntry(String id, String pairCode, String pairAlias, boolean isShort, int units,
                                  int leverage, double entryRate, double currentRate, double margin, double pnl) {}

    public record TradeEntry(String action, String symbol, int qty, double price, double total, double pnl) {}

    public record GuiFeedback(net.minecraft.network.chat.Component message, boolean success, long timestampMs) {}

    private static volatile GuiFeedback latestFeedback = null;

    private ClientMarketData() {}

    public static void setFeedback(net.minecraft.network.chat.Component message, boolean success) {
        latestFeedback = new GuiFeedback(message, success, System.currentTimeMillis());
    }

    public static GuiFeedback activeFeedback() {
        GuiFeedback fb = latestFeedback;
        if (fb == null) return null;
        if (System.currentTimeMillis() - fb.timestampMs() > 5500L) {
            return null;
        }
        return fb;
    }

    public static void update(CompoundTag snapshot) {
        latestSnapshot = snapshot != null ? snapshot.copy() : new CompoundTag();
        if (snapshot != null && snapshot.contains("black_market", Tag.TAG_COMPOUND)) {
            latestBlackMarket = snapshot.getCompound("black_market").copy();
        }
        if (snapshot != null && snapshot.contains("redstone_sensor", Tag.TAG_COMPOUND)) {
            latestSensor = snapshot.getCompound("redstone_sensor").copy();
        }
    }

    public static CompoundTag raw() {
        return latestSnapshot;
    }

    public static boolean hasData() {
        return latestSnapshot.contains("stocks", Tag.TAG_LIST);
    }

    public static long marketTick() { return latestSnapshot.getLong("market_tick"); }
    public static int cycleCount() { return latestSnapshot.getInt("cycle_count"); }
    public static int settlementTicks() { return Math.max(20, latestSnapshot.getInt("settlement_ticks")); }
    public static int realtimeTicks() { return Math.max(10, latestSnapshot.contains("realtime_ticks") ? latestSnapshot.getInt("realtime_ticks") : 40); }
    public static int candleTicks() { return Math.max(20, latestSnapshot.contains("candle_ticks") ? latestSnapshot.getInt("candle_ticks") : 300); }
    public static String hotStock() { return latestSnapshot.getString("hot_stock"); }
    public static String coldStock() { return latestSnapshot.getString("cold_stock"); }
    public static int earningsPeriodDays() { return Math.max(1, latestSnapshot.getInt("earnings_period_days")); }
    public static long lastEarningsDay() { return latestSnapshot.getLong("last_earnings_day"); }
    public static int breakerRemaining() { return latestSnapshot.getInt("breaker_remaining"); }
    public static String adaptiveMode() { return latestSnapshot.getString("adaptive_mode"); }
    public static String headline() { return latestSnapshot.getString("headline"); }
    public static List<String> headlines() {
        List<String> out = new ArrayList<>();
        if (latestSnapshot.contains("recent_headlines", Tag.TAG_LIST)) {
            ListTag list = latestSnapshot.getList("recent_headlines", Tag.TAG_STRING);
            for (int i = 0; i < list.size(); i++) {
                String s = list.getString(i);
                if (!s.isBlank()) out.add(s);
            }
        }
        if (out.isEmpty()) {
            String single = headline();
            if (single != null && !single.isBlank()) out.add(single);
        }
        return out;
    }
    public static boolean cnColors() { return !latestSnapshot.contains("cn_colors") || latestSnapshot.getBoolean("cn_colors"); }

    public static double balance() { return latestSnapshot.getDouble("balance"); }
    public static double realizedPnl() { return latestSnapshot.getDouble("realized_pnl"); }
    public static double portfolioValue() { return latestSnapshot.getDouble("portfolio_value"); }
    public static double unrealizedPnl() { return latestSnapshot.getDouble("unrealized_pnl"); }
    public static int rankOrdinal() { return latestSnapshot.getInt("rank_ordinal"); }
    public static long penaltyRemTicks() { return latestSnapshot.getLong("penalty_rem_ticks"); }

    public static double loanPrincipal() { return latestSnapshot.getDouble("loan_principal"); }
    public static double loanInterest() { return latestSnapshot.getDouble("loan_interest"); }
    public static double loanTotalDebt() { return loanPrincipal() + loanInterest(); }
    public static long loanDueTick() { return latestSnapshot.getLong("loan_due_tick"); }
    public static boolean loanOverdue() { return latestSnapshot.getBoolean("loan_overdue"); }
    public static double loanLimit() { return latestSnapshot.getDouble("loan_limit"); }

    public static int invEmerald() { return latestSnapshot.getInt("inv_emerald"); }
    public static int invDiamond() { return latestSnapshot.getInt("inv_diamond"); }
    public static int invNetherite() { return latestSnapshot.getInt("inv_netherite"); }

    public static List<StockEntry> stocks() {
        List<StockEntry> result = new ArrayList<>();
        ListTag list = latestSnapshot.getList("stocks", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            result.add(new StockEntry(
                    t.getString("code"),
                    t.getDouble("price"),
                    t.getDouble("prev_price"),
                    t.getBoolean("st"),
                    t.getInt("shares"),
                    t.getInt("unlocked"),
                    t.getDouble("avg_cost"),
                    t.getLong("lock_sec"),
                    t.getBoolean("major"),
                    t.getInt("supply_used"),
                    t.contains("supply_max") ? t.getInt("supply_max") : 2,
                    t.getInt("supply_req"),
                    t.getDouble("supply_reward"),
                    t.getInt("supply_have"),
                    parseCandles(t.getList("candles", Tag.TAG_COMPOUND))
            ));
        }
        return result;
    }

    public static List<FxEntry> fxPools() {
        List<FxEntry> result = new ArrayList<>();
        ListTag list = latestSnapshot.getList("fx_pools", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            if (!t.getBoolean("enabled")) continue;
            result.add(new FxEntry(
                    t.getString("pair"),
                    t.getString("code"),
                    t.getString("alias"),
                    true,
                    t.getDouble("spot"),
                    t.getDouble("bid"),
                    t.getDouble("ask"),
                    t.getDouble("spread"),
                    t.getDouble("change24h"),
                    t.getString("level_key"),
                    t.getInt("daily_used"),
                    t.getInt("daily_cap"),
                    parseCandles(t.getList("candles", Tag.TAG_COMPOUND))
            ));
        }
        return result;
    }

    public static List<OrderEntry> orders() {
        List<OrderEntry> res = new ArrayList<>();
        ListTag list = latestSnapshot.getList("orders", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            res.add(new OrderEntry(t.getString("id"), t.getString("code"), t.getString("type"),
                    t.getDouble("target"), t.getInt("shares")));
        }
        return res;
    }

    public static List<LeveragedEntry> leveragedPositions() {
        List<LeveragedEntry> res = new ArrayList<>();
        ListTag list = latestSnapshot.getList("leveraged", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            res.add(new LeveragedEntry(t.getString("id"), t.getString("code"), t.getBoolean("short"),
                    t.getInt("shares"), t.getInt("leverage"), t.getDouble("entry"),
                    t.getDouble("margin"), t.getDouble("pnl")));
        }
        return res;
    }

    public static List<FxPositionEntry> fxPositions() {
        List<FxPositionEntry> res = new ArrayList<>();
        ListTag list = latestSnapshot.getList("fx_positions", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            res.add(new FxPositionEntry(t.getString("id"), t.getString("pair_code"), t.getString("pair_alias"),
                    t.getBoolean("short"), t.getInt("units"), t.getInt("leverage"),
                    t.getDouble("entry"), t.getDouble("current"), t.getDouble("margin"), t.getDouble("pnl")));
        }
        return res;
    }

    public static List<TradeEntry> trades() {
        List<TradeEntry> res = new ArrayList<>();
        ListTag list = latestSnapshot.getList("trades", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            res.add(new TradeEntry(t.getString("action"), t.getString("symbol"), t.getInt("qty"),
                    t.getDouble("price"), t.getDouble("total"), t.getDouble("pnl")));
        }
        return res;
    }

    // ==================== v1.7.0 Broker, Relics, IGS Security & Vending Market ====================

    public static boolean hasGoldenAbacus() { return latestSnapshot.getBoolean("has_abacus"); }
    public static boolean hasPocketWatch() { return latestSnapshot.getBoolean("has_watch"); }
    public static int activeIgsGuards() { return latestSnapshot.getInt("active_igs_guards"); }
    public static boolean isIgsMajor() { return latestSnapshot.getBoolean("igs_major"); }

    public static int brokerTipCooldownCycles() { return latestSnapshot.getInt("broker_tip_cd"); }
    public static String brokerTipStock() { return latestSnapshot.getString("broker_tip_stock"); }
    public static boolean brokerTipBullish() { return latestSnapshot.getBoolean("broker_tip_bull"); }
    public static boolean brokerTipIsRumor() { return latestSnapshot.getBoolean("broker_tip_rumor"); }
    public static boolean brokerTipConfirm() { return latestSnapshot.getBoolean("broker_tip_confirm"); }
    public static int brokerTipEtaSec() { return latestSnapshot.getInt("broker_tip_eta_sec"); }
    public static int brokerTipAccuracyPct() {
        return latestSnapshot.contains("broker_tip_acc") ? latestSnapshot.getInt("broker_tip_acc") : 70;
    }

    public record VendingOfferEntry(
            String offerId,
            String itemId,
            int bundleQty,
            String linkedStock,
            String category,
            double basePrice,
            double livePrice,
            int remaining,
            int maxStock,
            int playerHave,
            net.minecraft.world.item.ItemStack displayStack
    ) {}

    public record OnlineOrderEntry(
            String orderId,
            String itemId,
            int count,
            double itemPriceCr,
            double shippingFeeCr,
            long remainingTicks,
            net.minecraft.world.item.ItemStack displayStack
    ) {
        public double totalPaidCr() {
            return Math.round((itemPriceCr + shippingFeeCr) * 100.0) / 100.0;
        }
    }

    public record FreeListingEntry(
            String listingId,
            String sellerUuid,
            String sellerName,
            String itemId,
            String displayName,
            int count,
            double priceCr,
            net.minecraft.world.item.ItemStack displayStack
    ) {}

    public static List<VendingOfferEntry> vendingSellOffers() {
        return parseVendingOffers(latestSnapshot.getList("vending_sells", Tag.TAG_COMPOUND));
    }

    public static List<VendingOfferEntry> vendingBuybackOffers() {
        return parseVendingOffers(latestSnapshot.getList("vending_buys", Tag.TAG_COMPOUND));
    }

    public static List<OnlineOrderEntry> onlineOrders() {
        List<OnlineOrderEntry> res = new ArrayList<>();
        ListTag list = latestSnapshot.getList("online_orders", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            String itemId = t.getString("item");
            int cnt = Math.max(1, t.getInt("count"));
            res.add(new OnlineOrderEntry(
                    t.getString("id"),
                    itemId,
                    cnt,
                    t.getDouble("price"),
                    t.getDouble("ship"),
                    Math.max(0L, t.getLong("rem_ticks")),
                    resolveSimpleStack(itemId, cnt)
            ));
        }
        return res;
    }

    private static List<VendingOfferEntry> parseVendingOffers(ListTag list) {
        List<VendingOfferEntry> res = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            String itemId = t.getString("item");
            int qty = Math.max(1, t.getInt("qty"));
            net.minecraft.world.item.ItemStack stack = resolveSimpleStack(itemId, qty);
            res.add(new VendingOfferEntry(
                    t.getString("id"),
                    itemId,
                    qty,
                    t.getString("stock"),
                    t.contains("cat") ? t.getString("cat") : "mining_tech",
                    t.getDouble("base"),
                    t.getDouble("live"),
                    t.getInt("rem"),
                    t.getInt("max"),
                    t.getInt("have"),
                    stack
            ));
        }
        return res;
    }

    public static List<FreeListingEntry> vendingFreeListings() {
        List<FreeListingEntry> res = new ArrayList<>();
        ListTag list = latestSnapshot.getList("vending_free", Tag.TAG_COMPOUND);
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        net.minecraft.core.HolderLookup.Provider registries = mc.level != null ? mc.level.registryAccess() : null;
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            String itemId = t.getString("item");
            int count = Math.max(1, t.getInt("count"));
            String snbt = t.getString("nbt");
            net.minecraft.world.item.ItemStack stack = net.minecraft.world.item.ItemStack.EMPTY;
            if (registries != null && snbt != null && !snbt.isBlank()) {
                try {
                    CompoundTag parsed = net.minecraft.nbt.TagParser.parseTag(snbt);
                    stack = net.minecraft.world.item.ItemStack.parseOptional(registries, parsed);
                } catch (Exception ignored) {}
            }
            if (stack.isEmpty()) {
                stack = resolveSimpleStack(itemId, count);
            }
            res.add(new FreeListingEntry(
                    t.getString("id"),
                    t.getString("seller_id"),
                    t.getString("seller_name"),
                    itemId,
                    t.getString("display"),
                    count,
                    t.getDouble("price"),
                    stack
            ));
        }
        return res;
    }

    private static net.minecraft.world.item.ItemStack resolveSimpleStack(String itemId, int count) {
        net.minecraft.resources.ResourceLocation rl = net.minecraft.resources.ResourceLocation.tryParse(itemId);
        if (rl != null) {
            net.minecraft.world.item.Item item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(rl);
            if (item != net.minecraft.world.item.Items.AIR) {
                return new net.minecraft.world.item.ItemStack(item, Math.max(1, Math.min(64, count)));
            }
        }
        return new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.PAPER, 1);
    }

    public record BmOfferEntry(int slot, String itemId, String nameKey, String descKey,
                               double price, int maxStock, int soldCount, boolean highTier) {
        public int remaining() { return Math.max(0, maxStock - soldCount); }
    }

    public static String macroSeasonId() {
        String id = latestSnapshot.getString("macro_season");
        return (id == null || id.isBlank()) ? "recovery" : id;
    }

    public static int macroDaysLeft() {
        return Math.max(1, latestSnapshot.contains("macro_days_left") ? latestSnapshot.getInt("macro_days_left") : 3);
    }

    public static int newspaperEdition() {
        return Math.max(1, latestSnapshot.contains("newspaper_edition") ? latestSnapshot.getInt("newspaper_edition") : 1);
    }

    public static String newspaperSpotSell1() { return latestSnapshot.getString("np_spot1"); }
    public static String newspaperSpotSell2() { return latestSnapshot.getString("np_spot2"); }
    public static String newspaperSpotBuyback() { return latestSnapshot.getString("np_buyback"); }
    public static String newspaperRichLeader() { return latestSnapshot.getString("np_leader"); }
    public static String yesterdayTopGainCode() { return latestSnapshot.contains("np_y_gain_code") ? latestSnapshot.getString("np_y_gain_code") : "DSM"; }
    public static double yesterdayTopGainPrice() { return latestSnapshot.contains("np_y_gain_price") ? latestSnapshot.getDouble("np_y_gain_price") : 100.0; }
    public static double yesterdayTopGainPct() { return latestSnapshot.getDouble("np_y_gain_pct"); }
    public static String yesterdayTopLossCode() { return latestSnapshot.contains("np_y_loss_code") ? latestSnapshot.getString("np_y_loss_code") : "IGS"; }
    public static double yesterdayTopLossPrice() { return latestSnapshot.contains("np_y_loss_price") ? latestSnapshot.getDouble("np_y_loss_price") : 100.0; }
    public static double yesterdayTopLossPct() { return latestSnapshot.getDouble("np_y_loss_pct"); }
    public static boolean shortSniperActive() { return latestSnapshot.getBoolean("short_sniper"); }

    public static boolean relicSlotEquipped(int slot) {
        return latestSnapshot.getBoolean("relic_eq_" + slot);
    }

    public static boolean relicSlotInInventory(int slot) {
        return latestSnapshot.getBoolean("relic_inv_" + slot);
    }

    public static int relicSlotDurability(int slot) {
        return latestSnapshot.getInt("relic_dur_" + slot);
    }

    public static int relicSlotMaxDurability(int slot) {
        return latestSnapshot.getInt("relic_max_" + slot);
    }

    public static int bmEntityId() {
        if (!latestBlackMarket.contains("entity_id")) return -1;
        return latestBlackMarket.getInt("entity_id");
    }

    public static List<BmOfferEntry> bmOffers() {
        List<BmOfferEntry> res = new ArrayList<>();
        if (!latestBlackMarket.contains("offers", Tag.TAG_LIST)) return res;
        ListTag list = latestBlackMarket.getList("offers", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            res.add(new BmOfferEntry(
                    t.getInt("slot"), t.getString("item_id"), t.getString("name_key"), t.getString("desc_key"),
                    t.getDouble("price"), t.getInt("max"), t.getInt("sold"), t.getBoolean("high_tier")));
        }
        return res;
    }

    public static boolean marketOpen() {
        return !latestSnapshot.contains("market_open") || latestSnapshot.getBoolean("market_open");
    }

    public static int tradingDayCount() {
        return Math.max(1, latestSnapshot.contains("trading_day") ? latestSnapshot.getInt("trading_day") : 1);
    }

    public static long ticksToTransition() {
        return Math.max(0L, latestSnapshot.getLong("ticks_to_transition"));
    }

    public static List<OptionEntry> options() {
        List<OptionEntry> res = new ArrayList<>();
        if (!latestSnapshot.contains("options", Tag.TAG_LIST)) return res;
        ListTag list = latestSnapshot.getList("options", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            res.add(new OptionEntry(
                    t.getString("id"), t.getString("stock"), t.getString("dir"),
                    t.getString("tier"), t.getString("tenor"),
                    t.getDouble("strike"), t.getDouble("prem"), t.getDouble("mult"),
                    t.getLong("exp_day"), t.getDouble("cur_price")));
        }
        return res;
    }

    public static List<BoardProposalEntry> boardProposals() {
        List<BoardProposalEntry> res = new ArrayList<>();
        if (!latestSnapshot.contains("board_proposals", Tag.TAG_LIST)) return res;
        ListTag list = latestSnapshot.getList("board_proposals", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            res.add(new BoardProposalEntry(
                    t.getString("id"), t.getString("stock"), t.getString("kind"),
                    t.getLong("exp_day"), t.getInt("a_w"), t.getInt("b_w"),
                    t.getBoolean("eligible"), t.getBoolean("voted")));
        }
        return res;
    }

    public static long sensorPackedPos() { return latestSensor.getLong("pos"); }
    public static String sensorStockCode() { return latestSensor.contains("stock") ? latestSensor.getString("stock") : "DSM"; }
    public static String sensorMode() { return latestSensor.contains("mode") ? latestSensor.getString("mode") : "ABOVE"; }
    public static double sensorThreshold() { return latestSensor.contains("threshold") ? latestSensor.getDouble("threshold") : 120.0; }
    public static int sensorPower() { return latestSensor.getInt("power"); }

    private static List<CandlePoint> parseCandles(ListTag list) {
        List<CandlePoint> pts = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag c = list.getCompound(i);
            pts.add(new CandlePoint(c.getDouble("o"), c.getDouble("h"), c.getDouble("l"), c.getDouble("c")));
        }
        return pts;
    }
}
