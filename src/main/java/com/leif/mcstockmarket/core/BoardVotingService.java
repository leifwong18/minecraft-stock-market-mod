package com.leif.mcstockmarket.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * Pure-Java Board of Directors Shareholder Meeting & Voting Service (v2.0.0):
 * - Eligible voters: Tier 2 Board Directors (>= 300 unlocked shares AND >= 50,000 CR market value, no overdue loan).
 * - Generates up to 2 pending proposals every 2 trading days at market close for stocks with at least 1 Board Director.
 * - Single-player: resolves immediately upon the sole director's vote!
 * - Multiplayer: tallies share-weighted votes once all directors have voted or when the 1-day voting window expires.
 */
public final class BoardVotingService {
    public static final int MAX_PENDING_PROPOSALS = 2;
    public static final int PROPOSAL_INTERVAL_DAYS = 2;

    private BoardVotingService() {}

    public record ResolutionOutcome(
            StockId stockId,
            BoardProposal.Kind kind,
            boolean optionA,
            boolean mergerSucceeded,
            double totalSpecialDividendPaid,
            String summaryKey,
            Object[] summaryArgs
    ) {}

    public static List<PlayerAccount> findBoardDirectors(MarketEngine engine, StockId stockId, EngineConfig cfg) {
        List<PlayerAccount> dirs = new ArrayList<>();
        double price = engine.getStock(stockId).getPrice();
        long tick = engine.getMarketTick();
        for (PlayerAccount acc : engine.getAccounts().values()) {
            if (acc.isBoardDirector(stockId, price, tick, cfg)) {
                dirs.add(acc);
            }
        }
        return dirs;
    }

    /**
     * Generates new board proposals at trading day close if interval elapsed and eligible Board Directors exist.
     */
    public static List<BoardProposal> maybeGenerateProposals(MarketEngine engine, long tradingDay, EngineConfig cfg) {
        List<BoardProposal> created = new ArrayList<>();
        if (tradingDay - engine.getLastBoardProposalDay() < PROPOSAL_INTERVAL_DAYS) {
            return created;
        }
        List<BoardProposal> active = engine.getActiveProposals();
        if (active.size() >= MAX_PENDING_PROPOSALS) {
            return created;
        }

        List<StockId> eligible = new ArrayList<>();
        for (StockId id : StockId.individualStocks()) {
            boolean alreadyOpen = active.stream().anyMatch(p -> !p.isResolved() && p.getStockId() == id);
            if (alreadyOpen) continue;
            if (!findBoardDirectors(engine, id, cfg).isEmpty()) {
                eligible.add(id);
            }
        }
        if (eligible.isEmpty()) {
            return created;
        }

        Random rng = engine.getRandom();
        Collections.shuffle(eligible, rng);
        int slots = Math.min(MAX_PENDING_PROPOSALS - active.size(), eligible.size());
        for (int i = 0; i < slots; i++) {
            StockId id = eligible.get(i);
            StockState st = engine.getStock(id);
            BoardProposal.Kind kind;
            if (st.isStStatus() || st.getPrice() < 60.0) {
                kind = BoardProposal.Kind.CRISIS_RESCUE;
            } else {
                BoardProposal.Kind[] normal = {
                        BoardProposal.Kind.DIVIDEND_VS_RD,
                        BoardProposal.Kind.BUYBACK_VS_EQUITY,
                        BoardProposal.Kind.DEFENSE_VS_MERGER
                };
                kind = normal[rng.nextInt(normal.length)];
            }
            BoardProposal p = new BoardProposal(UUID.randomUUID(), id, kind, tradingDay, tradingDay + 1L);
            active.add(p);
            created.add(p);
        }
        if (!created.isEmpty()) {
            engine.setLastBoardProposalDay(tradingDay);
        }
        return created;
    }

