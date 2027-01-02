package com.leif.mcstockmarket.core;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Pure-Java Board of Directors Shareholder Meeting Proposal (v2.0.0):
 * - Triggered every 2 trading days at market close for individual stocks that have at least one Board Director
 *   (>= 300 shares AND >= 50,000 CR market value, configurable in ModConfig).
 * - Four distinct binary strategic dilemmas (Option A vs Option B) with real trade-offs.
 * - Single-player resolves immediately upon director vote; multiplayer tallies share-weighted votes.
 */
public class BoardProposal {
    public enum Kind {
        DIVIDEND_VS_RD("dividend_rd"),
        BUYBACK_VS_EQUITY("buyback_equity"),
        DEFENSE_VS_MERGER("defense_merger"),
        CRISIS_RESCUE("crisis_rescue");

        private final String code;

        Kind(String code) {
            this.code = code;
        }

        public String getCode() { return code; }

        public static Kind fromCode(String s) {
            if (s != null) {
                for (Kind k : values()) {
                    if (k.name().equalsIgnoreCase(s) || k.code.equalsIgnoreCase(s)) return k;
                }
            }
            return DIVIDEND_VS_RD;
        }
    }

    private final UUID proposalId;
    private final StockId stockId;
    private final Kind kind;
    private final long createdTradingDay;
    private final long expiresTradingDay;
    // playerId -> true (Option A) / false (Option B)
    private final Map<UUID, Boolean> votes = new HashMap<>();
    // playerId -> voting share weight recorded at vote time
    private final Map<UUID, Integer> voteWeights = new HashMap<>();
    private boolean resolved;
    private boolean chosenOptionA;

    public BoardProposal(UUID proposalId, StockId stockId, Kind kind,
                         long createdTradingDay, long expiresTradingDay) {
        this.proposalId = proposalId;
        this.stockId = stockId;
        this.kind = kind;
        this.createdTradingDay = createdTradingDay;
        this.expiresTradingDay = expiresTradingDay;
    }

    public UUID getProposalId() { return proposalId; }
    public StockId getStockId() { return stockId; }
    public Kind getKind() { return kind; }
    public long getCreatedTradingDay() { return createdTradingDay; }
    public long getExpiresTradingDay() { return expiresTradingDay; }
    public Map<UUID, Boolean> getVotes() { return votes; }
    public Map<UUID, Integer> getVoteWeights() { return voteWeights; }
    public boolean isResolved() { return resolved; }
    public void setResolved(boolean resolved) { this.resolved = resolved; }
    public boolean isChosenOptionA() { return chosenOptionA; }
    public void setChosenOptionA(boolean chosenOptionA) { this.chosenOptionA = chosenOptionA; }

    public void castVote(UUID playerId, boolean optionA, int shareWeight) {
        votes.put(playerId, optionA);
        voteWeights.put(playerId, Math.max(1, shareWeight));
    }

    public boolean hasVoted(UUID playerId) {
        return votes.containsKey(playerId);
    }

    public int getOptionAWeight() {
        int sum = 0;
        for (Map.Entry<UUID, Boolean> e : votes.entrySet()) {
            if (Boolean.TRUE.equals(e.getValue())) {
                sum += voteWeights.getOrDefault(e.getKey(), 1);
            }
        }
        return sum;
    }

    public int getOptionBWeight() {
        int sum = 0;
        for (Map.Entry<UUID, Boolean> e : votes.entrySet()) {
            if (Boolean.FALSE.equals(e.getValue())) {
                sum += voteWeights.getOrDefault(e.getKey(), 1);
            }
        }
        return sum;
    }
}
