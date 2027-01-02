package com.leif.mcstockmarket.core;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Pure-Java advanced financial engine covering:
 * - Active credit loans, daily simple/compound interest, overdue tracking, and cash+stock debt liquidation
 * - Take-Profit / Stop-Loss limit orders (active even while offline)
 * - 2x/3x/5x Leveraged Long & Short positions with 85% margin-call liquidation (paused while offline)
 * - Weekly cash & physical major-shareholder dividend calculation
 */
public final class FinanceService {
    private FinanceService() {}

    public record ActionResult(boolean success, String key, Object... args) {
        public static ActionResult ok(String key, Object... args) { return new ActionResult(true, key, args); }
        public static ActionResult fail(String key, Object... args) { return new ActionResult(false, key, args); }
    }

    public record AccountLiquidationReport(double cashSeized, double stockProceeds, int sharesSold, double remainingDebt) {}

    public record OrderTriggerEvent(UUID playerId, String playerName, StockId stockId, LimitOrder.OrderType type,
                                    int sharesSold, double price, double proceeds, double pnl) {}

    public record MarginLiquidationEvent(UUID playerId, String playerName, StockId stockId, boolean isShort,
                                         int leverage, double lostMargin, double shortfallAddedToDebt) {}

    public record DividendPayout(UUID playerId, String playerName, double cashDividend, List<StockId> majorStocks) {}

    // ===================== LOANS =====================

    public static double getCreditLimit(PlayerAccount acc, EngineConfig cfg) {
        return Math.max(cfg.baseLoanLimit, acc.getRank().getLoanLimit());
    }

    public static ActionResult borrowLoan(MarketEngine engine, UUID playerId, String playerName,
                                          double amount, EngineConfig cfg) {
        if (!Double.isFinite(amount) || amount < 1.0) {
            return ActionResult.fail("msg.mc_stock_market.invalid_quantity");
        }
        PlayerAccount acc = engine.getOrCreateAccount(playerId, playerName, cfg);
        LoanState loan = acc.getLoan();
        if (loan.isOverdue(engine.getMarketTick())) {
            return ActionResult.fail("msg.mc_stock_market.loan_overdue_blocked");
        }
        double limit = getCreditLimit(acc, cfg);
        double available = Math.max(0.0, limit - loan.getPrincipal());
        if (amount > available + 1e-6) {
            return ActionResult.fail("msg.mc_stock_market.loan_limit_exceeded",
                    String.format("%.2f", available), String.format("%.2f", limit));
        }

        long now = engine.getMarketTick();
        if (!loan.hasDebt()) {
            loan.setBorrowedTick(now);
            loan.setDueTick(now + (long) cfg.loanTermDays * MarketEngine.TICKS_PER_DAY);
            loan.setLastInterestDay(now / MarketEngine.TICKS_PER_DAY);
            loan.setOverdueSinceTick(-1L);
        }
        loan.setPrincipal(loan.getPrincipal() + amount);
        acc.addBalance(amount);
        acc.addTradeRecord(new TradeRecord(now, "LOAN+", "CR", 1, amount, amount, 0.0));

        return ActionResult.ok("msg.mc_stock_market.loan_borrow_ok",
                String.format("%.2f", amount), String.format("%.2f", loan.getTotalDebt()), cfg.loanTermDays);
    }

    public static ActionResult repayLoan(MarketEngine engine, UUID playerId, String playerName,
                                         double requestedAmount, EngineConfig cfg) {
        PlayerAccount acc = engine.getOrCreateAccount(playerId, playerName, cfg);
        LoanState loan = acc.getLoan();
        if (!loan.hasDebt()) {
            return ActionResult.fail("msg.mc_stock_market.loan_none");
        }
        double totalDebt = loan.getTotalDebt();
        double toPay = requestedAmount <= 0.0 ? Math.min(acc.getBalance(), totalDebt)
                : Math.min(requestedAmount, totalDebt);
        if (toPay <= 0.0 || acc.getBalance() + 1e-6 < toPay) {
            return ActionResult.fail("msg.mc_stock_market.insufficient_balance",
                    String.format("%.2f", toPay), String.format("%.2f", acc.getBalance()));
        }

        double paid = loan.applyPayment(toPay);
        acc.addBalance(-paid);
        acc.addTradeRecord(new TradeRecord(engine.getMarketTick(), "LOAN-", "CR", 1, paid, paid, 0.0));
        if (!loan.hasDebt()) {
            return ActionResult.ok("msg.mc_stock_market.loan_paid_full", String.format("%.2f", paid));
        }
        return ActionResult.ok("msg.mc_stock_market.loan_repay_ok",
                String.format("%.2f", paid), String.format("%.2f", loan.getTotalDebt()));
    }