    /**
     * Forces creation of a board proposal for a specific stock (admin/testing helper).
     */
    public static BoardProposal forceCreateProposal(MarketEngine engine, StockId stockId, BoardProposal.Kind kind) {
        if (stockId == null || stockId.isIndexFund()) stockId = StockId.DSM;
        if (kind == null) kind = BoardProposal.Kind.DIVIDEND_VS_RD;
        long day = engine.getTradingDayCount();
        StockId finalId = stockId;
        engine.getActiveProposals().removeIf(p -> p.getStockId() == finalId && !p.isResolved());
        BoardProposal p = new BoardProposal(UUID.randomUUID(), finalId, kind, day, day + 1L);
        engine.getActiveProposals().add(0, p);
        while (engine.getActiveProposals().size() > MAX_PENDING_PROPOSALS) {
            engine.getActiveProposals().remove(engine.getActiveProposals().size() - 1);
        }
        return p;
    }

    public record VoteOutcome(boolean success, String msgKey, Object[] msgArgs, ResolutionOutcome resolution) {}

    public static VoteOutcome castVote(MarketEngine engine, UUID playerId, String playerName,
                                       UUID proposalId, boolean optionA, EngineConfig cfg) {
        BoardProposal target = null;
        for (BoardProposal p : engine.getActiveProposals()) {
            if (p.getProposalId().equals(proposalId) && !p.isResolved()) {
                target = p;
                break;
            }
        }
        if (target == null) {
            return new VoteOutcome(false, "msg.mc_stock_market.board.not_found", new Object[0], null);
        }
        PlayerAccount acc = engine.getOrCreateAccount(playerId, playerName, cfg);
        double price = engine.getStock(target.getStockId()).getPrice();
        if (!acc.isBoardDirector(target.getStockId(), price, engine.getMarketTick(), cfg)) {
            return new VoteOutcome(false, "msg.mc_stock_market.board.not_director",
                    new Object[]{target.getStockId().getCode(), cfg.boardDirectorMinShares, String.format("%.0f", cfg.boardDirectorMinValueCr)}, null);
        }

        int shares = Math.max(1, acc.getUnlockedShares(target.getStockId(), engine.getMarketTick()));
        target.castVote(playerId, optionA, shares);

        List<PlayerAccount> allDirectors = findBoardDirectors(engine, target.getStockId(), cfg);
        boolean allVoted = true;
        for (PlayerAccount d : allDirectors) {
            if (!target.hasVoted(d.getPlayerId())) {
                allVoted = false;
                break;
            }
        }
        if (allVoted || allDirectors.size() <= 1) {
            ResolutionOutcome res = resolveProposal(engine, target, cfg);
            engine.getActiveProposals().remove(target);
            return new VoteOutcome(true, "msg.mc_stock_market.board.voted_resolved",
                    new Object[]{target.getStockId().getCode(), optionA ? "A" : "B"}, res);
        }
        return new VoteOutcome(true, "msg.mc_stock_market.board.voted_pending",
                new Object[]{target.getStockId().getCode(), optionA ? "A" : "B", shares}, null);
    }

    public static List<ResolutionOutcome> resolveExpiredProposals(MarketEngine engine, long currentTradingDay, EngineConfig cfg) {
        List<ResolutionOutcome> out = new ArrayList<>();
        Iterator<BoardProposal> it = engine.getActiveProposals().iterator();
        while (it.hasNext()) {
            BoardProposal p = it.next();
            if (p.isResolved()) {
                it.remove();
                continue;
            }
            if (currentTradingDay >= p.getExpiresTradingDay()) {
                out.add(resolveProposal(engine, p, cfg));
                it.remove();
            }
        }
        return out;
    }

