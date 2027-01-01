package com.leif.mcstockmarket.events;

import com.leif.mcstockmarket.commands.StockCommand;
import com.leif.mcstockmarket.core.EngineConfig;
import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.NewsEventEngine;
import com.leif.mcstockmarket.core.PlayerAccount;
import com.leif.mcstockmarket.core.TradeRecord;
import com.leif.mcstockmarket.data.StockMarketSavedData;
import com.leif.mcstockmarket.item.RelicHelper;
import com.leif.mcstockmarket.network.ModNetwork;
import com.leif.mcstockmarket.registry.ModItems;
import com.leif.mcstockmarket.registry.ModVillagers;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Brand-New Standalone Securities Broker Counter Handler (v1.7.0):
 * - Plain Right-Click on a Securities Broker villager opens BrokerScreen directly,
 *   completely replacing the vanilla villager trading UI!
 * - One-click Insider Tip purchase (30 CR or 3 Emeralds from inventory) with 70% base / 85% Pocket Watch accuracy
 *   and live chalkboard display + exact landing ETA countdown!
 * - CR Financial Supply Shop for purchasing Mod devices without vanilla emerald exploits.
 */
public class BrokerVillagerHandler {
    public static final int TIP_EMERALD_COST = 3;
    public static final double TIP_CR_COST = 30.0;
    public static final int TIP_COOLDOWN_CYCLES = 6; // 6 candles (~90s)

    public record ActivePlayerTip(
            String stockCode,
            boolean bullish,
            boolean aboutRumor,
            boolean confirm,
            int targetCycle,
            int accuracyPct
    ) {}

    private static final Map<UUID, ActivePlayerTip> ACTIVE_TIPS = new ConcurrentHashMap<>();

    public static void resetSessionState() {
        ACTIVE_TIPS.clear();
    }

    public static ActivePlayerTip getActiveTip(UUID playerId, int currentCycle) {
        ActivePlayerTip tip = ACTIVE_TIPS.get(playerId);
        if (tip == null) return null;
        if (currentCycle >= tip.targetCycle()) {
            ACTIVE_TIPS.remove(playerId);
            return null;
        }
        return tip;
    }

