package com.leif.mcstockmarket;

import com.leif.mcstockmarket.core.EarningsService;
import com.leif.mcstockmarket.core.EngineConfig;
import com.leif.mcstockmarket.core.FinanceService;
import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.PlayerAccount;
import com.leif.mcstockmarket.core.StockId;
import com.leif.mcstockmarket.core.TraderRank;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class EarningsAndCertificateTest {

    @Test
    void weeklyEarningsGapFormulaAndRollingExpectation() {
        MarketEngine engine = new MarketEngine(new Random(55L));

        // DSM has huge positive weekly event score (+200 vs 0 expected) -> should gap up clamped at <= +12%
        engine.getStock(StockId.DSM).setWeeklyEventScore(200.0);
        // IGS has huge negative weekly event score (-200 vs 0 expected) -> should gap down clamped at >= -12%
        engine.getStock(StockId.IGS).setWeeklyEventScore(-200.0);

        List<EarningsService.EarningsReport> reports = EarningsService.settleEarningsSeason(engine);
        assertEquals(6, reports.size());

        EarningsService.EarningsReport dsm = reports.stream().filter(r -> r.stockId() == StockId.DSM).findFirst().orElseThrow();
        EarningsService.EarningsReport igs = reports.stream().filter(r -> r.stockId() == StockId.IGS).findFirst().orElseThrow();

        // 0.08 * (200 - 0) / 50 = +0.32 -> clamped to +0.12
        assertEquals(0.12, dsm.gapPct(), 1e-6);
        assertEquals(112.0, dsm.newPrice(), 1e-6);
        assertTrue(dsm.isBeat());

        assertEquals(-0.12, igs.gapPct(), 1e-6);
        assertEquals(88.0, igs.newPrice(), 1e-6);
        assertTrue(igs.isMiss());

        // Weekly score resets to 0 and history pushed for 4-week rolling expected value
        assertEquals(0.0, engine.getStock(StockId.DSM).getWeeklyEventScore(), 1e-6);
        assertEquals(200.0, engine.getStock(StockId.DSM).getExpectedWeeklyScore(), 1e-6);
    }

    @Test
    void stockCertificateWithdrawWorksInstantlyUnderT0AndTransfersToAnotherPlayer() {
        MarketEngine engine = new MarketEngine(new Random(77L));
        EngineConfig cfg = EngineConfig.defaults();
        UUID alice = UUID.randomUUID();
        UUID bob = UUID.randomUUID();
        engine.getOrCreateAccount(alice, "Alice", cfg).addBalance(2000.0);
        engine.getOrCreateAccount(bob, "Bob", cfg);

        assertTrue(engine.buySpot(alice, "Alice", StockId.BKC, 10, cfg).success());

        // T+0 default (lockPeriods = 0): can mint physical certificate immediately!
        FinanceService.ActionResult minted = EarningsService.withdrawSharesForCertificate(
                engine, alice, "Alice", StockId.BKC, 5, cfg);
        assertTrue(minted.success());
        assertEquals(5, engine.getAccounts().get(alice).getTotalShares(StockId.BKC));

        // Bob redeems Alice's physical certificate
        FinanceService.ActionResult redeemed = EarningsService.redeemCertificate(
                engine, bob, "Bob", StockId.BKC, 5, cfg);
        assertTrue(redeemed.success());
        assertEquals(5, engine.getAccounts().get(bob).getTotalShares(StockId.BKC));
    }

    @Test
    void traderRankProgressionUnlocksLeverageOrdersAndMovingAverages() {
        assertEquals(TraderRank.LEEK, TraderRank.forNetProfit(0.0));
        assertEquals(TraderRank.SHORT_TERM, TraderRank.forNetProfit(5_000.0));
        assertEquals(TraderRank.WOLF, TraderRank.forNetProfit(25_000.0));
        assertEquals(TraderRank.WHALE, TraderRank.forNetProfit(100_000.0));
        assertEquals(TraderRank.BUFFETT, TraderRank.forNetProfit(500_000.0));

        assertFalse(TraderRank.SHORT_TERM.isUnlockMa5());
        assertTrue(TraderRank.WOLF.isUnlockMa5());
        assertFalse(TraderRank.WOLF.isUnlockMa10());
        assertTrue(TraderRank.WHALE.isUnlockMa10());
        assertEquals(0.5, TraderRank.BUFFETT.getSellTaxMultiplier(), 1e-6);
        assertEquals(100_000.0, TraderRank.BUFFETT.getLoanLimit(), 1e-6);
    }
}
