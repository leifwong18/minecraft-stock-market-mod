package com.leif.mcstockmarket;

import net.neoforged.neoforge.common.ModConfigSpec;

public class ModConfig {
    public static final ModConfigSpec SPEC;

    // General & Economy
    public static final ModConfigSpec.DoubleValue STARTING_CR;
    public static final ModConfigSpec.ConfigValue<String> ADAPTIVE_MODE;
    public static final ModConfigSpec.IntValue REALTIME_TICK_TICKS;
    public static final ModConfigSpec.IntValue CANDLE_PERIOD_TICKS;
    public static final ModConfigSpec.IntValue SETTLEMENT_TICKS;
    public static final ModConfigSpec.IntValue EARNINGS_PERIOD_DAYS;
    public static final ModConfigSpec.ConfigValue<String> COLOR_SCHEME;

    // Trading & Risk
    public static final ModConfigSpec.DoubleValue NORMAL_LIMIT_PCT;
    public static final ModConfigSpec.DoubleValue ST_LIMIT_PCT;
    public static final ModConfigSpec.DoubleValue BUY_TAX_RATE;
    public static final ModConfigSpec.DoubleValue SELL_TAX_RATE;
    public static final ModConfigSpec.IntValue LOCK_PERIODS;
    public static final ModConfigSpec.BooleanValue ENABLE_ST_BANKRUPTCY;
    public static final ModConfigSpec.IntValue MAX_LEVERAGE;
    public static final ModConfigSpec.DoubleValue CIRCUIT_BREAKER_STOCK_DROP;
    public static final ModConfigSpec.IntValue CIRCUIT_BREAKER_STOCK_COUNT;
    public static final ModConfigSpec.DoubleValue CIRCUIT_BREAKER_ETF_DROP;
    public static final ModConfigSpec.IntValue CIRCUIT_BREAKER_PAUSE_PERIODS;

    // FX Market
    public static final ModConfigSpec.BooleanValue ENABLE_NETHERITE_FX;
    public static final ModConfigSpec.DoubleValue EMR_BASE_RATE;
    public static final ModConfigSpec.DoubleValue DIA_BASE_RATE;
    public static final ModConfigSpec.DoubleValue NET_BASE_RATE;
    public static final ModConfigSpec.IntValue EMR_DAILY_SOFT_CAP;
    public static final ModConfigSpec.IntValue DIA_DAILY_SOFT_CAP;
    public static final ModConfigSpec.IntValue NET_DAILY_SOFT_CAP;

    // Loans & Liquidation
    public static final ModConfigSpec.DoubleValue BASE_LOAN_LIMIT;
    public static final ModConfigSpec.IntValue LOAN_TERM_DAYS;
    public static final ModConfigSpec.DoubleValue LOAN_DAILY_RATE;
    public static final ModConfigSpec.DoubleValue LOAN_OVERDUE_RATE;
    public static final ModConfigSpec.BooleanValue LOAN_COMPOUND_INTEREST;
    public static final ModConfigSpec.BooleanValue LIQUIDATE_STOCKS_FIRST;
    public static final ModConfigSpec.BooleanValue LIQUIDATE_ARMOR_AND_OFFHAND;
    public static final ModConfigSpec.BooleanValue ENABLE_DEBT_COLLECTORS;