    public static void addForcedDebt(MarketEngine engine, PlayerAccount acc, double shortfall, EngineConfig cfg) {
        if (shortfall <= 0.01) return;
        LoanState loan = acc.getLoan();
        long now = engine.getMarketTick();
        if (!loan.hasDebt()) {
            loan.setBorrowedTick(now);
            // Margin blow-through debt gets 1 in-game day grace before overdue enforcement
            loan.setDueTick(now + MarketEngine.TICKS_PER_DAY);
            loan.setLastInterestDay(now / MarketEngine.TICKS_PER_DAY);
        }
        loan.setPrincipal(loan.getPrincipal() + shortfall);
    }

    /**
     * Accrues daily interest (2% normal, 5% overdue) once per in-game day for every account with debt.
     */
    public static void accrueDailyLoanInterest(MarketEngine engine, long currentDay, EngineConfig cfg) {
        long now = engine.getMarketTick();
        for (PlayerAccount acc : engine.getAccounts().values()) {
            LoanState loan = acc.getLoan();
            if (!loan.hasDebt()) continue;
            if (loan.getLastInterestDay() < 0L) {
                loan.setLastInterestDay(currentDay);
                continue;
            }
            long daysElapsed = currentDay - loan.getLastInterestDay();
            if (daysElapsed <= 0L) continue;

            boolean overdue = loan.isOverdue(now);
            if (overdue && loan.getOverdueSinceTick() < 0L) {
                loan.setOverdueSinceTick(now);
            }
            double macroMult = engine.getMacroSeason() != null
                    ? engine.getMacroSeason().getLoanInterestMultiplier() : 1.0;
            double rate = (overdue ? cfg.loanOverdueRate : cfg.loanDailyRate) * macroMult;
            for (long d = 0; d < daysElapsed; d++) {
                double base = cfg.loanCompoundInterest ? loan.getTotalDebt() : loan.getPrincipal();
                loan.setAccruedInterest(loan.getAccruedInterest() + base * rate);
            }
            loan.setLastInterestDay(currentDay);
        }
    }

    /**
     * Step 1 of overdue liquidation: seize available CR balance, then optionally force-sell all stock holdings.
     */
    public static AccountLiquidationReport liquidateAccountCashAndStocksForDebt(MarketEngine engine,
                                                                                 PlayerAccount acc,
                                                                                 EngineConfig cfg) {
        LoanState loan = acc.getLoan();
        if (!loan.hasDebt()) {
            return new AccountLiquidationReport(0.0, 0.0, 0, 0.0);
        }

        double cashSeized = 0.0;
        double stockProceeds = 0.0;
        int sharesSold = 0;

        // 1. Seize available cash CR
        if (acc.getBalance() > 0.01) {
            double take = Math.min(acc.getBalance(), loan.getTotalDebt());
            double paid = loan.applyPayment(take);
            acc.addBalance(-paid);
            cashSeized += paid;
        }

        // 2. Force-liquidate stock holdings if still in debt and enabled
        if (loan.hasDebt() && cfg.liquidateStocksFirst) {
            for (StockId id : StockId.values()) {
                if (!loan.hasDebt()) break;
                int qty = acc.getTotalShares(id);
                if (qty <= 0) continue;
                MarketEngine.TradeResult res = engine.sellSpot(acc.getPlayerId(), acc.getLastKnownName(),
                        id, qty, true, cfg);
                if (res.success() && acc.getBalance() > 0.01) {
                    sharesSold += qty;
                    double take = Math.min(acc.getBalance(), loan.getTotalDebt());
                    double paid = loan.applyPayment(take);
                    acc.addBalance(-paid);
                    stockProceeds += paid;
                }
            }
        }

        // 3. v2.0.0 Anti-Asset-Hiding: Force-close active leveraged & FX margin positions to claw back equity for overdue debt!
        if (loan.hasDebt() && (!acc.getLeveragedPositions().isEmpty() || !acc.getFxPositions().isEmpty())) {
            double beforeBal = acc.getBalance();
            if (!acc.getLeveragedPositions().isEmpty()) {
                List<LeveragedPosition> copy = new ArrayList<>(acc.getLeveragedPositions());
                acc.getLeveragedPositions().clear();
                for (LeveragedPosition pos : copy) {
                    double p = engine.getStock(pos.getStockId()).getPrice();
                    double eq = Math.max(0.0, pos.getMargin() + pos.computeUnrealizedPnl(p));
                    if (eq > 0.0) acc.addBalance(eq);
                }
            }
            if (!acc.getFxPositions().isEmpty()) {
                List<FxPosition> copy = new ArrayList<>(acc.getFxPositions());
                acc.getFxPositions().clear();
                for (FxPosition pos : copy) {
                    double s = engine.getFxPool(pos.getPair()).getCurrentSpotRate(cfg);
                    double eq = Math.max(0.0, pos.getMargin() + pos.computeUnrealizedPnl(s));
                    if (eq > 0.0) acc.addBalance(eq);
                }
            }
            double recovered = Math.max(0.0, acc.getBalance() - beforeBal);
            if (recovered > 0.01) {
                double take = Math.min(acc.getBalance(), loan.getTotalDebt());
                double paid = loan.applyPayment(take);
                acc.addBalance(-paid);
                cashSeized += paid;
            }
        }

        return new AccountLiquidationReport(cashSeized, stockProceeds, sharesSold, loan.getTotalDebt());
    }

