package com.leif.mcstockmarket.core;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Pure-Java Weekly Earnings Season engine (Section 8.7) and Physical Stock Certificate withdraw/deposit logic.
 */
public final class EarningsService {
    private EarningsService() {}

    public record EarningsReport(StockId stockId, double actualScore, double expectedScore,
                                 double gapPct, double oldPrice, double newPrice) {
        public boolean isBeat() { return gapPct >= 0.015; }
        public boolean isMiss() { return gapPct <= -0.015; }
    }

    /**
     * Executes weekly earnings settlement across all 6 individual stocks and updates ETF.
     * Formula: deltaR = clamp(0.08 * (E_actual - E_expected) / max(50, |E_expected| + 50), -0.12, +0.12)
     */
    public static List<EarningsReport> settleEarningsSeason(MarketEngine engine) {
        List<EarningsReport> reports = new ArrayList<>();
        long tick = engine.getMarketTick();

        for (StockId id : StockId.individualStocks()) {
            StockState state = engine.getStock(id);
            double actual = state.getWeeklyEventScore();
            double expected = state.getExpectedWeeklyScore();
            double denom = Math.max(50.0, Math.abs(expected) + 50.0);
            double gap = clamp(0.08 * (actual - expected) / denom, -0.12, 0.12);

            double oldPrice = state.getPrice();
            double newPrice = Math.max(StockState.MIN_PRICE, oldPrice * (1.0 + gap));
            if (Math.abs(newPrice - oldPrice) > 1e-4) {
                state.setPrevPrice(oldPrice);
                state.setPrice(newPrice);
                state.appendCandle(new Candle(oldPrice, Math.max(oldPrice, newPrice),
                        Math.min(oldPrice, newPrice), newPrice, 0.0, tick));
            }

            state.pushWeeklyScoreHistory(actual);
            state.setWeeklyEventScore(0.0);
            reports.add(new EarningsReport(id, actual, expected, gap, oldPrice, newPrice));
        }

        // Recalculate ETF after earnings gap
        StockState etf = engine.getStock(StockId.ETF);
        double etfOld = etf.getPrice();
        double sum = 0.0;
        for (StockId id : StockId.individualStocks()) {
            sum += engine.getStock(id).getPrice();
        }
        double etfNew = sum / 6.0;
        if (Math.abs(etfNew - etfOld) > 1e-4) {
            etf.setPrevPrice(etfOld);
            etf.setPrice(etfNew);
            etf.appendCandle(new Candle(etfOld, Math.max(etfOld, etfNew), Math.min(etfOld, etfNew), etfNew, 0.0, tick));
        }

        return reports;
    }

    /**
     * Deducts unlocked shares from a player's account to mint a physical Stock Certificate.
     */
    public static FinanceService.ActionResult withdrawSharesForCertificate(MarketEngine engine, UUID playerId,
                                                                           String playerName, StockId stockId,
                                                                           int shares, EngineConfig cfg) {
        if (shares <= 0) {
            return FinanceService.ActionResult.fail("msg.mc_stock_market.invalid_quantity");
        }
        PlayerAccount acc = engine.getOrCreateAccount(playerId, playerName, cfg);
        int unlocked = acc.getUnlockedShares(stockId, engine.getMarketTick());
        if (unlocked < shares) {
            int total = acc.getTotalShares(stockId);
            if (total >= shares) {
                long remSec = Math.max(1L, acc.getRemainingLockTicks(stockId, engine.getMarketTick()) / 20L);
                return FinanceService.ActionResult.fail("msg.mc_stock_market.shares_locked", remSec);
            }
            return FinanceService.ActionResult.fail("msg.mc_stock_market.insufficient_shares", stockId.getCode(), unlocked);
        }

        int remaining = shares;
        Iterator<HoldingLot> it = acc.getLots(stockId).iterator();
        while (it.hasNext() && remaining > 0) {
            HoldingLot lot = it.next();
            if (!lot.isUnlocked(engine.getMarketTick())) continue;
            int take = Math.min(remaining, lot.getShares());
            lot.setShares(lot.getShares() - take);
            remaining -= take;
            if (lot.getShares() <= 0) it.remove();
        }

        acc.addTradeRecord(new TradeRecord(engine.getMarketTick(), "CERT-", stockId.getCode(),
                shares, engine.getStock(stockId).getPrice(), 0.0, 0.0));
        return FinanceService.ActionResult.ok("msg.mc_stock_market.cert_withdraw_ok", stockId.getCode(), shares);
    }

    /**
     * Redeems a physical Stock Certificate directly into the redeeming player's account (immediately unlocked).
     */
    public static FinanceService.ActionResult redeemCertificate(MarketEngine engine, UUID playerId,
                                                                String playerName, StockId stockId,
                                                                int shares, EngineConfig cfg) {
        if (shares <= 0) {
            return FinanceService.ActionResult.fail("msg.mc_stock_market.cert_blank");
        }
        PlayerAccount acc = engine.getOrCreateAccount(playerId, playerName, cfg);
        double curPrice = engine.getStock(stockId).getPrice();
        acc.getLots(stockId).add(new HoldingLot(shares, curPrice, engine.getMarketTick(), engine.getMarketTick()));
        acc.addTradeRecord(new TradeRecord(engine.getMarketTick(), "CERT+", stockId.getCode(),
                shares, curPrice, curPrice * shares, 0.0));
        return FinanceService.ActionResult.ok("msg.mc_stock_market.cert_deposit_ok", stockId.getCode(), shares);
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }
}
