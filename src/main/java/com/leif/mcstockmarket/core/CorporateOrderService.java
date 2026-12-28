package com.leif.mcstockmarket.core;

import java.util.UUID;

/**
 * Pure-Java Corporate Physical Supply Order service (Pillar 3 of v1.4.0 Strong Gameplay Binding).
 * Allows players to deliver real Minecraft survival goods (iron, stone bricks, wheat, redstone blocks,
 * ender pearls, arrows) to listed companies to earn CR AND boost company stock prices + earnings fundamentals!
 * Enforces a balanced daily cap of 2 deliveries per stock per player per MC day.
 */
public final class CorporateOrderService {
    public static final int MAX_DAILY_DELIVERIES_PER_STOCK = 2;

    public record SupplySpec(
            StockId stockId,
            String itemId,
            int requiredQty,
            double rewardCr,
            double sentimentBoost
    ) {}

    private CorporateOrderService() {}

    public static SupplySpec getOrderSpec(StockId stockId) {
        return switch (stockId) {
            case DSM -> new SupplySpec(StockId.DSM, "minecraft:iron_ingot", 32, 95.0, 45.0);
            case IGS -> new SupplySpec(StockId.IGS, "minecraft:arrow", 32, 100.0, 45.0);
            case BKC -> new SupplySpec(StockId.BKC, "minecraft:stone_bricks", 64, 80.0, 45.0);
            case EEX -> new SupplySpec(StockId.EEX, "minecraft:ender_pearl", 8, 120.0, 45.0);
            case VAG -> new SupplySpec(StockId.VAG, "minecraft:wheat", 32, 85.0, 45.0);
            case RST -> new SupplySpec(StockId.RST, "minecraft:redstone_block", 16, 110.0, 45.0);
            case ETF -> new SupplySpec(StockId.ETF, "minecraft:emerald", 8, 90.0, 0.0);
        };
    }

    /**
     * Settles a verified physical supply delivery (caller verifies and removes items from player inventory first).
     */
    public static FinanceService.ActionResult executeDelivery(MarketEngine engine, UUID playerId, String playerName,
                                                              StockId stockId, EngineConfig cfg) {
        if (stockId == null || stockId.isIndexFund()) {
            return FinanceService.ActionResult.fail("msg.mc_stock_market.unknown_stock");
        }
        long currentDay = engine.getMarketTick() / MarketEngine.TICKS_PER_DAY;
        PlayerAccount acc = engine.getOrCreateAccount(playerId, playerName, cfg);
        acc.checkDailyReset(currentDay);

        int used = acc.getDailySupplyDeliveries(stockId);
        if (used >= MAX_DAILY_DELIVERIES_PER_STOCK) {
            return FinanceService.ActionResult.fail("msg.mc_stock_market.supply_daily_limit",
                    stockId.getCode(), MAX_DAILY_DELIVERIES_PER_STOCK);
        }

        SupplySpec spec = getOrderSpec(stockId);
        acc.addDailySupplyDelivery(stockId, 1);
        acc.addBalance(spec.rewardCr());
        acc.addTradeRecord(new TradeRecord(engine.getMarketTick(), "SUPPLY", stockId.getCode(),
                spec.requiredQty(), spec.rewardCr() / spec.requiredQty(), spec.rewardCr(), 0.0));

        // Directly pump real company fundamentals & weekly earnings score!
        engine.injectSystemSentiment(stockId, spec.sentimentBoost(), true);
        return FinanceService.ActionResult.ok("msg.mc_stock_market.supply_delivered",
                stockId.getCode(), String.format("%.0f", spec.rewardCr()),
                used + 1, MAX_DAILY_DELIVERIES_PER_STOCK);
    }
}