    // ===================== LIMIT ORDERS =====================

    public static ActionResult placeLimitOrder(MarketEngine engine, UUID playerId, String playerName,
                                               StockId stockId, LimitOrder.OrderType type,
                                               double targetPrice, int shares, EngineConfig cfg) {
        if (!Double.isFinite(targetPrice) || targetPrice < StockState.MIN_PRICE || shares <= 0) {
            return ActionResult.fail("msg.mc_stock_market.invalid_quantity");
        }
        PlayerAccount acc = engine.getOrCreateAccount(playerId, playerName, cfg);
        int maxOrders = acc.getRank().getMaxActiveOrders();
        if (acc.getOrders().size() >= maxOrders) {
            return ActionResult.fail("msg.mc_stock_market.order_limit_reached", maxOrders);
        }
        int owned = acc.getTotalShares(stockId);
        if (owned < shares) {
            return ActionResult.fail("msg.mc_stock_market.insufficient_shares", stockId.getCode(), owned);
        }
        LimitOrder order = new LimitOrder(UUID.randomUUID(), stockId, type, targetPrice, shares, engine.getMarketTick());
        acc.getOrders().add(order);
        return ActionResult.ok("msg.mc_stock_market.order_placed",
                type.name(), stockId.getCode(), shares, String.format("%.2f", targetPrice));
    }

    public static boolean cancelLimitOrder(MarketEngine engine, UUID playerId, UUID orderId) {
        PlayerAccount acc = engine.getAccounts().get(playerId);
        if (acc == null) return false;
        return acc.getOrders().removeIf(o -> o.getOrderId().equals(orderId));
    }

    /**
     * Checks and executes triggered TP/SL orders for ALL players (including offline players).
     */
    public static List<OrderTriggerEvent> processLimitOrders(MarketEngine engine, EngineConfig cfg) {
        List<OrderTriggerEvent> triggered = new ArrayList<>();
        if (engine.isCircuitBreakerActive() || engine.isTradingHaltedForNight(cfg)) {
            return triggered;
        }
        for (PlayerAccount acc : engine.getAccounts().values()) {
            Iterator<LimitOrder> it = acc.getOrders().iterator();
            while (it.hasNext()) {
                LimitOrder order = it.next();
                double price = engine.getStock(order.getStockId()).getPrice();
                if (!order.shouldTrigger(price)) continue;

                int unlocked = acc.getUnlockedShares(order.getStockId(), engine.getMarketTick());
                if (unlocked <= 0) {
                    if (acc.getTotalShares(order.getStockId()) <= 0) {
                        it.remove();
                    }
                    continue;
                }
                int qty = Math.min(order.getShares(), unlocked);
                MarketEngine.TradeResult res = engine.sellSpot(acc.getPlayerId(), acc.getLastKnownName(),
                        order.getStockId(), qty, false, cfg);
                if (res.success()) {
                    it.remove();
                    triggered.add(new OrderTriggerEvent(acc.getPlayerId(), acc.getLastKnownName(),
                            order.getStockId(), order.getType(), qty, price, res.totalCr(), res.realizedPnl()));
                    acc.addOfflineSummary(String.format("[%s] %s x%d @ %.2f CR -> %.2f CR (PnL %+.2f)",
                            order.getType().name(), order.getStockId().getCode(), qty, price, res.totalCr(), res.realizedPnl()));
                }
            }
        }
        return triggered;
    }

