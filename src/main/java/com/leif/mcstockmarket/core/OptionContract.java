package com.leif.mcstockmarket.core;

import java.util.UUID;

/**
 * Pure-Java Short-Term Option Contract (v2.0.0):
 * - Binary CALL / PUT option aligned to real Minecraft trading days
 * - Strict max-loss cap (premium only): NEVER margin-liquidates, NEVER creates debt or spawns debt collectors!
 * - Two tenors:
 *   * INTRADAY: settles at today's 19:00 market close
 *   * THREE_DAY: settles at market close 3 trading days later
 * - Three risk/reward tiers:
 *   * CONSERVATIVE (+-3%): 2.0x intraday / 1.8x 3-day
 *   * AGGRESSIVE   (+-6%): 3.3x intraday / 2.8x 3-day
 *   * MOONSHOT     (+-10%): 5.2x intraday / 4.2x 3-day
 */
public class OptionContract {
    public enum Direction {
        CALL, PUT
    }

    public enum Tenor {
        INTRADAY(0, "intraday"),
        THREE_DAY(3, "three_day");

        private final int addDays;
        private final String code;

        Tenor(int addDays, String code) {
            this.addDays = addDays;
            this.code = code;
        }

        public int getAddDays() { return addDays; }
        public String getCode() { return code; }

        public static Tenor fromCode(String s) {
            if (s != null && (s.equalsIgnoreCase("THREE_DAY") || s.equalsIgnoreCase("three_day") || s.equals("3"))) {
                return THREE_DAY;
            }
            return INTRADAY;
        }
    }

    public enum Tier {
        CONSERVATIVE(0.03, 2.0, 1.8, "conservative"),
        AGGRESSIVE(0.06, 3.3, 2.8, "aggressive"),
        MOONSHOT(0.10, 5.2, 4.2, "moonshot");

        private final double targetPct;
        private final double intradayMultiplier;
        private final double threeDayMultiplier;
        private final String code;

        Tier(double targetPct, double intradayMultiplier, double threeDayMultiplier, String code) {
            this.targetPct = targetPct;
            this.intradayMultiplier = intradayMultiplier;
            this.threeDayMultiplier = threeDayMultiplier;
            this.code = code;
        }

        public double getTargetPct() { return targetPct; }
        public String getCode() { return code; }

        public double multiplierFor(Tenor tenor) {
            return tenor == Tenor.THREE_DAY ? threeDayMultiplier : intradayMultiplier;
        }

        public static Tier fromCode(String s) {
            if (s != null) {
                for (Tier t : values()) {
                    if (t.name().equalsIgnoreCase(s) || t.code.equalsIgnoreCase(s)) return t;
                }
            }
            return CONSERVATIVE;
        }
    }

    public static final int MAX_ACTIVE_PER_PLAYER = 5;
    public static final double MIN_PREMIUM = 20.0;
    public static final double MAX_PREMIUM = 2000.0;
    public static final double OPTION_FEE_RATE = 0.015;

    private final UUID contractId;
    private final StockId stockId;
    private final Direction direction;
    private final Tier tier;
    private final Tenor tenor;
    private final double entryPrice;
    private final double strikePrice;
    private final double premiumCr;
    private final double payoutMultiplier;
    private final long openedDay;
    private final long expiryTradingDay;

    public OptionContract(UUID contractId, StockId stockId, Direction direction, Tier tier, Tenor tenor,
                          double entryPrice, double strikePrice, double premiumCr, double payoutMultiplier,
                          long openedDay, long expiryTradingDay) {
        this.contractId = contractId;
        this.stockId = stockId;
        this.direction = direction;
        this.tier = tier;
        this.tenor = tenor;
        this.entryPrice = entryPrice;
        this.strikePrice = strikePrice;
        this.premiumCr = premiumCr;
        this.payoutMultiplier = payoutMultiplier;
        this.openedDay = openedDay;
        this.expiryTradingDay = expiryTradingDay;
    }

    public UUID getContractId() { return contractId; }
    public StockId getStockId() { return stockId; }
    public Direction getDirection() { return direction; }
    public Tier getTier() { return tier; }
    public Tenor getTenor() { return tenor; }
    public double getEntryPrice() { return entryPrice; }
    public double getStrikePrice() { return strikePrice; }
    public double getPremiumCr() { return premiumCr; }
    public double getPayoutMultiplier() { return payoutMultiplier; }
    public long getOpenedDay() { return openedDay; }
    public long getExpiryTradingDay() { return expiryTradingDay; }

    public double getPotentialPayoutCr() {
        return Math.round(premiumCr * payoutMultiplier * 100.0) / 100.0;
    }

    public boolean isInTheMoney(double currentPrice) {
        return direction == Direction.CALL
                ? (currentPrice + 1e-6 >= strikePrice)
                : (currentPrice - 1e-6 <= strikePrice);
    }

    public boolean isExpiredAtClose(long closingTradingDay) {
        return closingTradingDay >= expiryTradingDay;
    }
}