    // Features
    public static final ModConfigSpec.BooleanValue ENABLE_MAJOR_SHAREHOLDER_BUFFS;
    public static final ModConfigSpec.BooleanValue ENABLE_REDSTONE_OUTPUT;
    public static final ModConfigSpec.BooleanValue ENABLE_NIGHT_MARKET_CLOSE;
    public static final ModConfigSpec.BooleanValue ENABLE_EXPERIMENTAL_SHOWCASE;
    public static final ModConfigSpec.IntValue MAJOR_MIN_SHARES;
    public static final ModConfigSpec.DoubleValue MAJOR_MIN_VALUE_CR;
    public static final ModConfigSpec.IntValue BOARD_DIRECTOR_MIN_SHARES;
    public static final ModConfigSpec.DoubleValue BOARD_DIRECTOR_MIN_VALUE_CR;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("general");
        STARTING_CR = builder
                .comment("Initial CR balance given to every new player.")
                .defineInRange("starting_cr", 150.0, 0.0, 1_000_000.0);
        ADAPTIVE_MODE = builder
                .comment("Market adaptive mode: AUTO, SOLO, SMALL, or MULTI.")
                .define("adaptive_mode", "AUTO");
        REALTIME_TICK_TICKS = builder
                .comment("Ticks between each real-time live price & active-candle update (default 40 = 2 seconds).")
                .defineInRange("live_refresh_ticks", 40, 10, 400);
        CANDLE_PERIOD_TICKS = builder
                .comment("Ticks per closed K-line candle bar (default 300 = 15 seconds).")
                .defineInRange("kline_candle_ticks", 300, 40, 72000);
        SETTLEMENT_TICKS = builder
                .comment("Legacy settlement ticks (superseded by live_refresh_ticks and kline_candle_ticks).")
                .defineInRange("settlement_ticks", 300, 40, 72000);
        EARNINGS_PERIOD_DAYS = builder
                .comment("In-game days between earnings season and dividend payouts (default 7).")
                .defineInRange("earnings_period_days", 7, 1, 100);
        COLOR_SCHEME = builder
                .comment("Price color scheme: CN (red up, green down) or US (green up, red down).")
                .define("color_scheme", "CN");
        builder.pop();

        builder.push("trading");
        NORMAL_LIMIT_PCT = builder
                .comment("Max single-cycle price change percentage for normal stocks (default 0.12 = +-12%).")
                .defineInRange("normal_limit_pct", 0.12, 0.01, 0.50);
        ST_LIMIT_PCT = builder
                .comment("Max single-cycle price change percentage for ST stocks (default 0.06 = +-6%).")
                .defineInRange("st_limit_pct", 0.06, 0.005, 0.25);
        BUY_TAX_RATE = builder
                .comment("Base buy transaction fee rate (default 0.003 = 0.3%).")
                .defineInRange("buy_tax_rate", 0.003, 0.0, 0.20);
        SELL_TAX_RATE = builder
                .comment("Base sell stamp duty rate (default 0.008 = 0.8%).")
                .defineInRange("sell_tax_rate", 0.008, 0.0, 0.30);
        LOCK_PERIODS = builder
                .comment("Post-buy lock cycles (default 0 = T+0 instant trading; replaces legacy lock_periods).")
                .defineInRange("t0_lock_periods", 0, 0, 100);
        ENABLE_ST_BANKRUPTCY = builder
                .comment("Enable ST warning and bankruptcy restructuring for low-priced stocks.")
                .define("enable_st_bankruptcy", true);
        MAX_LEVERAGE = builder
                .comment("Maximum allowed leverage multiplier (default 5).")
                .defineInRange("max_leverage", 5, 1, 10);
        CIRCUIT_BREAKER_STOCK_DROP = builder
                .comment("Single-stock drop threshold for circuit breaker (default -0.10).")
                .defineInRange("circuit_breaker_stock_drop", -0.10, -0.50, -0.01);
        CIRCUIT_BREAKER_STOCK_COUNT = builder
                .comment("Number of stocks dropping below threshold to trigger circuit breaker (default 3).")
                .defineInRange("circuit_breaker_stock_count", 3, 1, 6);
        CIRCUIT_BREAKER_ETF_DROP = builder
                .comment("ETF single-cycle drop threshold to trigger circuit breaker (default -0.075).")
                .defineInRange("circuit_breaker_etf_drop", -0.075, -0.50, -0.01);
        CIRCUIT_BREAKER_PAUSE_PERIODS = builder
                .comment("Number of cycles trading is halted during circuit breaker (default 3).")
                .defineInRange("circuit_breaker_pause_periods", 3, 1, 20);
        builder.pop();

        builder.push("fx_market");
        ENABLE_NETHERITE_FX = builder
                .comment("Enable NET/CR Netherite Ingot FX pair.")
                .define("enable_netherite_fx", true);
        EMR_BASE_RATE = builder
                .comment("Base spot rate for EMR/CR (Emerald).")
                .defineInRange("emr_base_rate", 10.0, 1.0, 1000.0);
        DIA_BASE_RATE = builder
                .comment("Base spot rate for DIA/CR (Diamond).")
                .defineInRange("dia_base_rate", 100.0, 10.0, 10000.0);
        NET_BASE_RATE = builder
                .comment("Base spot rate for NET/CR (Netherite Ingot).")
                .defineInRange("net_base_rate", 800.0, 50.0, 100000.0);
        EMR_DAILY_SOFT_CAP = builder
                .comment("Per-player daily soft deposit cap for Emeralds.")
                .defineInRange("emr_daily_soft_cap", 192, 1, 100000);
        DIA_DAILY_SOFT_CAP = builder
                .comment("Per-player daily soft deposit cap for Diamonds.")
                .defineInRange("dia_daily_soft_cap", 48, 1, 100000);
        NET_DAILY_SOFT_CAP = builder
                .comment("Per-player daily soft deposit cap for Netherite Ingots.")
                .defineInRange("net_daily_soft_cap", 12, 1, 10000);
        builder.pop();

