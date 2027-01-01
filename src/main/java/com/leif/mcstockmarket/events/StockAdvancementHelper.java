package com.leif.mcstockmarket.events;

import com.leif.mcstockmarket.MCStockMarket;
import com.leif.mcstockmarket.core.EngineConfig;
import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.PlayerAccount;
import com.leif.mcstockmarket.data.StockMarketSavedData;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * Reliable server-side advancement granter for the 22 v1.9.0 Financial Tycoon Advancements
 * on the vanilla 'L'-key Advancements screen (with small fair CR milestone bonuses).
 */
public final class StockAdvancementHelper {
    private StockAdvancementHelper() {}

    public static void grant(ServerPlayer player, String advancementId) {
        grant(player, advancementId, 0.0);
    }

    public static void grant(ServerPlayer player, String advancementId, double bonusCr) {
        if (player == null || player.getServer() == null || advancementId == null || advancementId.isBlank()) {
            return;
        }
        ResourceLocation rl = ResourceLocation.fromNamespaceAndPath(MCStockMarket.MOD_ID, advancementId);
        AdvancementHolder holder = player.getServer().getAdvancements().get(rl);
        if (holder == null) return;

        AdvancementProgress prog = player.getAdvancements().getOrStartProgress(holder);
        if (prog.isDone()) return;

        for (String criterion : prog.getRemainingCriteria()) {
            player.getAdvancements().award(holder, criterion);
        }

        if (bonusCr > 0.01) {
            StockMarketSavedData data = StockMarketSavedData.get(player.getServer());
            EngineConfig cfg = EngineConfig.fromModConfig();
            PlayerAccount acc = data.getEngine().getOrCreateAccount(player.getUUID(), player.getName().getString(), cfg);
            acc.addBalance(bonusCr);
            data.setDirty();
        }
    }

    /**
     * Checks wealth & rank milestones opportunistically whenever an account syncs or completes a trade.
     */
    public static void checkWealthAndRankMilestones(ServerPlayer player, MarketEngine engine, PlayerAccount acc) {
        if (player == null || engine == null || acc == null) return;
        if (acc.getRank().getLevel() >= 4) {
            grant(player, "rank_whale", 500.0);
        }
        double netWorth = acc.getTotalNetWorth(engine.getStocks());
        if (netWorth >= 100_000.0) {
            grant(player, "net_worth_100k", 1000.0);
        }
        if (com.leif.mcstockmarket.item.RelicHelper.hasAllThreeRelics(player)) {
            grant(player, "relic_collector", 300.0);
        }
    }
}