    /**
     * Intercepts ANY right-click on a Securities Broker villager and opens the custom BrokerScreen directly.
     */
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getTarget() instanceof Villager villager)) return;
        if (villager.getVillagerData().getProfession() != ModVillagers.SECURITIES_BROKER.get()) return;

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide()));
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ServerPlayer player)) return;

        player.level().playSound(null, villager.blockPosition(),
                SoundEvents.VILLAGER_TRADE, SoundSource.NEUTRAL, 0.75f, 1.05f);
        ModNetwork.syncToPlayer(player, true, ModNetwork.SCREEN_BROKER);
    }

    /**
     * Handles one-click Insider Tip purchase from BrokerScreen (payWithCr = true -> 30 CR, false -> 3 Emeralds).
     */
    public static void handleBuyInsiderTip(MinecraftServer server, ServerPlayer player, boolean payWithCr) {
        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketEngine engine = data.getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        PlayerAccount acc = engine.getOrCreateAccount(player.getUUID(), player.getName().getString(), cfg);

        if (acc.getLastBrokerTipCycle() >= 0
                && (engine.getCycleCount() - acc.getLastBrokerTipCycle()) < TIP_COOLDOWN_CYCLES) {
            ModNetwork.sendFeedback(player, Component.translatable("msg.mc_stock_market.broker.cooldown"), false);
            return;
        }

        if (payWithCr) {
            if (acc.getBalance() + 1e-6 < TIP_CR_COST) {
                ModNetwork.sendFeedback(player, Component.translatable("msg.mc_stock_market.insufficient_balance",
                        String.format("%.2f", TIP_CR_COST), String.format("%.2f", acc.getBalance())), false);
                return;
            }
            acc.addBalance(-TIP_CR_COST);
            acc.addTradeRecord(new TradeRecord(engine.getMarketTick(), "TIP", "INTEL", 1, TIP_CR_COST, TIP_CR_COST, 0.0));
        } else {
            int have = StockCommand.countItem(player.getInventory(), Items.EMERALD);
            if (have < TIP_EMERALD_COST) {
                ModNetwork.sendFeedback(player, Component.translatable("msg.mc_stock_market.broker.need_emeralds", TIP_EMERALD_COST), false);
                return;
            }
            StockCommand.removeItems(player.getInventory(), Items.EMERALD, TIP_EMERALD_COST);
            player.inventoryMenu.broadcastChanges();
        }

        boolean watchBoosted = RelicHelper.consumeInsiderPocketWatch(player);
        double accuracy = watchBoosted ? NewsEventEngine.WATCH_TIP_ACCURACY : NewsEventEngine.BASE_TIP_ACCURACY;
        int accPct = (int) Math.round(accuracy * 100.0);

        acc.setLastBrokerTipCycle(engine.getCycleCount());
        data.setDirty();

        NewsEventEngine.InsiderTip tip = data.getNewsEngine().generateBrokerTip(accuracy, engine.getCycleCount());
        int targetCycle = engine.getCycleCount() + Math.max(1, tip.etaCycles());
        ACTIVE_TIPS.put(player.getUUID(), new ActivePlayerTip(
                tip.stockId().getCode(), tip.predictedBullish(), tip.aboutActiveRumor(),
                tip.predictedConfirm(), targetCycle, accPct));

        Component dir = Component.translatable(tip.predictedBullish()
                ? "msg.mc_stock_market.broker.dir_up" : "msg.mc_stock_market.broker.dir_down");
        int etaSec = Math.max(1, (tip.etaCycles() * cfg.candlePeriodTicks) / 20);

        Component msg;
        if (tip.aboutActiveRumor()) {
            Component verdict = Component.translatable(tip.predictedConfirm()
                    ? "msg.mc_stock_market.broker.rumor_true" : "msg.mc_stock_market.broker.rumor_false");
            msg = Component.translatable("msg.mc_stock_market.broker.tip_rumor_v2",
                    tip.stockId().getCode(), verdict, dir, etaSec, accPct);
        } else {
            msg = Component.translatable("msg.mc_stock_market.broker.tip_next_v2",
                    tip.stockId().getCode(), dir, etaSec, accPct);
        }
        ModNetwork.sendFeedback(player, msg, true);
        player.level().playSound(null, player.blockPosition(),
                SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.85f, watchBoosted ? 1.2f : 1.0f);
    }

    /**
     * Handles CR supply shop purchases inside BrokerScreen.
     */
    public static void handleBrokerBuyItem(MinecraftServer server, ServerPlayer player, String itemKey) {
        ItemStack reward;
        double price;
        switch (itemKey) {
            case "STOCK_PHONE" -> { reward = new ItemStack(ModItems.STOCK_PHONE.get(), 1); price = 180.0; }
            case "LED_BOARD" -> { reward = new ItemStack(ModItems.STOCK_LED_BOARD.get(), 1); price = 120.0; }
            case "TERMINAL" -> { reward = new ItemStack(ModItems.STOCK_TERMINAL.get(), 1); price = 220.0; }
            case "VENDING" -> { reward = new ItemStack(ModItems.CR_VENDING_MACHINE.get(), 1); price = 260.0; }
            case "ONLINE_SHOP" -> { reward = new ItemStack(ModItems.ONLINE_SHOP_TERMINAL.get(), 1); price = 240.0; }
            case "GUIDE_BOOK" -> { reward = new ItemStack(ModItems.STOCK_GUIDE_BOOK.get(), 1); price = 15.0; }
            case "IGS_CONTRACT" -> { reward = new ItemStack(ModItems.IGS_SECURITY_CONTRACT.get(), 1); price = 250.0; }
            case "XP_BUNDLE" -> { reward = new ItemStack(Items.EXPERIENCE_BOTTLE, 4); price = 45.0; }
            default -> { return; }
        }

        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketEngine engine = data.getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        PlayerAccount acc = engine.getOrCreateAccount(player.getUUID(), player.getName().getString(), cfg);

        if (acc.getBalance() + 1e-6 < price) {
            ModNetwork.sendFeedback(player, Component.translatable("msg.mc_stock_market.insufficient_balance",
                    String.format("%.2f", price), String.format("%.2f", acc.getBalance())), false);
            return;
        }

        acc.addBalance(-price);
        acc.addTradeRecord(new TradeRecord(engine.getMarketTick(), "BRK-", itemKey, reward.getCount(),
                price / reward.getCount(), price, 0.0));
        if (!player.getInventory().add(reward.copy())) {
            player.drop(reward.copy(), false);
        }
        player.inventoryMenu.broadcastChanges();
        data.setDirty();

        player.level().playSound(null, player.blockPosition(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7f, 1.2f);
        ModNetwork.sendFeedback(player, Component.translatable("msg.mc_stock_market.broker.buy_item_ok",
                reward.getHoverName(), reward.getCount(), String.format("%.1f", price)), true);
    }
}