    // ===================== LEVERAGE & SHORTING =====================

    public static ActionResult openLeveragedPosition(MarketEngine engine, UUID playerId, String playerName,
                                                     StockId stockId, boolean isShort, int shares, int leverage,
                                                     EngineConfig cfg) {
        if (shares <= 0 || leverage < 1) {
            return ActionResult.fail("msg.mc_stock_market.invalid_quantity");
        }
        if (engine.isTradingHaltedForNight(cfg)) {
            return ActionResult.fail("msg.mc_stock_market.market_closed_night");
        }
        if (engine.isCircuitBreakerActive()) {
            return ActionResult.fail("msg.mc_stock_market.circuit_breaker_halted",
                    engine.getCircuitBreakerRemainingTicks() > 0 ? Math.max(1, engine.getCircuitBreakerRemainingTicks() / 20) : engine.getCircuitBreakerRemainingCycles());
        }
        PlayerAccount acc = engine.getOrCreateAccount(playerId, playerName, cfg);
        int allowedMax = Math.min(cfg.maxLeverage, acc.getRank().getMaxLeverage());
        if (leverage > allowedMax) {
            return ActionResult.fail("msg.mc_stock_market.leverage_locked", allowedMax);
        }

        double price = engine.getStock(stockId).getPrice();
        double notional = price * shares;
        double margin = notional / leverage;
        boolean useSniper = isShort && acc.isShortSniperActive();
        double fee = useSniper ? 0.0 : (notional * cfg.buyTaxRate * Math.max(0.1, cfg.relicFeeMultiplier));
        double totalRequired = margin + fee;

        if (acc.getBalance() + 1e-6 < totalRequired) {
            return ActionResult.fail("msg.mc_stock_market.insufficient_balance",
                    String.format("%.2f", totalRequired), String.format("%.2f", acc.getBalance()));
        }

        acc.addBalance(-totalRequired);
        if (useSniper) {
            acc.setShortSniperActive(false);
        }
        LeveragedPosition pos = new LeveragedPosition(UUID.randomUUID(), stockId, isShort, shares, leverage,
                price, margin, engine.getMarketTick());
        pos.setSniperProtected(useSniper);
        acc.getLeveragedPositions().add(pos);
        engine.getStock(stockId).addVolume(shares);
        acc.addTradeRecord(new TradeRecord(engine.getMarketTick(),
                isShort ? "SHORT" : "LONG" + leverage + "x", stockId.getCode(), shares, price, totalRequired, 0.0));

        return ActionResult.ok("msg.mc_stock_market.margin_open_ok",
                isShort ? "SHORT" : "LONG", leverage, stockId.getCode(), shares,
                String.format("%.2f", price), String.format("%.2f", margin));
    }

    public static ActionResult closeLeveragedPosition(MarketEngine engine, UUID playerId, String playerName,
                                                      UUID positionId, EngineConfig cfg) {
        if (engine.isTradingHaltedForNight(cfg)) {
            return ActionResult.fail("msg.mc_stock_market.market_closed_night");
        }
        PlayerAccount acc = engine.getOrCreateAccount(playerId, playerName, cfg);
        Iterator<LeveragedPosition> it = acc.getLeveragedPositions().iterator();
        while (it.hasNext()) {
            LeveragedPosition pos = it.next();
            if (pos.getPositionId().equals(positionId)) {
                it.remove();
                return settleClosedPosition(engine, acc, pos, cfg);
            }
        }
        return ActionResult.fail("msg.mc_stock_market.margin_not_found");
    }

