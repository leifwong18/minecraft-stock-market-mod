package com.leif.mcstockmarket.events;

import com.leif.mcstockmarket.core.EngineConfig;
import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.PlayerAccount;
import com.leif.mcstockmarket.core.StockId;
import com.leif.mcstockmarket.core.TradeRecord;
import com.leif.mcstockmarket.data.StockMarketSavedData;
import com.leif.mcstockmarket.item.AncientStockCertificateItem;
import com.leif.mcstockmarket.network.ModNetwork;
import com.leif.mcstockmarket.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * v1.9.0 Black Market Wandering Trader System:
 * - 40% of naturally spawned Wandering Traders transform into a "Black Market Broker" (dark purple name + portal particles)
 * - Right-clicking opens the dedicated BlackMarketScreen paying directly in CR (replacing vanilla Wandering Trader GUI)
 * - Sells 4 limited-stock Black Market consumables + occasional Tier-1 Ancient Certificate / Financial Relic!
 */
public final class BlackMarketHandler {
    public static final String TAG_BM_CHECKED = "mc_stock_market_bm_checked";
    public static final String TAG_BM_TRADER = "mc_stock_market_black_market";
    public static final String TAG_BM_SEED = "mc_stock_market_bm_seed";
    public static final String TAG_BM_BOUGHT_PREFIX = "mc_stock_market_bm_sold_";

    public record BlackMarketOffer(int slotIndex, String itemId, String nameKey, String descKey,
                                   double priceCr, int maxStock, int soldCount, boolean highTierAncient) {
        public int remaining() { return Math.max(0, maxStock - soldCount); }
    }

    private BlackMarketHandler() {}

    public static boolean isBlackMarketTrader(Entity entity) {
        return entity instanceof WanderingTrader && entity.getPersistentData().getBoolean(TAG_BM_TRADER);
    }