    private static ResolutionOutcome resolveProposal(MarketEngine engine, BoardProposal p, EngineConfig cfg) {
        int aWeight = p.getOptionAWeight();
        int bWeight = p.getOptionBWeight();
        boolean chooseA = (aWeight == 0 && bWeight == 0)
                ? engine.getRandom().nextBoolean()
                : (aWeight >= bWeight);

        p.setResolved(true);
        p.setChosenOptionA(chooseA);

        StockId id = p.getStockId();
        StockState st = engine.getStock(id);
        Random rng = engine.getRandom();
        double totalDiv = 0.0;
        boolean mergerOk = false;
        String key;

        switch (p.getKind()) {
            case DIVIDEND_VS_RD -> {
                if (chooseA) {
                    // Option A: 2.5% special cash dividend to all shareholders, cash outflow sentiment -22
                    double price = st.getPrice();
                    for (PlayerAccount acc : engine.getAccounts().values()) {
                        int sh = acc.getTotalShares(id);
                        if (sh <= 0) continue;
                        double div = Math.round(sh * price * 0.025 * 100.0) / 100.0;
                        if (div > 0.01) {
                            acc.addBalance(div);
                            acc.addRealizedPnl(div);
                            acc.addDividendsEarned(div);
                            acc.addTradeRecord(new TradeRecord(engine.getMarketTick(), "SPEC_DIV", id.getCode(), sh, price, div, div));
                            acc.addOfflineSummary(String.format("[BOARD DIV] %s +%.2f CR", id.getCode(), div));
                            totalDiv += div;
                        }
                    }
                    engine.injectSystemSentiment(id, -22.0, true);
                    key = "news.mc_stock_market.board.res_div_a";
                } else {
                    // Option B: Aggressive R&D expansion (+28 sentiment + +25 weekly earnings boost!)
                    engine.injectSystemSentiment(id, +28.0, true);
                    st.addWeeklyEventScore(25.0);
                    key = "news.mc_stock_market.board.res_div_b";
                }
            }
            case BUYBACK_VS_EQUITY -> {
                if (chooseA) {
                    // Option A: Stock buyback support (+30 sentiment + 1-day 0.75x downside buffer)
                    engine.injectSystemSentiment(id, +30.0, true);
                    st.setBuybackBufferDays(Math.max(st.getBuybackBufferDays(), 1));
                    key = "news.mc_stock_market.board.res_buyback_a";
                } else {
                    // Option B: Equity expansion (-20 dilution, resets ST streak, +4% long-term valuation center)
                    engine.injectSystemSentiment(id, -20.0, true);
                    st.setBelowStThresholdCycles(0);
                    st.addValuationBoostPct(0.04);
                    key = "news.mc_stock_market.board.res_buyback_b";
                }
            }
            case DEFENSE_VS_MERGER -> {
                if (chooseA) {
                    // Option A: 2-day Defensive Cashflow Shield (halves negative shocks & cuts volatility)
                    st.setBoardDefenseDays(Math.max(st.getBoardDefenseDays(), 2));
                    key = "news.mc_stock_market.board.res_def_a";
                } else {
                    // Option B: High-stakes M&A Gamble (55% +52 surge / 45% -46 bust)
                    mergerOk = rng.nextDouble() < 0.55;
                    engine.injectSystemSentiment(id, mergerOk ? +52.0 : -46.0, true);
                    key = mergerOk ? "news.mc_stock_market.board.res_def_b_win" : "news.mc_stock_market.board.res_def_b_fail";
                }
            }
            case CRISIS_RESCUE -> {
                if (chooseA) {
                    // Option A: Cost-cutting shell defense
                    st.setBelowBankruptcyThresholdCycles(0);
                    engine.injectSystemSentiment(id, +18.0, true);
                    key = "news.mc_stock_market.board.res_crisis_a";
                } else {
                    // Option B: Leveraged turnaround gamble (45% +60 / 55% -38)
                    mergerOk = rng.nextDouble() < 0.45;
                    engine.injectSystemSentiment(id, mergerOk ? +60.0 : -38.0, true);
                    key = mergerOk ? "news.mc_stock_market.board.res_crisis_b_win" : "news.mc_stock_market.board.res_crisis_b_fail";
                }
            }
            default -> key = "news.mc_stock_market.board.res_div_a";
        }

        return new ResolutionOutcome(id, p.getKind(), chooseA, mergerOk, totalDiv, key,
                new Object[]{id.getCode(), String.format("%.1f", totalDiv)});
    }
}
