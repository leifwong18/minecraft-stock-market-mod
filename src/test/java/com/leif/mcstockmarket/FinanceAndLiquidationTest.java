package com.leif.mcstockmarket;

import com.leif.mcstockmarket.core.EngineConfig;
import com.leif.mcstockmarket.core.FinanceService;
import com.leif.mcstockmarket.core.LimitOrder;
import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.PlayerAccount;
import com.leif.mcstockmarket.core.StockId;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class FinanceAndLiquidationTest {

    @Test
    void loanInterestOverdueAndCashPlusStockLiquidation() {
        MarketEngine engine = new MarketEngine(new Random(1L));
        EngineConfig cfg = EngineConfig.defaults();
        UUID pid = UUID.randomUUID();
        PlayerAccount acc = engine.getOrCreateAccount(pid, "Borrower", cfg);

        // Borrow 1000 CR (initial limit) on top of 200 CR starting balance
        FinanceService.ActionResult borrow = FinanceService.borrowLoan(engine, pid, "Borrower", 1000.0, cfg);
        assertTrue(borrow.success());
        assertEquals(1200.0, acc.getBalance(), 1e-6);

        // Buy 5 shares of DSM
        assertTrue(engine.buySpot(pid, "Borrower", StockId.DSM, 5, cfg).success());
        // Spend most remaining cash so cash alone won't cover debt
        acc.setBalance(100.0);

        // Advance 7 in-game days -> becomes overdue, accrues 7 * 2% = 14% simple interest = 140 CR
        for (int day = 1; day <= 7; day++) {
            engine.advanceTick(MarketEngine.TICKS_PER_DAY);
            FinanceService.accrueDailyLoanInterest(engine, day, cfg);
        }
        assertTrue(acc.getLoan().isOverdue(engine.getMarketTick()));
        assertTrue(acc.getLoan().getTotalDebt() > 1100.0);

        // Major shareholder perks must be frozen while overdue
        assertFalse(acc.isMajorShareholder(StockId.DSM, 100.0, engine.getMarketTick()));

        // Liquidate cash + stocks first
        FinanceService.AccountLiquidationReport rep =
                FinanceService.liquidateAccountCashAndStocksForDebt(engine, acc, cfg);
        assertEquals(100.0, rep.cashSeized(), 1e-6);
        assertEquals(5, rep.sharesSold());
        assertTrue(rep.stockProceeds() > 450.0);
        assertEquals(0, acc.getTotalShares(StockId.DSM));
        assertTrue(rep.remainingDebt() > 0.0, "Remaining debt should stay for inventory seizure");
    }

    @Test
    void limitOrdersExecuteAutomaticallyEvenWhenOffline() {
        MarketEngine engine = new MarketEngine(new Random(2L));
        EngineConfig cfg = EngineConfig.defaults();
        UUID pid = UUID.randomUUID();
        PlayerAccount acc = engine.getOrCreateAccount(pid, "OfflineTrader", cfg);
        acc.addBalance(1000.0);

        assertTrue(engine.buySpot(pid, "OfflineTrader", StockId.RST, 5, cfg).success());
        assertTrue(FinanceService.placeLimitOrder(engine, pid, "OfflineTrader",
                StockId.RST, LimitOrder.OrderType.TAKE_PROFIT, 120.0, 5, cfg).success());

        // Rally RST to 125 CR -> triggers immediately under T+0
        engine.getStock(StockId.RST).setPrice(125.0);

        List<FinanceService.OrderTriggerEvent> triggered = FinanceService.processLimitOrders(engine, cfg);
        assertEquals(1, triggered.size());
        assertEquals(5, triggered.get(0).sharesSold());
        assertEquals(0, acc.getTotalShares(StockId.RST));
        assertTrue(acc.getOrders().isEmpty());
        assertFalse(acc.getPendingOfflineSummary().isEmpty());
    }

    @Test
    void marginLiquidationRespectsOfflineProtectionAndRollsShortfallToDebt() {
        MarketEngine engine = new MarketEngine(new Random(3L));
        EngineConfig cfg = EngineConfig.defaults();
        UUID pid = UUID.randomUUID();
        PlayerAccount acc = engine.getOrCreateAccount(pid, "Leverager", cfg);
        acc.addBalance(2000.0);

        // Even Lv.0 Rookie can open 2x leveraged or 1x short positions immediately!
        FinanceService.ActionResult open = FinanceService.openLeveragedPosition(
                engine, pid, "Leverager", StockId.IGS, false, 10, 2, cfg);
        assertTrue(open.success());
        assertEquals(1, acc.getLeveragedPositions().size());

        // Crash IGS to 40 CR (loss = -600 CR on 500 CR margin -> blow-through shortfall = 100 CR)
        engine.getStock(StockId.IGS).setPrice(40.0);

        // Offline: MUST NOT liquidate!
        List<FinanceService.MarginLiquidationEvent> offlineRes =
                FinanceService.processMarginLiquidations(engine, Set.of(), cfg);
        assertTrue(offlineRes.isEmpty(), "Offline players must be protected from forced margin liquidation");
        assertEquals(1, acc.getLeveragedPositions().size());

        // Online: liquidates and rolls 100 CR blow-through shortfall into loan debt
        List<FinanceService.MarginLiquidationEvent> onlineRes =
                FinanceService.processMarginLiquidations(engine, Set.of(pid), cfg);
        assertEquals(1, onlineRes.size());
        assertEquals(0, acc.getLeveragedPositions().size());
        assertEquals(100.0, onlineRes.get(0).shortfallAddedToDebt(), 1e-6);
        assertEquals(100.0, acc.getLoan().getTotalDebt(), 1e-6);
    }

    @Test
    void rookieCanShortSellAt1xAnd2xImmediately() {
        MarketEngine engine = new MarketEngine(new Random(9L));
        EngineConfig cfg = EngineConfig.defaults();
        UUID pid = UUID.randomUUID();
        PlayerAccount acc = engine.getOrCreateAccount(pid, "RookieBear", cfg);
        acc.addBalance(500.0);

        // Rookie opens 1x short and 2x short immediately with 0 realized PnL
        assertTrue(FinanceService.openLeveragedPosition(engine, pid, "RookieBear", StockId.DSM, true, 2, 1, cfg).success());
        assertTrue(FinanceService.openLeveragedPosition(engine, pid, "RookieBear", StockId.IGS, true, 2, 2, cfg).success());
        // 3x still requires Short-Term rank
        assertFalse(FinanceService.openLeveragedPosition(engine, pid, "RookieBear", StockId.BKC, true, 1, 3, cfg).success());
    }

    @Test
    void weeklyDividendsAndMajorShareholderGate() {
        MarketEngine engine = new MarketEngine(new Random(4L));
        EngineConfig cfg = EngineConfig.defaults();
        UUID pid = UUID.randomUUID();
        PlayerAccount acc = engine.getOrCreateAccount(pid, "Whale", cfg);
        acc.addBalance(25_000.0);

        assertTrue(engine.buySpot(pid, "Whale", StockId.DSM, 20, cfg).success());
        // v2.0.0: 20 shares / 2000 CR is no longer enough for Major Shareholder (requires >= 100 shares AND >= 15,000 CR)
        assertFalse(acc.isMajorShareholder(StockId.DSM, 100.0, engine.getMarketTick(), cfg));

        assertTrue(engine.buySpot(pid, "Whale", StockId.DSM, 130, cfg).success());
        // 150 shares at 100 CR = 15,000 CR -> qualifies as Tier 1 Major Shareholder!
        assertTrue(acc.isMajorShareholder(StockId.DSM, 100.0, engine.getMarketTick(), cfg));

        List<FinanceService.DividendPayout> payouts = FinanceService.distributeWeeklyDividends(engine, cfg);
        assertEquals(1, payouts.size());
        assertEquals(225.0, payouts.get(0).cashDividend(), 1e-3); // 1.5% of 15,000 CR
        assertTrue(payouts.get(0).majorStocks().contains(StockId.DSM));
    }

    @Test
    void fxContractsLongShortCloseAllAndLiquidationWork() {
        MarketEngine engine = new MarketEngine(new Random(77L));
        EngineConfig cfg = EngineConfig.defaults();
        UUID pid = UUID.randomUUID();
        PlayerAccount acc = engine.getOrCreateAccount(pid, "FxTrader", cfg);
        acc.addBalance(5000.0);

        // Open 2x Short on DIA/CR and 1x Long on EMR/CR
        var sRes = FinanceService.openFxPosition(engine, pid, "FxTrader",
                com.leif.mcstockmarket.core.FxPair.DIA_CR, true, 10, 2, cfg);
        assertTrue(sRes.success(), "Rookie should be able to open 2x FX short");
        var lRes = FinanceService.openFxPosition(engine, pid, "FxTrader",
                com.leif.mcstockmarket.core.FxPair.EMR_CR, false, 20, 1, cfg);
        assertTrue(lRes.success());
        assertEquals(2, acc.getFxPositions().size());

        // Simulate DIA/CR dropping (favorable for short) -> close single FX position in profit
        engine.getFxPool(com.leif.mcstockmarket.core.FxPair.DIA_CR).setImbalance(120.0);
        double balBefore = acc.getBalance();
        var close1 = FinanceService.closeFxPosition(engine, pid, "FxTrader",
                acc.getFxPositions().get(0).getPositionId(), cfg);
        assertTrue(close1.success());
        assertTrue(acc.getBalance() > balBefore + 500.0, "Profitable FX short should return margin + profit");
        assertEquals(1, acc.getFxPositions().size());

        // Close all remaining FX contracts
        var closeAll = FinanceService.closeAllFxPositions(engine, pid, "FxTrader", cfg);
        assertTrue(closeAll.success());
        assertTrue(acc.getFxPositions().isEmpty());

        // Offline protection on FX liquidation (open 2x Long at elevated rate, then crash to floor)
        engine.getFxPool(com.leif.mcstockmarket.core.FxPair.DIA_CR).setImbalance(-40.0);
        assertTrue(FinanceService.openFxPosition(engine, pid, "FxTrader",
                com.leif.mcstockmarket.core.FxPair.DIA_CR, false, 5, 2, cfg).success());
        engine.getFxPool(com.leif.mcstockmarket.core.FxPair.DIA_CR).setImbalance(250.0);
        assertTrue(FinanceService.processFxLiquidations(engine, java.util.Set.of(), cfg).isEmpty(),
                "Offline player FX contract must NOT liquidate");
        assertEquals(1, FinanceService.processFxLiquidations(engine, java.util.Set.of(pid), cfg).size(),
                "Online player FX contract should liquidate at >= 85% margin loss");
        assertTrue(acc.getFxPositions().isEmpty());
    }
}
