package com.leif.mcstockmarket;

import com.leif.mcstockmarket.core.BoardProposal;
import com.leif.mcstockmarket.core.BoardVotingService;
import com.leif.mcstockmarket.core.EngineConfig;
import com.leif.mcstockmarket.core.FinanceService;
import com.leif.mcstockmarket.core.FxPair;
import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.OptionContract;
import com.leif.mcstockmarket.core.OptionService;
import com.leif.mcstockmarket.core.PlayerAccount;
import com.leif.mcstockmarket.core.StockId;
import com.leif.mcstockmarket.core.StockRedstoneSignalMath;
import com.leif.mcstockmarket.core.VendingMarketService;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive unit test suite for MC Stock Market v2.0.0.
 */
class V200FeaturesTest {

    @Test
    void dailyKlineNightClosureAndOpeningGap() {
        EngineConfig cfg = EngineConfig.defaults();
        MarketEngine engine = new MarketEngine(new Random(2001L));
        UUID pid = UUID.randomUUID();
        engine.getOrCreateAccount(pid, "Trader", cfg).setBalance(10_000.0);

        // Open day 1
        engine.openTradingDay(cfg);
        assertTrue(engine.isMarketOpen());
        int candlesBefore = engine.getStock(StockId.DSM).getHistory().size();

        // Intraday ticks update current daily candle without adding extra candles
        engine.stepIntradayTick(cfg);
        engine.stepIntradayTick(cfg);
        assertEquals(candlesBefore, engine.getStock(StockId.DSM).getHistory().size(),
                "Intraday ticks should update today's live candle instead of creating extra candles");

        // Close day 1 -> enters night closure
        engine.closeTradingDay(cfg);
        assertFalse(engine.isMarketOpen());
        assertTrue(engine.isTradingHaltedForNight(cfg));

        // Night closure blocks spot buy/sell, leveraged open, FX leveraged open, and option buy
        var spotRes = engine.buySpot(pid, "Trader", StockId.DSM, 1, cfg);
        assertFalse(spotRes.success());
        assertEquals("msg.mc_stock_market.market_closed_night", spotRes.messageKey());

        var levRes = FinanceService.openLeveragedPosition(engine, pid, "Trader", StockId.DSM, false, 5, 2, cfg);
        assertFalse(levRes.success());
        assertEquals("msg.mc_stock_market.market_closed_night", levRes.key());

        var fxLevRes = FinanceService.openFxPosition(engine, pid, "Trader", FxPair.EMR_CR, false, 2, 2, cfg);
        assertFalse(fxLevRes.success());
        assertEquals("msg.mc_stock_market.market_closed_night", fxLevRes.key());

        var optRes = OptionService.buyOption(engine, pid, "Trader", StockId.DSM,
                OptionContract.Direction.CALL, OptionContract.Tier.CONSERVATIVE, OptionContract.Tenor.INTRADAY,
                100.0, cfg);
        assertFalse(optRes.success());
        assertEquals("msg.mc_stock_market.market_closed_night", optRes.key());

        // FX Spot deposit/withdraw stays open 24h even during night closure!
        var fxQuote = engine.executeFxDeposit(pid, "Trader", FxPair.EMR_CR, 5, 1, cfg);
        assertTrue(fxQuote.totalCr() > 0.0, "FX spot deposit must remain open 24h during night closure");

        // Overnight gameplay sentiment accumulates and triggers Opening Gap at dawn!
        double prevClose = engine.getStock(StockId.DSM).getPrice();
        engine.injectSystemSentiment(StockId.DSM, +45.0, false);
        assertTrue(engine.getStock(StockId.DSM).getOvernightSentiment() > 20.0);

        var openReport = engine.openTradingDay(cfg);
        assertTrue(engine.isMarketOpen());
        assertEquals(candlesBefore + 1, engine.getStock(StockId.DSM).getHistory().size(),
                "Opening a new trading day appends exactly one new daily candle");
        assertTrue(engine.getStock(StockId.DSM).getPrice() > prevClose,
                "Positive overnight sentiment should open higher with a morning gap");
        assertEquals(0.0, engine.getStock(StockId.DSM).getOvernightSentiment(), 1e-6);
        assertTrue(openReport.tradingDay() >= 2);
    }