    public static ActionResult coverShortsForStock(MarketEngine engine, UUID playerId, String playerName,
                                                   StockId stockId, EngineConfig cfg) {
        if (engine.isTradingHaltedForNight(cfg)) {
            return ActionResult.fail("msg.mc_stock_market.market_closed_night");
        }
        PlayerAccount acc = engine.getOrCreateAccount(playerId, playerName, cfg);
        List<LeveragedPosition> matching = new ArrayList<>();
        Iterator<LeveragedPosition> it = acc.getLeveragedPositions().iterator();
        while (it.hasNext()) {
            LeveragedPosition p = it.next();
            if (p.isShort() && p.getStockId() == stockId) {
                matching.add(p);
                it.remove();
            }
        }
        if (matching.isEmpty()) {
            return ActionResult.fail("msg.mc_stock_market.margin_not_found");
        }
        double totalPnl = 0.0;
        double totalReturned = 0.0;
        for (LeveragedPosition p : matching) {
            double price = engine.getStock(p.getStockId()).getPrice();
            double pnl = p.computeUnrealizedPnl(price);
            double fee = price * p.getShares() * cfg.sellTaxRate * acc.getRank().getSellTaxMultiplier() * Math.max(0.1, cfg.relicFeeMultiplier);
            double equity = p.getMargin() + pnl - fee;
            if (equity >= 0.0) {
                acc.addBalance(equity);
                totalReturned += equity;
            } else {
                addForcedDebt(engine, acc, -equity, cfg);
            }
            acc.addRealizedPnl(pnl - fee);
            totalPnl += (pnl - fee);
            acc.addTradeRecord(new TradeRecord(engine.getMarketTick(), "COVER", stockId.getCode(),
                    p.getShares(), price, Math.max(0.0, equity), pnl - fee));
        }
        return ActionResult.ok("msg.mc_stock_market.margin_close_ok",
                stockId.getCode(), String.format("%.2f", totalReturned), String.format("%+.2f", totalPnl));
    }

    private static ActionResult settleClosedPosition(MarketEngine engine, PlayerAccount acc,
                                                     LeveragedPosition pos, EngineConfig cfg) {
        double price = engine.getStock(pos.getStockId()).getPrice();
        double pnl = pos.computeUnrealizedPnl(price);
        double fee = price * pos.getShares() * cfg.sellTaxRate * acc.getRank().getSellTaxMultiplier() * Math.max(0.1, cfg.relicFeeMultiplier);
        double equity = pos.getMargin() + pnl - fee;
        if (equity >= 0.0) {
            acc.addBalance(equity);
        } else {
            addForcedDebt(engine, acc, -equity, cfg);
        }
        double netPnl = pnl - fee;
        acc.addRealizedPnl(netPnl);
        acc.addTradeRecord(new TradeRecord(engine.getMarketTick(),
                pos.isShort() ? "COVER" : "CLOSE", pos.getStockId().getCode(),
                pos.getShares(), price, Math.max(0.0, equity), netPnl));
        return ActionResult.ok("msg.mc_stock_market.margin_close_ok",
                pos.getStockId().getCode(), String.format("%.2f", Math.max(0.0, equity)), String.format("%+.2f", netPnl));
    }

    /**
     * Checks margin liquidation ONLY for currently online players (strict offline protection!).
     */
    public static List<MarginLiquidationEvent> processMarginLiquidations(MarketEngine engine,
                                                                         Set<UUID> onlinePlayerIds,
                                                                         EngineConfig cfg) {
        List<MarginLiquidationEvent> events = new ArrayList<>();
        for (UUID onlineId : onlinePlayerIds) {
            PlayerAccount acc = engine.getAccounts().get(onlineId);
            if (acc == null || acc.getLeveragedPositions().isEmpty()) continue;

            Iterator<LeveragedPosition> it = acc.getLeveragedPositions().iterator();
            while (it.hasNext()) {
                LeveragedPosition pos = it.next();
                double price = engine.getStock(pos.getStockId()).getPrice();
                if (!pos.shouldForceLiquidate(price)) continue;

                it.remove();
                double pnl = pos.computeUnrealizedPnl(price);
                double equity = pos.getMargin() + pnl;
                double shortfall = 0.0;
                if (equity > 0.0) {
                    acc.addBalance(equity);
                } else {
                    shortfall = -equity;
                    addForcedDebt(engine, acc, shortfall, cfg);
                }
                acc.addRealizedPnl(pnl);
                acc.addTradeRecord(new TradeRecord(engine.getMarketTick(), "LIQUID", pos.getStockId().getCode(),
                        pos.getShares(), price, Math.max(0.0, equity), pnl));
                events.add(new MarginLiquidationEvent(acc.getPlayerId(), acc.getLastKnownName(),
                        pos.getStockId(), pos.isShort(), pos.getLeverage(), pos.getMargin(), shortfall));
            }
        }
        return events;
    }