        builder.push("loans");
        BASE_LOAN_LIMIT = builder
                .comment("Base credit limit for initial rank (default 1000 CR).")
                .defineInRange("base_loan_limit", 1000.0, 100.0, 1_000_000.0);
        LOAN_TERM_DAYS = builder
                .comment("Default loan duration in Minecraft days (default 7 = 168000 ticks).")
                .defineInRange("loan_term_days", 7, 1, 100);
        LOAN_DAILY_RATE = builder
                .comment("Normal daily interest rate (default 0.02 = 2%).")
                .defineInRange("loan_daily_rate", 0.02, 0.0, 0.50);
        LOAN_OVERDUE_RATE = builder
                .comment("Overdue penalty daily interest rate (default 0.05 = 5%).")
                .defineInRange("loan_overdue_rate", 0.05, 0.0, 1.0);
        LOAN_COMPOUND_INTEREST = builder
                .comment("Use compound daily interest instead of simple daily interest (default false).")
                .define("loan_compound_interest", false);
        LIQUIDATE_STOCKS_FIRST = builder
                .comment("Force-liquidate stock holdings before seizing player inventory on overdue loans.")
                .define("liquidate_stocks_first", true);
        LIQUIDATE_ARMOR_AND_OFFHAND = builder
                .comment("Include armor slots and offhand in overdue inventory liquidation.")
                .define("liquidate_armor_and_offhand", true);
        ENABLE_DEBT_COLLECTORS = builder
                .comment("Spawn hostile Exchange Debt Collectors when overdue debt remains unpaid.")
                .define("enable_debt_collectors", true);
        builder.pop();

        builder.push("features");
        ENABLE_MAJOR_SHAREHOLDER_BUFFS = builder
                .comment("Enable passive survival buffs for major shareholders.")
                .define("enable_major_shareholder_buffs", true);
        ENABLE_REDSTONE_OUTPUT = builder
                .comment("Enable redstone output on Stock Redstone Sensors and Wall LED Market Boards.")
                .define("enable_redstone_output", true);
        ENABLE_NIGHT_MARKET_CLOSE = builder
                .comment("Enable realistic night market closure (open 06:00-19:00, closed 19:00-06:00; sleep to open next trading day!).")
                .define("enable_night_market_close", true);
        ENABLE_EXPERIMENTAL_SHOWCASE = builder
                .comment("Enable experimental Wall Street Showcase blocks (Bull Statue & Profit Curve Frame). Set false to hide.")
                .define("enable_experimental_showcase", true);
        MAJOR_MIN_SHARES = builder
                .comment("Tier 1 Major Shareholder minimum unlocked shares (strict AND with market value; default 100).")
                .defineInRange("major_min_shares", 100, 1, 100_000);
        MAJOR_MIN_VALUE_CR = builder
                .comment("Tier 1 Major Shareholder minimum position market value in CR (strict AND with shares; default 15000).")
                .defineInRange("major_min_value_cr", 15_000.0, 100.0, 10_000_000.0);
        BOARD_DIRECTOR_MIN_SHARES = builder
                .comment("Tier 2 Board Director minimum unlocked shares for Board Voting (strict AND with market value; default 300).")
                .defineInRange("board_director_min_shares", 300, 1, 100_000);
        BOARD_DIRECTOR_MIN_VALUE_CR = builder
                .comment("Tier 2 Board Director minimum position market value in CR for Board Voting (default 50000).")
                .defineInRange("board_director_min_value_cr", 50_000.0, 100.0, 50_000_000.0);
        builder.pop();

        SPEC = builder.build();
    }

    public static boolean isCnColorScheme() {
        try {
            return !"US".equalsIgnoreCase(COLOR_SCHEME.get());
        } catch (IllegalStateException e) {
            return true;
        }
    }
}