    @Test
    void twoTierStrictAndShareholderGatesBlockPennyCheese() {
        EngineConfig cfg = EngineConfig.defaults();
        MarketEngine engine = new MarketEngine(new Random(2002L));
        UUID pid = UUID.randomUUID();
        PlayerAccount acc = engine.getOrCreateAccount(pid, "Whale", cfg);

        // 150 shares of a crashed 15 CR penny stock = 2,250 CR (< 15,000 CR) -> NOT Major Shareholder!
        acc.addShareLot(StockId.DSM, 150, 15.0, 0L);
        assertFalse(acc.isMajorShareholder(StockId.DSM, 15.0, 100L, cfg),
                "Penny stock with 150 shares worth only 2,250 CR must NOT qualify as Major Shareholder");

        // 50 shares at 400 CR = 20,000 CR (< 100 shares) -> NOT Major Shareholder!
        acc.addShareLot(StockId.IGS, 50, 400.0, 0L);
        assertFalse(acc.isMajorShareholder(StockId.IGS, 400.0, 100L, cfg),
                "50 shares worth 20,000 CR must NOT qualify without >= 100 shares");

        // 120 shares at 150 CR = 18,000 CR -> Tier 1 Major Shareholder, NOT yet Board Director
        acc.addShareLot(StockId.BKC, 120, 150.0, 0L);
        assertTrue(acc.isMajorShareholder(StockId.BKC, 150.0, 100L, cfg));
        assertFalse(acc.isBoardDirector(StockId.BKC, 150.0, 100L, cfg));

        // 350 shares at 160 CR = 56,000 CR -> Tier 2 Board Director (and Major Shareholder)
        acc.addShareLot(StockId.EEX, 350, 160.0, 0L);
        assertTrue(acc.isMajorShareholder(StockId.EEX, 160.0, 100L, cfg));
        assertTrue(acc.isBoardDirector(StockId.EEX, 160.0, 100L, cfg));
    }

    @Test
    void shortTermBinaryOptionsWinLossAndZeroDebt() {
        EngineConfig cfg = EngineConfig.defaults();
        MarketEngine engine = new MarketEngine(new Random(2003L));
        engine.openTradingDay(cfg);
        UUID pid = UUID.randomUUID();
        PlayerAccount acc = engine.getOrCreateAccount(pid, "OptionsPro", cfg);
        acc.setBalance(1000.0);
        engine.getStock(StockId.DSM).setPrice(100.0);

        // Last 50 seconds before close rejects intraday options
        engine.setCurrentWorldDayTime(MarketEngine.MARKET_CLOSE_TIME - 500L);
        var lateRes = OptionService.buyOption(engine, pid, "OptionsPro", StockId.DSM,
                OptionContract.Direction.CALL, OptionContract.Tier.CONSERVATIVE, OptionContract.Tenor.INTRADAY,
                100.0, cfg);
        assertFalse(lateRes.success());
        assertEquals("msg.mc_stock_market.option.too_close_to_close", lateRes.key());

        // Midday: buy CALL (+3% -> strike 103.0, 2.0x) and PUT (-3% -> strike 97.0, 2.0x)
        engine.setCurrentWorldDayTime(4000L);
        var callRes = OptionService.buyOption(engine, pid, "OptionsPro", StockId.DSM,
                OptionContract.Direction.CALL, OptionContract.Tier.CONSERVATIVE, OptionContract.Tenor.INTRADAY,
                200.0, cfg);
        assertTrue(callRes.success());

        var putRes = OptionService.buyOption(engine, pid, "OptionsPro", StockId.DSM,
                OptionContract.Direction.PUT, OptionContract.Tier.CONSERVATIVE, OptionContract.Tenor.INTRADAY,
                100.0, cfg);
        assertTrue(putRes.success());
        assertEquals(2, acc.getOptionContracts().size());
        double balAfterBuy = acc.getBalance();
        assertTrue(balAfterBuy < 700.0 && balAfterBuy > 690.0);

        // Price surges to 108.0 at close -> CALL wins (400 CR payout), PUT expires OTM (0 CR, no debt!)
        engine.getStock(StockId.DSM).setPrice(108.0);
        var settled = OptionService.settleExpiringOptions(engine, engine.getTradingDayCount());
        assertEquals(2, settled.size());
        assertEquals(0, acc.getOptionContracts().size());
        assertEquals(balAfterBuy + 400.0, acc.getBalance(), 0.05);
        assertEquals(0.0, acc.getLoan().getTotalDebt(), 1e-6, "Options must NEVER create debt");
    }