    public static void markAsBlackMarket(WanderingTrader trader, long seed) {
        CompoundTag pd = trader.getPersistentData();
        pd.putBoolean(TAG_BM_CHECKED, true);
        pd.putBoolean(TAG_BM_TRADER, true);
        pd.putLong(TAG_BM_SEED, seed);
        trader.setCustomName(Component.translatable("entity.mc_stock_market.black_market_broker")
                .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
        trader.setCustomNameVisible(true);
    }

    public static WanderingTrader spawnBlackMarketTrader(ServerLevel level, Vec3 pos) {
        WanderingTrader trader = EntityType.WANDERING_TRADER.create(level);
        if (trader == null) return null;
        trader.moveTo(pos.x, pos.y, pos.z, level.random.nextFloat() * 360.0f, 0.0f);
        trader.setDespawnDelay(48000);
        markAsBlackMarket(trader, level.random.nextLong());
        level.addFreshEntity(trader);
        level.playSound(null, trader.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 0.8f, 0.75f);
        return trader;
    }

    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        if (!(event.getEntity() instanceof WanderingTrader trader)) return;
        CompoundTag pd = trader.getPersistentData();
        if (pd.getBoolean(TAG_BM_CHECKED)) return;
        pd.putBoolean(TAG_BM_CHECKED, true);
        if (event.getLevel().random.nextDouble() < 0.40) {
            markAsBlackMarket(trader, event.getLevel().random.nextLong());
        }
    }

    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof WanderingTrader trader)) return;
        if (!isBlackMarketTrader(trader)) return;

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide()));

        if (!event.getLevel().isClientSide() && event.getEntity() instanceof ServerPlayer sp) {
            sp.level().playSound(null, sp.blockPosition(), SoundEvents.VILLAGER_AMBIENT, SoundSource.NEUTRAL, 0.7f, 0.75f);
            ModNetwork.syncToPlayerWithBlackMarket(sp, trader);
        }
    }

    public static List<BlackMarketOffer> buildOffersForTrader(WanderingTrader trader) {
        CompoundTag pd = trader.getPersistentData();
        long seed = pd.contains(TAG_BM_SEED) ? pd.getLong(TAG_BM_SEED) : trader.getUUID().getLeastSignificantBits();
        Random rng = new Random(seed ^ 0x5B1AC4L);
        List<BlackMarketOffer> offers = new ArrayList<>();

        double p0 = Math.round((350.0 + rng.nextDouble() * 200.0) * 10.0) / 10.0;
        double p1 = Math.round((280.0 + rng.nextDouble() * 140.0) * 10.0) / 10.0;
        double p2 = Math.round((120.0 + rng.nextDouble() * 60.0) * 10.0) / 10.0;
        double p3 = Math.round((300.0 + rng.nextDouble() * 150.0) * 10.0) / 10.0;

        offers.add(new BlackMarketOffer(0, "mc_stock_market:leaked_earnings_draft",
                "item.mc_stock_market.leaked_earnings_draft",
                "tooltip.mc_stock_market.bm.leaked_earnings.effect",
                p0, 1, pd.getInt(TAG_BM_BOUGHT_PREFIX + 0), false));
        offers.add(new BlackMarketOffer(1, "mc_stock_market:pr_amnesty_letter",
                "item.mc_stock_market.pr_amnesty_letter",
                "tooltip.mc_stock_market.bm.pr_amnesty.effect",
                p1, 1, pd.getInt(TAG_BM_BOUGHT_PREFIX + 1), false));
        offers.add(new BlackMarketOffer(2, "mc_stock_market:express_airdrop_pass",
                "item.mc_stock_market.express_airdrop_pass",
                "tooltip.mc_stock_market.bm.express_airdrop.effect",
                p2, 2, pd.getInt(TAG_BM_BOUGHT_PREFIX + 2), false));
        offers.add(new BlackMarketOffer(3, "mc_stock_market:short_sniper_order",
                "item.mc_stock_market.short_sniper_order",
                "tooltip.mc_stock_market.bm.short_sniper.effect",
                p3, 1, pd.getInt(TAG_BM_BOUGHT_PREFIX + 3), false));

        // 25% bonus slot: Tier 1 Ancient Certificate or Financial Relic
        if (rng.nextDouble() < 0.25) {
            int pick = rng.nextInt(4);
            if (pick == 0) {
                offers.add(new BlackMarketOffer(4, "mc_stock_market:ancient_stock_certificate",
                        "item.mc_stock_market.ancient_stock_certificate",
                        "tooltip.mc_stock_market.ancient_cert.high_tier",
                        980.0, 1, pd.getInt(TAG_BM_BOUGHT_PREFIX + 4), true));
            } else if (pick == 1) {
                offers.add(new BlackMarketOffer(4, "mc_stock_market:golden_abacus",
                        "item.mc_stock_market.golden_abacus",
                        "tooltip.mc_stock_market.golden_abacus.effect",
                        760.0, 1, pd.getInt(TAG_BM_BOUGHT_PREFIX + 4), false));
            } else if (pick == 2) {
                offers.add(new BlackMarketOffer(4, "mc_stock_market:insider_pocket_watch",
                        "item.mc_stock_market.insider_pocket_watch",
                        "tooltip.mc_stock_market.insider_watch.effect",
                        820.0, 1, pd.getInt(TAG_BM_BOUGHT_PREFIX + 4), false));
            } else {
                offers.add(new BlackMarketOffer(4, "mc_stock_market:hedging_talisman",
                        "item.mc_stock_market.hedging_talisman",
                        "tooltip.mc_stock_market.hedging_talisman.effect",
                        790.0, 1, pd.getInt(TAG_BM_BOUGHT_PREFIX + 4), false));
            }
        }
        return offers;
    }

    public static CompoundTag serializeOffersForSync(WanderingTrader trader) {
        CompoundTag bm = new CompoundTag();
        bm.putInt("entity_id", trader.getId());
        ListTag list = new ListTag();
        for (BlackMarketOffer o : buildOffersForTrader(trader)) {
            CompoundTag t = new CompoundTag();
            t.putInt("slot", o.slotIndex());
            t.putString("item_id", o.itemId());
            t.putString("name_key", o.nameKey());
            t.putString("desc_key", o.descKey());
            t.putDouble("price", o.priceCr());
            t.putInt("max", o.maxStock());
            t.putInt("sold", o.soldCount());
            t.putBoolean("high_tier", o.highTierAncient());
            list.add(t);
        }
        bm.put("offers", list);
        return bm;
    }

    public static void handlePurchase(ServerPlayer player, int entityId, int slotIdx) {
        if (player.getServer() == null) return;
        Entity ent = player.level().getEntity(entityId);
        if (!(ent instanceof WanderingTrader trader) || !isBlackMarketTrader(trader)) {
            ModNetwork.sendFeedback(player, Component.translatable("msg.mc_stock_market.bm.trader_gone"), false);
            return;
        }
        if (trader.distanceToSqr(player) > 100.0) {
            ModNetwork.sendFeedback(player, Component.translatable("msg.mc_stock_market.bm.too_far"), false);
            return;
        }
        List<BlackMarketOffer> offers = buildOffersForTrader(trader);
        BlackMarketOffer chosen = null;
        for (BlackMarketOffer o : offers) {
            if (o.slotIndex() == slotIdx) { chosen = o; break; }
        }
        if (chosen == null || chosen.remaining() <= 0) {
            ModNetwork.sendFeedback(player, Component.translatable("msg.mc_stock_market.vending.sold_out"), false);
            return;
        }

        StockMarketSavedData data = StockMarketSavedData.get(player.getServer());
        MarketEngine engine = data.getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        PlayerAccount acc = engine.getOrCreateAccount(player.getUUID(), player.getName().getString(), cfg);
        if (acc.getBalance() + 1e-6 < chosen.priceCr()) {
            ModNetwork.sendFeedback(player, Component.translatable("msg.mc_stock_market.insufficient_balance",
                    String.format("%.2f", chosen.priceCr()), String.format("%.2f", acc.getBalance())), false);
            return;
        }

        ItemStack stack = switch (chosen.itemId()) {
            case "mc_stock_market:leaked_earnings_draft" -> new ItemStack(ModItems.LEAKED_EARNINGS_DRAFT.get());
            case "mc_stock_market:pr_amnesty_letter" -> new ItemStack(ModItems.PR_AMNESTY_LETTER.get());
            case "mc_stock_market:express_airdrop_pass" -> new ItemStack(ModItems.EXPRESS_AIRDROP_PASS.get());
            case "mc_stock_market:short_sniper_order" -> new ItemStack(ModItems.SHORT_SNIPER_ORDER.get());
            case "mc_stock_market:ancient_stock_certificate" -> AncientStockCertificateItem.create(1);
            case "mc_stock_market:golden_abacus" -> new ItemStack(ModItems.GOLDEN_ABACUS.get());
            case "mc_stock_market:insider_pocket_watch" -> new ItemStack(ModItems.INSIDER_POCKET_WATCH.get());
            case "mc_stock_market:hedging_talisman" -> new ItemStack(ModItems.HEDGING_TALISMAN.get());
            default -> ItemStack.EMPTY;
        };
        if (stack.isEmpty()) return;

        Component itemName = stack.getHoverName().copy();
        acc.addBalance(-chosen.priceCr());
        acc.addTradeRecord(new TradeRecord(engine.getMarketTick(), "BLK-", "MKT", 1, chosen.priceCr(), chosen.priceCr(), 0.0));
        trader.getPersistentData().putInt(TAG_BM_BOUGHT_PREFIX + slotIdx, chosen.soldCount() + 1);
        data.setDirty();

        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        player.inventoryMenu.broadcastChanges();
        player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 1.25f);
        StockAdvancementHelper.grant(player, "black_market_regular");
        applyBlackMarketPurchaseImpact(player, engine, chosen.itemId(), cfg);
        data.setDirty();
        ModNetwork.sendFeedback(player, Component.translatable("msg.mc_stock_market.bm.buy_ok",
                itemName, String.format("%.2f", chosen.priceCr())), true);
        ModNetwork.syncToPlayerWithBlackMarket(player, trader, false);
    }

    /**
     * v2.0.0 Black Market Shopping -> Stock Market Coupling:
     * Probabilistic, bidirectional, and bounded by player AdaptiveMode caps (routes to overnight gap if bought at night!).
     */
    public static double applyBlackMarketPurchaseImpact(ServerPlayer player, MarketEngine engine,
                                                        String itemId, EngineConfig cfg) {
        if (player == null || player.getServer() == null || engine == null || itemId == null) return 0.0;
        var rng = engine.getRandom();
        int online = Math.max(1, player.getServer().getPlayerCount());
        StockId target;
        double chance;
        double upProb;
        double minMag;
        double maxMag;
        boolean etfWide = false;

        switch (itemId) {
            case "mc_stock_market:leaked_earnings_draft" -> {
                var inds = StockId.individualStocks();
                target = inds.get(rng.nextInt(inds.size()));
                chance = 0.65; upProb = 0.50; minMag = 16.0; maxMag = 28.0;
            }
            case "mc_stock_market:pr_amnesty_letter" -> {
                target = StockId.ETF;
                etfWide = true;
                chance = 0.60; upProb = 0.35; minMag = 12.0; maxMag = 22.0;
            }
            case "mc_stock_market:express_airdrop_pass" -> {
                target = StockId.EEX;
                chance = 0.70; upProb = 0.60; minMag = 14.0; maxMag = 26.0;
            }
            case "mc_stock_market:short_sniper_order" -> {
                target = engine.getHotStock();
                chance = 0.75; upProb = 0.25; minMag = 18.0; maxMag = 30.0;
            }
            default -> {
                var inds = StockId.individualStocks();
                target = inds.get(rng.nextInt(inds.size()));
                chance = 0.55; upProb = 0.70; minMag = 10.0; maxMag = 20.0;
            }
        }

        if (rng.nextDouble() >= chance) return 0.0;
        double mag = minMag + rng.nextDouble() * (maxMag - minMag);
        double signed = rng.nextDouble() < upProb ? mag : -mag;

        double totalApplied = 0.0;
        if (etfWide) {
            for (StockId id : StockId.individualStocks()) {
                totalApplied += engine.injectPlayerSentiment(player.getUUID(), player.getName().getString(),
                        id, signed * 0.45, online, cfg);
            }
            WorldEventListener.checkSystemFlash(player.getServer(), engine, StockId.DSM, "news.mc_stock_market.event.black_market_ripple");
        } else {
            totalApplied = engine.injectPlayerSentiment(player.getUUID(), player.getName().getString(),
                    target, signed, online, cfg);
            WorldEventListener.showActionBarLink(player, engine, target, totalApplied);
            WorldEventListener.checkSystemFlash(player.getServer(), engine, target, "news.mc_stock_market.event.black_market_ripple");
        }
        return totalApplied;
    }
}
