package com.leif.mcstockmarket.core;

import com.leif.mcstockmarket.ModConfig;

public class EngineConfig {
    public double startingCr = 200.0;
    public String adaptiveMode = "AUTO";
    public int realtimeTickTicks = 40;    // 2 seconds live price & active-candle streaming
    public int candlePeriodTicks = 300;   // 15 seconds per closed OHLC K-line candle
    public int settlementTicks = 300;     // Alias aligned with candlePeriodTicks
    public int earningsPeriodDays = 7;

    public double normalLimitPct = 0.12;
    public double stLimitPct = 0.06;
    public double buyTaxRate = 0.003;
    public double sellTaxRate = 0.008;
    public int lockPeriods = 0;
    public boolean enableStBankruptcy = true;
    public int maxLeverage = 5;
    public double circuitBreakerStockDrop = -0.10;
    public int circuitBreakerStockCount = 3;
    public double circuitBreakerEtfDrop = -0.075;
    public int circuitBreakerPausePeriods = 3;

    public boolean enableNetheriteFx = true;
    public double emrBaseRate = 10.0;
    public double diaBaseRate = 100.0;
    public double netBaseRate = 800.0;
    public int emrDailySoftCap = 128;
    public int diaDailySoftCap = 32;
    public int netDailySoftCap = 8;

    public double baseLoanLimit = 1000.0;
    public int loanTermDays = 7;
    public double loanDailyRate = 0.02;
    public double loanOverdueRate = 0.05;
    public boolean loanCompoundInterest = false;
    public boolean liquidateStocksFirst = true;
    public boolean liquidateArmorAndOffhand = true;
    public boolean enableDebtCollectors = true;
    public boolean enableMajorShareholderBuffs = true;
    public boolean enableNightMarketClose = true;
    public boolean enableExperimentalShowcase = true;

    // v2.0.0 Strict AND Two-Tier Shareholder Thresholds (anti-penny-stock cheese)
    public int majorMinShares = 100;
    public double majorMinValueCr = 15_000.0;
    public int boardDirectorMinShares = 300;
    public double boardDirectorMinValueCr = 50_000.0;

    // Transient per-action relic modifiers (v1.7.0): 0.70 with Golden Abacus, 0.50 with Hedging Talisman
    public double relicFeeMultiplier = 1.0;
    public double relicSecPenaltyMultiplier = 1.0;

    public double getBaseRate(FxPair pair) {
        return switch (pair) {
            case EMR_CR -> emrBaseRate;
            case DIA_CR -> diaBaseRate;
            case NET_CR -> netBaseRate;
        };
    }

    public int getDailySoftCap(FxPair pair) {
        return switch (pair) {
            case EMR_CR -> emrDailySoftCap;
            case DIA_CR -> diaDailySoftCap;
            case NET_CR -> netDailySoftCap;
        };
    }

    public boolean isPairEnabled(FxPair pair) {
        return pair != FxPair.NET_CR || enableNetheriteFx;
    }

    public static EngineConfig defaults() {
        return new EngineConfig();
    }

    public static EngineConfig fromModConfig() {
        EngineConfig cfg = new EngineConfig();
        try {
            cfg.startingCr = ModConfig.STARTING_CR.get();
            cfg.adaptiveMode = ModConfig.ADAPTIVE_MODE.get();
            cfg.realtimeTickTicks = ModConfig.REALTIME_TICK_TICKS.get();
            cfg.candlePeriodTicks = ModConfig.CANDLE_PERIOD_TICKS.get();
            cfg.settlementTicks = cfg.candlePeriodTicks;
            cfg.earningsPeriodDays = ModConfig.EARNINGS_PERIOD_DAYS.get();

            cfg.normalLimitPct = ModConfig.NORMAL_LIMIT_PCT.get();
            cfg.stLimitPct = ModConfig.ST_LIMIT_PCT.get();
            cfg.buyTaxRate = ModConfig.BUY_TAX_RATE.get();
            cfg.sellTaxRate = ModConfig.SELL_TAX_RATE.get();
            cfg.lockPeriods = ModConfig.LOCK_PERIODS.get();
            cfg.enableStBankruptcy = ModConfig.ENABLE_ST_BANKRUPTCY.get();
            cfg.maxLeverage = ModConfig.MAX_LEVERAGE.get();
            cfg.circuitBreakerStockDrop = ModConfig.CIRCUIT_BREAKER_STOCK_DROP.get();
            cfg.circuitBreakerStockCount = ModConfig.CIRCUIT_BREAKER_STOCK_COUNT.get();
            cfg.circuitBreakerEtfDrop = ModConfig.CIRCUIT_BREAKER_ETF_DROP.get();
            cfg.circuitBreakerPausePeriods = ModConfig.CIRCUIT_BREAKER_PAUSE_PERIODS.get();

            cfg.enableNetheriteFx = ModConfig.ENABLE_NETHERITE_FX.get();
            cfg.emrBaseRate = ModConfig.EMR_BASE_RATE.get();
            cfg.diaBaseRate = ModConfig.DIA_BASE_RATE.get();
            cfg.netBaseRate = ModConfig.NET_BASE_RATE.get();
            cfg.emrDailySoftCap = ModConfig.EMR_DAILY_SOFT_CAP.get();
            cfg.diaDailySoftCap = ModConfig.DIA_DAILY_SOFT_CAP.get();
            cfg.netDailySoftCap = ModConfig.NET_DAILY_SOFT_CAP.get();

            cfg.baseLoanLimit = ModConfig.BASE_LOAN_LIMIT.get();
            cfg.loanTermDays = ModConfig.LOAN_TERM_DAYS.get();
            cfg.loanDailyRate = ModConfig.LOAN_DAILY_RATE.get();
            cfg.loanOverdueRate = ModConfig.LOAN_OVERDUE_RATE.get();
            cfg.loanCompoundInterest = ModConfig.LOAN_COMPOUND_INTEREST.get();
            cfg.liquidateStocksFirst = ModConfig.LIQUIDATE_STOCKS_FIRST.get();
            cfg.liquidateArmorAndOffhand = ModConfig.LIQUIDATE_ARMOR_AND_OFFHAND.get();
            cfg.enableDebtCollectors = ModConfig.ENABLE_DEBT_COLLECTORS.get();
            cfg.enableMajorShareholderBuffs = ModConfig.ENABLE_MAJOR_SHAREHOLDER_BUFFS.get();
            cfg.enableNightMarketClose = ModConfig.ENABLE_NIGHT_MARKET_CLOSE.get();
            cfg.enableExperimentalShowcase = ModConfig.ENABLE_EXPERIMENTAL_SHOWCASE.get();
            cfg.majorMinShares = ModConfig.MAJOR_MIN_SHARES.get();
            cfg.majorMinValueCr = ModConfig.MAJOR_MIN_VALUE_CR.get();
            cfg.boardDirectorMinShares = ModConfig.BOARD_DIRECTOR_MIN_SHARES.get();
            cfg.boardDirectorMinValueCr = ModConfig.BOARD_DIRECTOR_MIN_VALUE_CR.get();
        } catch (IllegalStateException ignored) {
            // Config not yet loaded (e.g. headless unit tests); fall back to defaults.
        }
        return cfg;
    }
}