    @Test
    void boardMeetingSinglePlayerImmediateAndMultiplayerWeightedVote() {
        EngineConfig cfg = EngineConfig.defaults();
        MarketEngine engine = new MarketEngine(new Random(2004L));
        engine.openTradingDay(cfg);
        engine.getStock(StockId.DSM).setPrice(200.0);

        UUID p1 = UUID.randomUUID();
        PlayerAccount a1 = engine.getOrCreateAccount(p1, "Alice", cfg);
        a1.setBalance(1000.0);
        a1.addShareLot(StockId.DSM, 300, 200.0, 0L); // 60,000 CR -> Board Director

        // Convene proposal
        BoardProposal prop = BoardVotingService.forceCreateProposal(engine, StockId.DSM, BoardProposal.Kind.DIVIDEND_VS_RD);
        assertNotNull(prop);

        // Non-director cannot vote
        UUID pSmall = UUID.randomUUID();
        engine.getOrCreateAccount(pSmall, "SmallFry", cfg).addShareLot(StockId.DSM, 50, 200.0, 0L);
        var deny = BoardVotingService.castVote(engine, pSmall, "SmallFry", prop.getProposalId(), true, cfg);
        assertFalse(deny.success());
        assertEquals("msg.mc_stock_market.board.not_director", deny.msgKey());

        // Single-player (1 director) resolves immediately on director vote!
        var ok = BoardVotingService.castVote(engine, p1, "Alice", prop.getProposalId(), true, cfg);
        assertTrue(ok.success());
        assertNotNull(ok.resolution(), "Single-director vote should resolve immediately");
        assertTrue(prop.isResolved());
        assertTrue(ok.resolution().totalSpecialDividendPaid() > 0.0);

        // Multiplayer share-weighted tally: Bob (600 shares -> B) beats Alice (300 shares -> A)
        BoardProposal prop2 = BoardVotingService.forceCreateProposal(engine, StockId.DSM, BoardProposal.Kind.BUYBACK_VS_EQUITY);
        assertNotNull(prop2);
        UUID p2 = UUID.randomUUID();
        engine.getOrCreateAccount(p2, "Bob", cfg).addShareLot(StockId.DSM, 600, 200.0, 0L);

        var v1 = BoardVotingService.castVote(engine, p1, "Alice", prop2.getProposalId(), true, cfg);
        assertTrue(v1.success());
        assertNull(v1.resolution(), "First of 2 directors should stay pending");
        var v2 = BoardVotingService.castVote(engine, p2, "Bob", prop2.getProposalId(), false, cfg);
        assertTrue(v2.success());
        assertNotNull(v2.resolution(), "Once all directors vote, tally resolves immediately");
        assertEquals(300, prop2.getOptionAWeight());
        assertEquals(600, prop2.getOptionBWeight());
        assertFalse(v2.resolution().optionA(), "Heavier share weight (600 vs 300) must win multiplayer board vote");
    }

    @Test
    void stockRedstoneSensorFourModeMath() {
        assertEquals(15, StockRedstoneSignalMath.computePower(125.0, 0.0, true, false, false, "ABOVE", 120.0));
        assertEquals(0, StockRedstoneSignalMath.computePower(119.0, 0.0, true, false, false, "ABOVE", 120.0));
        assertEquals(15, StockRedstoneSignalMath.computePower(78.0, 0.0, true, false, false, "BELOW", 80.0));
        assertEquals(0, StockRedstoneSignalMath.computePower(85.0, 0.0, true, false, false, "BELOW", 80.0));

        assertEquals(0, StockRedstoneSignalMath.computePower(100.0, -0.15, true, false, false, "CHANGE_ANALOG", 0.0));
        assertEquals(8, StockRedstoneSignalMath.computePower(100.0, 0.0, true, false, false, "CHANGE_ANALOG", 0.0));
        assertEquals(15, StockRedstoneSignalMath.computePower(100.0, +0.15, true, false, false, "CHANGE_ANALOG", 0.0));

        assertEquals(0, StockRedstoneSignalMath.computePower(100.0, 0.0, true, false, false, "MARKET_STATUS", 0.0));
        assertEquals(5, StockRedstoneSignalMath.computePower(100.0, 0.0, false, false, false, "MARKET_STATUS", 0.0));
        assertEquals(10, StockRedstoneSignalMath.computePower(100.0, 0.0, true, false, true, "MARKET_STATUS", 0.0));
        assertEquals(15, StockRedstoneSignalMath.computePower(100.0, 0.0, true, true, true, "MARKET_STATUS", 0.0));
    }

