package com.leif.mcstockmarket.core;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Pure-Java Short-Term Binary Option Engine (v2.0.0):
 * - Capped max loss (premium only): NEVER margin-liquidates, NEVER adds debt, NEVER triggers debt collectors.
 * - Aligned to real Minecraft trading days:
 *   * INTRADAY: settles at today's 19:00 market close (must be opened with >1000 ticks before close)
 *   * THREE_DAY: settles at 19:00 close 3 trading days later
 * - 3 tiers (+-3%, +-6%, +-10%) with calibrated payout multipliers; Golden Abacus discounts opening fee by 30%.
 */
public final class OptionService {
    private OptionService() {}

    public record OptionSettlementEvent(
            UUID playerId,
            String playerName,
            StockId stockId,
            OptionContract.Direction direction,
            boolean won,
            double strikePrice,
            double closePrice,
            double premiumCr,
            double payoutCr
    ) {}

    public static FinanceService.ActionResult buyOption(MarketEngine engine, UUID playerId, String playerName,
                                                        StockId stockId, OptionContract.Direction direction,
                                                        OptionContract.Tier tier, OptionContract.Tenor tenor,
                                                        double premiumCr, EngineConfig cfg) {
        if (stockId == null || direction == null || tier == null || tenor == null) {
            return FinanceService.ActionResult.fail("msg.mc_stock_market.invalid_quantity");
        }
        if (engine.isTradingHaltedForNight(cfg)) {
            return FinanceService.ActionResult.fail("msg.mc_stock_market.market_closed_night");
        }
        if (engine.isCircuitBreakerActive()) {
            int remSec = engine.getCircuitBreakerRemainingTicks() > 0
                    ? Math.max(1, engine.getCircuitBreakerRemainingTicks() / 20)
                    : engine.getCircuitBreakerRemainingCycles();
            return FinanceService.ActionResult.fail("msg.mc_stock_market.circuit_breaker_halted", remSec);
        }
        if (!Double.isFinite(premiumCr) || premiumCr < OptionContract.MIN_PREMIUM || premiumCr > OptionContract.MAX_PREMIUM) {
            return FinanceService.ActionResult.fail("msg.mc_stock_market.option.invalid_premium",
                    String.format("%.0f", OptionContract.MIN_PREMIUM), String.format("%.0f", OptionContract.MAX_PREMIUM));
        }
        // Anti-snipe guard: Intraday options cannot be opened in the final 50 seconds (1000 ticks) before market close
        if (tenor == OptionContract.Tenor.INTRADAY && cfg.enableNightMarketClose
                && engine.getCurrentWorldDayTime() > (MarketEngine.MARKET_CLOSE_TIME - 1000L)) {
            return FinanceService.ActionResult.fail("msg.mc_stock_market.option.too_close_to_close");
        }

        PlayerAccount acc = engine.getOrCreateAccount(playerId, playerName, cfg);
        if (acc.getOptionContracts().size() >= OptionContract.MAX_ACTIVE_PER_PLAYER) {
            return FinanceService.ActionResult.fail("msg.mc_stock_market.option.max_active",
                    OptionContract.MAX_ACTIVE_PER_PLAYER);
        }

        double fee = round2(premiumCr * OptionContract.OPTION_FEE_RATE * Math.max(0.1, cfg.relicFeeMultiplier));
        double totalCost = round2(premiumCr + fee);
        if (acc.getBalance() + 1e-6 < totalCost) {
            return FinanceService.ActionResult.fail("msg.mc_stock_market.insufficient_balance",
                    String.format("%.2f", totalCost), String.format("%.2f", acc.getBalance()));
        }

        double entryPrice = engine.getStock(stockId).getPrice();
        double strike = direction == OptionContract.Direction.CALL
                ? round2(entryPrice * (1.0 + tier.getTargetPct()))
                : Math.max(StockState.MIN_PRICE, round2(entryPrice * (1.0 - tier.getTargetPct())));
        double mult = tier.multiplierFor(tenor);
        long openDay = engine.getTradingDayCount();
        long expiryDay = openDay + tenor.getAddDays();

        acc.addBalance(-totalCost);
        OptionContract contract = new OptionContract(
                UUID.randomUUID(), stockId, direction, tier, tenor,
                entryPrice, strike, round2(premiumCr), mult, openDay, expiryDay);
        acc.getOptionContracts().add(contract);
        engine.getStock(stockId).addVolume(Math.max(1.0, premiumCr / Math.max(1.0, entryPrice)));
        acc.addTradeRecord(new TradeRecord(engine.getMarketTick(),
                direction == OptionContract.Direction.CALL ? "OPT_CALL" : "OPT_PUT",
                stockId.getCode(), 1, strike, totalCost, 0.0));

        return FinanceService.ActionResult.ok("msg.mc_stock_market.option.buy_ok",
                direction.name(), stockId.getCode(), String.format("%.2f", strike),
                String.format("%.2f", totalCost), String.format("%.1f", mult));
    }

    /**
     * Settles all options whose expiryTradingDay <= closingTradingDay (online AND offline players!).
     * Never creates negative balance or forced debt.
     */
    public static List<OptionSettlementEvent> settleExpiringOptions(MarketEngine engine, long closingTradingDay) {
        List<OptionSettlementEvent> events = new ArrayList<>();
        long now = engine.getMarketTick();

        for (PlayerAccount acc : engine.getAccounts().values()) {
            if (acc.getOptionContracts().isEmpty()) continue;
            Iterator<OptionContract> it = acc.getOptionContracts().iterator();
            while (it.hasNext()) {
                OptionContract opt = it.next();
                if (!opt.isExpiredAtClose(closingTradingDay)) continue;
                it.remove();

                double closePrice = engine.getStock(opt.getStockId()).getPrice();
                boolean won = opt.isInTheMoney(closePrice);
                double payout = won ? opt.getPotentialPayoutCr() : 0.0;
                double netPnl = won ? round2(payout - opt.getPremiumCr()) : -opt.getPremiumCr();

                if (won) {
                    acc.addBalance(payout);
                }
                acc.addRealizedPnl(netPnl);
                acc.addTradeRecord(new TradeRecord(now, won ? "OPT_WIN" : "OPT_EXP",
                        opt.getStockId().getCode(), 1, closePrice, payout, netPnl));
                acc.addOfflineSummary(won
                        ? String.format("[OPTION WIN] %s %s @ %.2f -> +%.2f CR",
                                opt.getStockId().getCode(), opt.getDirection().name(), closePrice, payout)
                        : String.format("[OPTION EXP] %s %s @ %.2f (strike %.2f) -> 0 CR",
                                opt.getStockId().getCode(), opt.getDirection().name(), closePrice, opt.getStrikePrice()));

                events.add(new OptionSettlementEvent(
                        acc.getPlayerId(), acc.getLastKnownName(), opt.getStockId(),
                        opt.getDirection(), won, opt.getStrikePrice(), closePrice,
                        opt.getPremiumCr(), payout));
            }
        }
        return events;
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