    public static ActionResult closeAllLeveragedPositions(MarketEngine engine, UUID playerId, String playerName, EngineConfig cfg) {
        if (engine.isTradingHaltedForNight(cfg)) {
            return ActionResult.fail("msg.mc_stock_market.market_closed_night");
        }
        PlayerAccount acc = engine.getOrCreateAccount(playerId, playerName, cfg);
        if (acc.getLeveragedPositions().isEmpty()) {
            return ActionResult.fail("msg.mc_stock_market.margin_not_found");
        }
        List<LeveragedPosition> copy = new ArrayList<>(acc.getLeveragedPositions());
        acc.getLeveragedPositions().clear();
        double totalReturned = 0.0;
        double totalPnl = 0.0;
        for (LeveragedPosition pos : copy) {
            double price = engine.getStock(pos.getStockId()).getPrice();
            double pnl = pos.computeUnrealizedPnl(price);
            // v2.0.0 Fix: Apply Golden Abacus relicFeeMultiplier consistently on Close All!
            double fee = price * pos.getShares() * cfg.sellTaxRate * acc.getRank().getSellTaxMultiplier() * Math.max(0.1, cfg.relicFeeMultiplier);
            double equity = pos.getMargin() + pnl - fee;
            if (equity >= 0.0) {
                acc.addBalance(equity);
                totalReturned += equity;
            } else {
                addForcedDebt(engine, acc, -equity, cfg);
            }
            double netPnl = pnl - fee;
            acc.addRealizedPnl(netPnl);
            totalPnl += netPnl;
            acc.addTradeRecord(new TradeRecord(engine.getMarketTick(),
                    pos.isShort() ? "COVER" : "CLOSE", pos.getStockId().getCode(),
                    pos.getShares(), price, Math.max(0.0, equity), netPnl));
        }
        return ActionResult.ok("msg.mc_stock_market.margin_close_all_ok",
                copy.size(), String.format("%.2f", totalReturned), String.format("%+.2f", totalPnl));
    }

    // ===================== FX MARGIN / SHORT CONTRACTS =====================

    public record FxLiquidationEvent(UUID playerId, String playerName, FxPair pair,
                                     boolean isShort, int leverage, double lostMargin, double debtAdded) {}