    @Test
    void fullRegistryVendingBlacklistRotationRefundPenaltyAndDebtClawback() {
        // Dangerous / creative-only items MUST be blocked by blacklist
        assertTrue(VendingMarketService.isBlacklistedVanillaPath("command_block"));
        assertTrue(VendingMarketService.isBlacklistedVanillaPath("bedrock"));
        assertTrue(VendingMarketService.isBlacklistedVanillaPath("barrier"));
        assertTrue(VendingMarketService.isBlacklistedVanillaPath("zombie_spawn_egg"));
        assertTrue(VendingMarketService.isBlacklistedVanillaPath("debug_stick"));
        assertTrue(VendingMarketService.isBlacklistedVanillaPath("light"));

        // Safe survival items & curated unobtainables pass
        assertFalse(VendingMarketService.isBlacklistedVanillaPath("iron_ingot"));
        assertFalse(VendingMarketService.isBlacklistedVanillaPath("oak_planks"));
        assertFalse(VendingMarketService.isBlacklistedVanillaPath("budding_amethyst"));

        // Populate dynamic catalog via pure-Java classifier
        List<VendingMarketService.CatalogItem> dynSell = List.of(
                VendingMarketService.classifyVanillaItem("minecraft:oak_planks", 64, 0, true, false),
                VendingMarketService.classifyVanillaItem("minecraft:spruce_planks", 64, 0, true, false),
                VendingMarketService.classifyVanillaItem("minecraft:copper_bulb", 64, 0, true, false),
                VendingMarketService.classifyVanillaItem("minecraft:crafter", 64, 0, true, false),
                VendingMarketService.classifyVanillaItem("minecraft:wind_charge", 64, 1, false, false),
                VendingMarketService.classifyVanillaItem("minecraft:heavy_core", 1, 3, true, false)
        );
        VendingMarketService.registerDynamicRegistryCatalog(dynSell, dynSell.subList(0, 3));

        EngineConfig cfg = EngineConfig.defaults();
        MarketEngine engine = new MarketEngine(new Random(2005L));
        engine.openTradingDay(cfg);
        VendingMarketService vend = new VendingMarketService();
        vend.ensureDailyRotation(1L);

        assertEquals(VendingMarketService.DAILY_SELL_SLOTS, vend.getDailySellOffers().size(),
                "Daily vending should rotate 36 sell offers");
        assertEquals(VendingMarketService.DAILY_BUYBACK_SLOTS, vend.getDailyBuybackOffers().size(),
                "Daily vending should rotate 20 buyback offers");
        for (var o : vend.getDailySellOffers()) {
            assertFalse(o.getItemId().contains("command_block"));
            assertFalse(o.getItemId().contains("bedrock"));
            assertFalse(o.getItemId().contains("spawn_egg"));
        }

        // Anti-exploit online refund: 20% shipping cancellation fee (min 1 CR)
        UUID pid = UUID.randomUUID();
        PlayerAccount acc = engine.getOrCreateAccount(pid, "Shopper", cfg);
        acc.setBalance(5000.0);
        String offerId = vend.getDailySellOffers().get(0).getOfferId();
        var orderRes = vend.placeOnlineOrder(engine, pid, "Shopper", offerId, cfg);
        assertTrue(orderRes.success());
        double balAfterOrder = acc.getBalance();
        var ord = vend.getPlayerPendingOrders(pid).get(0);
        double paid = ord.getTotalPaidCr();

        var refundRes = vend.refundOnlineOrder(engine, pid, "Shopper", ord.getOrderId(), cfg);
        assertTrue(refundRes.success());
        assertTrue(acc.getBalance() < balAfterOrder + paid,
                "Online refund must deduct shipping cancellation penalty to prevent free sentiment spam");

        // Overdue debt clawback cancels pending online orders back to cash
        var order2 = vend.placeOnlineOrder(engine, pid, "Shopper", offerId, cfg);
        assertTrue(order2.success());
        assertEquals(1, vend.getPlayerPendingOrders(pid).size());
        double recovered = vend.forceCancelPlayerOrdersForDebt(pid);
        assertTrue(recovered > 0.0);
        assertTrue(vend.getPlayerPendingOrders(pid).isEmpty());
    }

    @Test
    void bankruptcySettlesProfitableShortPositions() {
        EngineConfig cfg = EngineConfig.defaults();
        MarketEngine engine = new MarketEngine(new Random(2006L));
        engine.openTradingDay(cfg);
        UUID pid = UUID.randomUUID();
        PlayerAccount acc = engine.getOrCreateAccount(pid, "ShortSeller", cfg);
        acc.setBalance(5000.0);
        engine.getStock(StockId.DSM).setPrice(100.0);

        // Open 2x SHORT on DSM at 100 CR
        var shortRes = FinanceService.openLeveragedPosition(engine, pid, "ShortSeller", StockId.DSM, true, 20, 2, cfg);
        assertTrue(shortRes.success());
        double balAfterOpen = acc.getBalance();

        // DSM collapses to ST bankruptcy threshold and closes trading day -> SHORT must be paid out with profit!
        var st = engine.getStock(StockId.DSM);
        st.setPrice(2.0);
        st.setStStatus(true);
        st.setBelowBankruptcyThresholdCycles(10);
        st.setSentiment(-500.0);
        engine.closeTradingDay(cfg);

        assertTrue(st.getPrice() > 20.0, "Bankrupt stock should relist at healthy base price");
        assertTrue(acc.getLeveragedPositions().isEmpty());
        assertTrue(acc.getBalance() > balAfterOpen + 1500.0,
                "Bankruptcy restructuring must pay out profitable SHORT contracts instead of deleting them!");
    }

