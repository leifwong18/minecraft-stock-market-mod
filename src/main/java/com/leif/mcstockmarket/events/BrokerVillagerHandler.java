package com.leif.mcstockmarket.events;

import com.leif.mcstockmarket.core.EngineConfig;
import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.NewsEventEngine;
import com.leif.mcstockmarket.core.PlayerAccount;
import com.leif.mcstockmarket.data.StockMarketSavedData;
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
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;

import java.util.Optional;

/**
 * Balanced 5-tier Securities Broker villager trades (zero FX arbitrage exploits),
 * direct Central Bank & Loan desk access (Shift + right-click),
 * and 75%-accurate paid insider tips (Shift + right-click while holding 3 Emeralds).
 */
public class BrokerVillagerHandler {
    public static final int TIP_EMERALD_COST = 3;
    public static final int TIP_COOLDOWN_CYCLES = 6; // ~18 seconds in 3s real-time mode

    public static void onVillagerTrades(VillagerTradesEvent event) {
        if (event.getType() != ModVillagers.SECURITIES_BROKER.get()) {
            return;
        }
        // Level 1 (Novice): Research paper, ledger ink, and replacement Play Guide Book
        event.getTrades().get(1).add((trader, rand) -> new MerchantOffer(
                new ItemCost(Items.PAPER, 20),
                new ItemStack(Items.EMERALD, 1),
                16, 2, 0.05f));
        event.getTrades().get(1).add((trader, rand) -> new MerchantOffer(
                new ItemCost(Items.EMERALD, 2),
                new ItemStack(ModItems.STOCK_GUIDE_BOOK.get(), 1),
                8, 2, 0.05f));
        event.getTrades().get(1).add((trader, rand) -> new MerchantOffer(
                new ItemCost(Items.INK_SAC, 10),
                new ItemStack(Items.EMERALD, 1),
                12, 3, 0.05f));

        // Level 2 (Apprentice): Portable Stock Terminal & Wall LED Market Board (fair recipe-aligned cost)
        event.getTrades().get(2).add((trader, rand) -> new MerchantOffer(
                new ItemCost(Items.EMERALD, 16),
                Optional.of(new ItemCost(Items.IRON_INGOT, 4)),
                new ItemStack(ModItems.STOCK_PHONE.get(), 1),
                4, 10, 0.05f));
        event.getTrades().get(2).add((trader, rand) -> new MerchantOffer(
                new ItemCost(Items.EMERALD, 10),
                new ItemStack(ModItems.STOCK_LED_BOARD.get(), 1),
                8, 8, 0.05f));

        // Level 3 (Journeyman): Bullion swap (fair vanilla-aligned) & Market Watcher gear
        event.getTrades().get(3).add((trader, rand) -> new MerchantOffer(
                new ItemCost(Items.GOLD_INGOT, 8),
                new ItemStack(Items.EMERALD, 2),
                12, 10, 0.05f));
        event.getTrades().get(3).add((trader, rand) -> new MerchantOffer(
                new ItemCost(Items.EMERALD, 14),
                new ItemStack(Items.SPYGLASS, 1),
                4, 12, 0.05f));
        event.getTrades().get(3).add((trader, rand) -> new MerchantOffer(
                new ItemCost(Items.EMERALD, 8),
                new ItemStack(Items.CLOCK, 1),
                6, 10, 0.05f));

        // Level 4 (Expert): Exchange Workstation & Trading Wisdom Bottles
        event.getTrades().get(4).add((trader, rand) -> new MerchantOffer(
                new ItemCost(Items.EMERALD, 22),
                Optional.of(new ItemCost(Items.IRON_BLOCK, 2)),
                new ItemStack(ModItems.STOCK_TERMINAL.get(), 1),
                3, 18, 0.05f));
        event.getTrades().get(4).add((trader, rand) -> new MerchantOffer(
                new ItemCost(Items.EMERALD, 6),
                new ItemStack(Items.EXPERIENCE_BOTTLE, 2),
                12, 12, 0.05f));

        // Level 5 (Master): Non-arbitrageable Wall Street VIP survival luxuries
        event.getTrades().get(5).add((trader, rand) -> new MerchantOffer(
                new ItemCost(Items.EMERALD, 18),
                new ItemStack(Items.GOLDEN_APPLE, 1),
                6, 25, 0.05f));
        event.getTrades().get(5).add((trader, rand) -> new MerchantOffer(
                new ItemCost(Items.EMERALD, 14),
                new ItemStack(Items.NAME_TAG, 1),
                6, 20, 0.05f));
        event.getTrades().get(5).add((trader, rand) -> new MerchantOffer(
                new ItemCost(Items.EMERALD, 10),
                new ItemStack(Items.FIREWORK_ROCKET, 8),
                8, 20, 0.05f));
    }

    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getTarget() instanceof Villager villager)) return;
        if (villager.getVillagerData().getProfession() != ModVillagers.SECURITIES_BROKER.get()) return;
        if (!event.getEntity().isShiftKeyDown()) return; // Normal right-click opens vanilla villager trade menu

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide()));
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ServerPlayer player)) return;

        MinecraftServer server = player.getServer();
        if (server == null) return;

        ItemStack held = player.getMainHandItem();
        if (held.is(Items.EMERALD)) {
            handleBuyInsiderTip(server, player, held);
        } else {
            // Open dedicated Central Bank FX Screen directly! (screenMode = 10 -> FxScreen)
            ModNetwork.syncToPlayer(player, true, ModNetwork.SCREEN_FX);
        }
    }

    private static void handleBuyInsiderTip(MinecraftServer server, ServerPlayer player, ItemStack heldEmeralds) {
        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketEngine engine = data.getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        PlayerAccount acc = engine.getOrCreateAccount(player.getUUID(), player.getName().getString(), cfg);

        if (acc.getLastBrokerTipCycle() >= 0
                && (engine.getCycleCount() - acc.getLastBrokerTipCycle()) < TIP_COOLDOWN_CYCLES) {
            player.sendSystemMessage(Component.translatable("msg.mc_stock_market.broker.cooldown"));
            return;
        }
        if (heldEmeralds.getCount() < TIP_EMERALD_COST) {
            player.sendSystemMessage(Component.translatable("msg.mc_stock_market.broker.need_emeralds", TIP_EMERALD_COST));
            return;
        }

        heldEmeralds.shrink(TIP_EMERALD_COST);
        acc.setLastBrokerTipCycle(engine.getCycleCount());
        data.setDirty();

        NewsEventEngine.InsiderTip tip = data.getNewsEngine().generateBrokerTip();
        Component dir = Component.translatable(tip.predictedBullish()
                ? "msg.mc_stock_market.broker.dir_up" : "msg.mc_stock_market.broker.dir_down");

        if (tip.aboutActiveRumor()) {
            Component verdict = Component.translatable(tip.predictedConfirm()
                    ? "msg.mc_stock_market.broker.rumor_true" : "msg.mc_stock_market.broker.rumor_false");
            player.sendSystemMessage(Component.translatable("msg.mc_stock_market.broker.tip_rumor",
                    tip.stockId().getCode(), verdict, dir));
        } else {
            player.sendSystemMessage(Component.translatable("msg.mc_stock_market.broker.tip_next",
                    tip.stockId().getCode(), dir));
        }

        player.level().playSound(null, player.blockPosition(),
                SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.8f, 1.0f);
    }
}