    public static ActionResult openFxPosition(MarketEngine engine, UUID playerId, String playerName,
                                              FxPair pair, boolean isShort, int units, int leverage,
                                              EngineConfig cfg) {
        if (engine.isTradingHaltedForNight(cfg)) {
            return ActionResult.fail("msg.mc_stock_market.market_closed_night");
        }
        if (pair == null || !cfg.isPairEnabled(pair)) {
            return ActionResult.fail("msg.mc_stock_market.unknown_fx");
        }
        if (units <= 0 || leverage < 1) {
            return ActionResult.fail("msg.mc_stock_market.invalid_quantity");
        }
        PlayerAccount acc = engine.getOrCreateAccount(playerId, playerName, cfg);
        int allowedMax = Math.min(cfg.maxLeverage, acc.getRank().getMaxLeverage());
        if (leverage > allowedMax) {
            return ActionResult.fail("msg.mc_stock_market.leverage_locked", allowedMax);
        }
        FxPoolState pool = engine.getFxPool(pair);
        double spot = pool.getCurrentSpotRate(cfg);
        double notional = spot * units;
        double margin = notional / leverage;
        double fee = notional * 0.002 * Math.max(0.1, cfg.relicFeeMultiplier);
        double totalReq = margin + fee;
        if (acc.getBalance() + 1e-6 < totalReq) {
            return ActionResult.fail("msg.mc_stock_market.insufficient_balance",
                    String.format("%.2f", totalReq), String.format("%.2f", acc.getBalance()));
        }

        acc.addBalance(-totalReq);
        FxPosition pos = new FxPosition(UUID.randomUUID(), pair, isShort, units, leverage,
                spot, margin, engine.getMarketTick());
        acc.getFxPositions().add(pos);
        // Subtle market depth feedback: shorting nudges imbalance up (bearish rate), longing nudges imbalance down (bullish rate)
        double nudge = Math.min(pair.getScale() * 0.25, units * 0.15) * (isShort ? 1.0 : -1.0);
        pool.setImbalance(pool.getImbalance() + nudge);

        acc.addTradeRecord(new TradeRecord(engine.getMarketTick(),
                isShort ? "FX_SHORT" : "FX_LONG", pair.getCode(), units, spot, totalReq, 0.0));
        return ActionResult.ok("msg.mc_stock_market.fx_pos_open_ok",
                isShort ? "SHORT" : "LONG", leverage, pair.getCode(), units,
                String.format("%.2f", spot), String.format("%.2f", margin));
    }

    public static ActionResult closeFxPosition(MarketEngine engine, UUID playerId, String playerName,
                                               UUID positionId, EngineConfig cfg) {
        if (engine.isTradingHaltedForNight(cfg)) {
            return ActionResult.fail("msg.mc_stock_market.market_closed_night");
        }
        PlayerAccount acc = engine.getOrCreateAccount(playerId, playerName, cfg);
        Iterator<FxPosition> it = acc.getFxPositions().iterator();
        while (it.hasNext()) {
            FxPosition pos = it.next();
            if (pos.getPositionId().equals(positionId)) {
                it.remove();
                return settleClosedFxPosition(engine, acc, pos, cfg);
            }
        }
        return ActionResult.fail("msg.mc_stock_market.margin_not_found");
    }

    public static ActionResult closeAllFxPositions(MarketEngine engine, UUID playerId, String playerName, EngineConfig cfg) {
        if (engine.isTradingHaltedForNight(cfg)) {
            return ActionResult.fail("msg.mc_stock_market.market_closed_night");
        }
        PlayerAccount acc = engine.getOrCreateAccount(playerId, playerName, cfg);
        if (acc.getFxPositions().isEmpty()) {
            return ActionResult.fail("msg.mc_stock_market.margin_not_found");
        }
        List<FxPosition> copy = new ArrayList<>(acc.getFxPositions());
        acc.getFxPositions().clear();
        double totalReturned = 0.0;
        double totalPnl = 0.0;
        for (FxPosition pos : copy) {
            double spot = engine.getFxPool(pos.getPair()).getCurrentSpotRate(cfg);
            double pnl = pos.computeUnrealizedPnl(spot);
            double fee = spot * pos.getUnits() * 0.002 * acc.getRank().getSellTaxMultiplier() * Math.max(0.1, cfg.relicFeeMultiplier);
            double equity = pos.getMargin() + pnl - fee;
            if (equity >= 0.0) {
                acc.addBalance(equity);
                totalReturned += equity;
            } else {
                addForcedDebt(engine, acc, -equity, cfg);
            }
            double netPnl = pnl - fee;
            acc.addRealizedPnl(netPnl);
            totalPnl += netPnl;
            acc.addTradeRecord(new TradeRecord(engine.getMarketTick(), "FX_CLS", pos.getPair().getCode(),
                    pos.getUnits(), spot, Math.max(0.0, equity), netPnl));
        }
        return ActionResult.ok("msg.mc_stock_market.margin_close_all_ok",
                copy.size(), String.format("%.2f", totalReturned), String.format("%+.2f", totalPnl));
    }