    @Test
    void allClientScreensAreZeroBlurAndExperimentalPackageIsIsolated() throws Exception {
        Path clientDir = Path.of("src/main/java/com/leif/mcstockmarket/client");
        assertTrue(Files.isDirectory(clientDir));
        try (var stream = Files.list(clientDir)) {
            List<Path> screens = stream
                    .filter(p -> p.getFileName().toString().endsWith("Screen.java"))
                    .toList();
            assertTrue(screens.size() >= 10);
            for (Path p : screens) {
                for (String line : Files.readAllLines(p)) {
                    String trimmed = line.trim();
                    if (trimmed.startsWith("//") || trimmed.startsWith("*")) continue;
                    assertFalse(trimmed.contains("super.renderBackground"),
                            p.getFileName() + " must NOT call super.renderBackground (triggers MC 1.21.1 blur!)");
                }
            }
        }

        // Experimental showcase package deleted; Profit Curve Frame promoted to official block/ & client/ packages
        Path expDir = Path.of("src/main/java/com/leif/mcstockmarket/experimental/showcase");
        assertFalse(Files.exists(expDir), "Experimental showcase package should be removed in v2.1.0");
        assertTrue(Files.exists(Path.of("src/main/java/com/leif/mcstockmarket/block/ProfitCurveFrameBlock.java")));
        assertTrue(Files.exists(Path.of("src/main/java/com/leif/mcstockmarket/block/ProfitCurveFrameBlockEntity.java")));
        assertTrue(Files.exists(Path.of("src/main/java/com/leif/mcstockmarket/client/ProfitCurveFrameRenderer.java")));
    }

    @Test
    void intradayCandlesGrowPerDayAndYesterdaySnapshotStaysFrozenUntilClose() {
        EngineConfig cfg = EngineConfig.defaults();
        MarketEngine engine = new MarketEngine(new Random(2100L));
        engine.resetAll(cfg);

        // Fresh reset preserves pre-seeded multi-candle chart history (>= 24 bars, never 1 lonely bar!)
        assertTrue(engine.getStock(StockId.DSM).getRecentHistory(100).size() >= 24,
                "Fresh/reset market must have full multi-candle history, not a single bar");

        // Record frozen yesterday gainer/loser snapshot right after close/reset
        engine.openTradingDay(cfg);
        String frozenGainCode = engine.getYesterdayTopGainCode();
        double frozenGainPct = engine.getYesterdayTopGainPct();
        String frozenLossCode = engine.getYesterdayTopLossCode();
        double frozenLossPct = engine.getYesterdayTopLossPct();

        int candlesBefore = engine.getStock(StockId.DSM).getRecentHistory(100).size();
        // Simulate intraday ticks + sealing multiple intraday candles within the same trading day
        engine.getStock(StockId.DSM).addSentiment(18.0);
        engine.stepIntradayTick(cfg);
        engine.sealIntradayCandle(cfg);
        engine.getStock(StockId.DSM).addSentiment(-14.0);
        engine.stepIntradayTick(cfg);
        engine.sealIntradayCandle(cfg);

        assertEquals(candlesBefore + 2, engine.getStock(StockId.DSM).getRecentHistory(100).size(),
                "sealIntradayCandle must append multiple live candles within a single trading day");
        // Yesterday newspaper ranks must NOT drift during live intraday ticks!
        assertEquals(frozenGainCode, engine.getYesterdayTopGainCode());
        assertEquals(frozenGainPct, engine.getYesterdayTopGainPct(), 1e-9);
        assertEquals(frozenLossCode, engine.getYesterdayTopLossCode());
        assertEquals(frozenLossPct, engine.getYesterdayTopLossPct(), 1e-9);

        // Once trading day closes, yesterday snapshot refreshes cleanly
        engine.closeTradingDay(cfg);
        assertNotNull(engine.getYesterdayTopGainCode());
        assertNotNull(engine.getYesterdayTopLossCode());
    }
}