    private static ActionResult settleClosedFxPosition(MarketEngine engine, PlayerAccount acc,
                                                       FxPosition pos, EngineConfig cfg) {
        double spot = engine.getFxPool(pos.getPair()).getCurrentSpotRate(cfg);
        double pnl = pos.computeUnrealizedPnl(spot);
        double fee = spot * pos.getUnits() * 0.002 * acc.getRank().getSellTaxMultiplier() * Math.max(0.1, cfg.relicFeeMultiplier);
        double equity = pos.getMargin() + pnl - fee;
        if (equity >= 0.0) {
            acc.addBalance(equity);
        } else {
            addForcedDebt(engine, acc, -equity, cfg);
        }
        double netPnl = pnl - fee;
        acc.addRealizedPnl(netPnl);
        acc.addTradeRecord(new TradeRecord(engine.getMarketTick(), "FX_CLS", pos.getPair().getCode(),
                pos.getUnits(), spot, Math.max(0.0, equity), netPnl));
        return ActionResult.ok("msg.mc_stock_market.margin_close_ok",
                pos.getPair().getCode(), String.format("%.2f", Math.max(0.0, equity)), String.format("%+.2f", netPnl));
    }

    public static List<FxLiquidationEvent> processFxLiquidations(MarketEngine engine,
                                                                 Set<UUID> onlinePlayerIds,
                                                                 EngineConfig cfg) {
        List<FxLiquidationEvent> events = new ArrayList<>();
        for (UUID onlineId : onlinePlayerIds) {
            PlayerAccount acc = engine.getAccounts().get(onlineId);
            if (acc == null || acc.getFxPositions().isEmpty()) continue;

            Iterator<FxPosition> it = acc.getFxPositions().iterator();
            while (it.hasNext()) {
                FxPosition pos = it.next();
                double spot = engine.getFxPool(pos.getPair()).getCurrentSpotRate(cfg);
                if (!pos.shouldForceLiquidate(spot)) continue;

                it.remove();
                double pnl = pos.computeUnrealizedPnl(spot);
                double equity = pos.getMargin() + pnl;
                double shortfall = 0.0;
                if (equity > 0.0) {
                    acc.addBalance(equity);
                } else {
                    shortfall = -equity;
                    addForcedDebt(engine, acc, shortfall, cfg);
                }
                acc.addRealizedPnl(pnl);
                acc.addTradeRecord(new TradeRecord(engine.getMarketTick(), "FX_LIQ", pos.getPair().getCode(),
                        pos.getUnits(), spot, Math.max(0.0, equity), pnl));
                events.add(new FxLiquidationEvent(acc.getPlayerId(), acc.getLastKnownName(),
                        pos.getPair(), pos.isShort(), pos.getLeverage(), pos.getMargin(), shortfall));
            }
        }
        return events;
    }

    // ===================== WEEKLY DIVIDENDS =====================

    public static List<DividendPayout> distributeWeeklyDividends(MarketEngine engine, EngineConfig cfg) {
        List<DividendPayout> payouts = new ArrayList<>();
        long now = engine.getMarketTick();

        for (PlayerAccount acc : engine.getAccounts().values()) {
            double totalCash = 0.0;
            List<StockId> majorStocks = new ArrayList<>();

            for (StockId id : StockId.values()) {
                int shares = acc.getTotalShares(id);
                if (shares <= 0) continue;
                double price = engine.getStock(id).getPrice();
                double mv = shares * price;
                // 1.5% weekly cash dividend; ETF gets extra 0.2% compound bonus
                double rate = id.isIndexFund() ? 0.017 : 0.015;
                totalCash += mv * rate;

                if (acc.isMajorShareholder(id, price, now)) {
                    majorStocks.add(id);
                }
            }

            if (totalCash > 0.01 || !majorStocks.isEmpty()) {
                acc.addBalance(totalCash);
                acc.addRealizedPnl(totalCash);
                acc.addTradeRecord(new TradeRecord(now, "DIVIDEND", "ALL", 1, totalCash, totalCash, totalCash));
                acc.addOfflineSummary(String.format("[DIVIDEND] +%.2f CR (Major stocks: %d)", totalCash, majorStocks.size()));
                payouts.add(new DividendPayout(acc.getPlayerId(), acc.getLastKnownName(), totalCash, majorStocks));
            }
        }
        return payouts;
    }

    public static double computeIgsGuardCost(boolean elite, boolean isIgsMajor) {
        double base = elite ? 600.0 : 250.0;
        return isIgsMajor ? Math.round(base * 0.75 * 100.0) / 100.0 : base;
    }
}
