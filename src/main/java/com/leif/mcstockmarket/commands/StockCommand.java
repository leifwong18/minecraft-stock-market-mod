package com.leif.mcstockmarket.commands;

import com.leif.mcstockmarket.core.EngineConfig;
import com.leif.mcstockmarket.core.FxPair;
import com.leif.mcstockmarket.core.FxPoolState;
import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.PlayerAccount;
import com.leif.mcstockmarket.core.StockId;
import com.leif.mcstockmarket.core.StockState;
import com.leif.mcstockmarket.data.StockMarketSavedData;
import com.leif.mcstockmarket.events.MarketTickHandler;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Optional;

public class StockCommand {
    private static final SuggestionProvider<CommandSourceStack> STOCK_SUGGESTIONS =
            (ctx, builder) -> SharedSuggestionProvider.suggest(
                    java.util.Arrays.stream(StockId.values()).map(StockId::getCode), builder);

    private static final SuggestionProvider<CommandSourceStack> FX_SUGGESTIONS =
            (ctx, builder) -> SharedSuggestionProvider.suggest(
                    java.util.Arrays.stream(FxPair.values()).map(FxPair::getAlias), builder);

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("stock")
                .then(Commands.literal("list").executes(StockCommand::execList))
                .then(Commands.literal("my").executes(StockCommand::execMy))
                .then(Commands.literal("rank").executes(StockCommand::execRank))
                .then(Commands.literal("fx").executes(StockCommand::execFx))
                .then(Commands.literal("bank").executes(StockCommand::execOpenFx))
                .then(Commands.literal("fxui").executes(StockCommand::execOpenFx))
                .then(Commands.literal("loanui").executes(StockCommand::execOpenLoan))
                .then(Commands.literal("pos").executes(StockCommand::execOpenPositions))
                .then(Commands.literal("board").executes(StockCommand::execOpenBoard))
                .then(Commands.literal("relics").executes(StockCommand::execOpenRelics))
                .then(Commands.literal("daily").executes(StockCommand::execOpenNewspaper))
                .then(Commands.literal("guide").executes(StockCommand::execGuide))
                .then(Commands.literal("buy")
                        .then(Commands.argument("code", StringArgumentType.word()).suggests(STOCK_SUGGESTIONS)
                                .then(Commands.argument("qty", IntegerArgumentType.integer(1, 100000))
                                        .executes(StockCommand::execBuy)
                                        .then(Commands.argument("leverage", IntegerArgumentType.integer(2, 5))
                                                .executes(StockCommand::execBuyLeveraged)))))
                .then(Commands.literal("sell")
                        .then(Commands.argument("code", StringArgumentType.word()).suggests(STOCK_SUGGESTIONS)
                                .then(Commands.argument("qty", IntegerArgumentType.integer(1, 100000))
                                        .executes(StockCommand::execSell))))
                .then(Commands.literal("short")
                        .then(Commands.argument("code", StringArgumentType.word()).suggests(STOCK_SUGGESTIONS)
                                .then(Commands.argument("qty", IntegerArgumentType.integer(1, 100000))
                                        .executes(ctx -> execShort(ctx, 1))
                                        .then(Commands.argument("leverage", IntegerArgumentType.integer(1, 5))
                                                .executes(ctx -> execShort(ctx, IntegerArgumentType.getInteger(ctx, "leverage")))))))
                .then(Commands.literal("cover")
                        .then(Commands.argument("code", StringArgumentType.word()).suggests(STOCK_SUGGESTIONS)
                                .executes(StockCommand::execCover)))
                .then(Commands.literal("order")
                        .then(Commands.literal("takeprofit")
                                .then(Commands.argument("code", StringArgumentType.word()).suggests(STOCK_SUGGESTIONS)
                                        .then(Commands.argument("target", DoubleArgumentType.doubleArg(5.0, 1_000_000.0))
                                                .then(Commands.argument("qty", IntegerArgumentType.integer(1, 100000))
                                                        .executes(ctx -> execPlaceOrder(ctx, false))))))
                        .then(Commands.literal("stoploss")
                                .then(Commands.argument("code", StringArgumentType.word()).suggests(STOCK_SUGGESTIONS)
                                        .then(Commands.argument("target", DoubleArgumentType.doubleArg(5.0, 1_000_000.0))
                                                .then(Commands.argument("qty", IntegerArgumentType.integer(1, 100000))
                                                        .executes(ctx -> execPlaceOrder(ctx, true))))))
                        .then(Commands.literal("clear").executes(StockCommand::execClearOrders)))
                .then(Commands.literal("loan")
                        .then(Commands.literal("status").executes(StockCommand::execLoanStatus))
                        .then(Commands.literal("borrow")
                                .then(Commands.argument("amount", DoubleArgumentType.doubleArg(1.0, 1_000_000.0))
                                        .executes(StockCommand::execLoanBorrow)))
                        .then(Commands.literal("repay")
                                .executes(ctx -> execLoanRepay(ctx, 0.0))
                                .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.01, 10_000_000.0))
                                        .executes(ctx -> execLoanRepay(ctx, DoubleArgumentType.getDouble(ctx, "amount"))))))
                .then(Commands.literal("cert")
                        .then(Commands.literal("withdraw")
                                .then(Commands.argument("code", StringArgumentType.word()).suggests(STOCK_SUGGESTIONS)
                                        .then(Commands.argument("qty", IntegerArgumentType.integer(1, 100000))
                                                .executes(StockCommand::execCertWithdraw))))
                        .then(Commands.literal("deposit")
                                .executes(StockCommand::execCertDeposit)))
                .then(Commands.literal("deposit")
                        .then(Commands.argument("currency", StringArgumentType.word()).suggests(FX_SUGGESTIONS)
                                .then(Commands.argument("qty", IntegerArgumentType.integer(1, 2304))
                                        .executes(StockCommand::execDeposit))))
                .then(Commands.literal("withdraw")
                        .then(Commands.argument("currency", StringArgumentType.word()).suggests(FX_SUGGESTIONS)
                                .then(Commands.argument("qty", IntegerArgumentType.integer(1, 2304))
                                        .executes(StockCommand::execWithdraw))))
                .then(Commands.literal("admin")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.literal("step")
                                .then(Commands.argument("n", IntegerArgumentType.integer(1, 1000))
                                        .executes(StockCommand::execAdminStep)))
                        .then(Commands.literal("earnings")
                                .executes(StockCommand::execAdminEarnings))
                        .then(Commands.literal("setprice")
                                .then(Commands.argument("code", StringArgumentType.word()).suggests(STOCK_SUGGESTIONS)
                                        .then(Commands.argument("price", DoubleArgumentType.doubleArg(5.0, 1_000_000.0))
                                                .executes(StockCommand::execAdminSetPrice))))
                        .then(Commands.literal("sentiment")
                                .then(Commands.argument("code", StringArgumentType.word()).suggests(STOCK_SUGGESTIONS)
                                        .then(Commands.argument("delta", DoubleArgumentType.doubleArg(-500.0, 500.0))
                                                .executes(StockCommand::execAdminSentiment))))
                        .then(Commands.literal("news")
                                .then(Commands.argument("code", StringArgumentType.word()).suggests(STOCK_SUGGESTIONS)
                                        .executes(ctx -> execAdminNews(ctx, false))
                                        .then(Commands.literal("rumor")
                                                .executes(ctx -> execAdminNews(ctx, true)))))
                        .then(Commands.literal("st")
                                .then(Commands.argument("code", StringArgumentType.word()).suggests(STOCK_SUGGESTIONS)
                                        .then(Commands.argument("state", StringArgumentType.word())
                                                .executes(StockCommand::execAdminSt))))
                        .then(Commands.literal("breaker")
                                .then(Commands.argument("state", StringArgumentType.word())
                                        .executes(StockCommand::execAdminBreaker)))
                        .then(Commands.literal("fx")
                                .then(Commands.literal("reset").executes(StockCommand::execAdminFxReset))
                                .then(Commands.literal("set")
                                        .then(Commands.argument("currency", StringArgumentType.word()).suggests(FX_SUGGESTIONS)
                                                .then(Commands.argument("imbalance", DoubleArgumentType.doubleArg(-5000.0, 5000.0))
                                                        .executes(StockCommand::execAdminFxSet)))))
                        .then(Commands.literal("debt")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .then(Commands.literal("clear").executes(ctx -> execAdminDebt(ctx, "clear")))
                                        .then(Commands.literal("collect").executes(ctx -> execAdminDebt(ctx, "collect")))
                                        .then(Commands.literal("seize").executes(ctx -> execAdminDebt(ctx, "seize")))))
                        .then(Commands.literal("give")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.01, 10_000_000.0))
                                                .executes(StockCommand::execAdminGive))))
                        .then(Commands.literal("rank")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .then(Commands.argument("level", IntegerArgumentType.integer(0, 4))
                                                .executes(StockCommand::execAdminRank))))
                        .then(Commands.literal("limit")
                                .then(Commands.argument("code", StringArgumentType.word()).suggests(STOCK_SUGGESTIONS)
                                        .then(Commands.literal("up").executes(ctx -> execAdminLimit(ctx, true)))
                                        .then(Commands.literal("down").executes(ctx -> execAdminLimit(ctx, false)))))
                        .then(Commands.literal("vendrefresh")
                                .executes(StockCommand::execAdminVendRefresh))
                        .then(Commands.literal("deliver")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(StockCommand::execAdminDeliver)))
                        .then(Commands.literal("blackmarket")
                                .executes(StockCommand::execAdminBlackMarket))
                        .then(Commands.literal("macro")
                                .then(Commands.argument("season", StringArgumentType.word())
                                        .executes(StockCommand::execAdminMacro)))
                        .then(Commands.literal("open")
                                .executes(StockCommand::execAdminOpenMarket))
                        .then(Commands.literal("close")
                                .executes(StockCommand::execAdminCloseMarket))
                        .then(Commands.literal("board")
                                .then(Commands.argument("code", StringArgumentType.word()).suggests(STOCK_SUGGESTIONS)
                                        .executes(StockCommand::execAdminBoard)))
                        .then(Commands.literal("setdirector")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .then(Commands.argument("code", StringArgumentType.word()).suggests(STOCK_SUGGESTIONS)
                                                .executes(StockCommand::execAdminSetDirector))))
                        .then(Commands.literal("reset").executes(StockCommand::execAdminReset)))
        );
    }

    private static int execList(CommandContext<CommandSourceStack> ctx) {
        MinecraftServer server = ctx.getSource().getServer();
        MarketEngine engine = StockMarketSavedData.get(server).getEngine();
        ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.list.header",
                engine.getCycleCount()), false);
        boolean cn = com.leif.mcstockmarket.ModConfig.isCnColorScheme();
        for (StockId id : StockId.values()) {
            StockState s = engine.getStock(id);
            String stPrefix = s.isStStatus() ? "§c[ST]§r " : "";
            double pct = s.getChangePercent() * 100.0;
            String color = (pct >= 0) ? (cn ? "§c" : "§a") : (cn ? "§a" : "§c");
            ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.list.entry",
                    stPrefix + id.getCode(),
                    Component.translatable(id.getNameTranslationKey()),
                    String.format("%.2f", s.getPrice()),
                    color + String.format("%+.2f%%", pct)), false);
        }
        return 1;
    }

    private static int execMy(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        MarketEngine engine = StockMarketSavedData.get(ctx.getSource().getServer()).getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        PlayerAccount acc = engine.getOrCreateAccount(player.getUUID(), player.getName().getString(), cfg);

        double mv = acc.getPortfolioMarketValue(engine.getStocks());
        double unreal = acc.getUnrealizedPnl(engine.getStocks());
        ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.my.header",
                player.getName().getString(),
                Component.translatable(acc.getRank().getTranslationKey())), false);
        ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.my.summary",
                String.format("%.2f", acc.getBalance()),
                String.format("%.2f", mv),
                String.format("%+.2f", unreal),
                String.format("%+.2f", acc.getRealizedPnl()),
                String.format("%.2f", acc.getLoan().getTotalDebt())), false);

        boolean any = false;
        for (StockId id : StockId.values()) {
            int shares = acc.getTotalShares(id);
            if (shares > 0) {
                any = true;
                StockState s = engine.getStock(id);
                double avg = acc.getAverageCost(id);
                double pnl = (s.getPrice() - avg) * shares;
                int unlocked = acc.getUnlockedShares(id, engine.getMarketTick());
                ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.my.holding",
                        id.getCode(), shares, unlocked, String.format("%.2f", avg),
                        String.format("%.2f", s.getPrice()), String.format("%+.2f", pnl)), false);
            }
        }
        if (!any) {
            ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.my.empty"), false);
        }
        return 1;
    }

    private static int execRank(CommandContext<CommandSourceStack> ctx) {
        MarketEngine engine = StockMarketSavedData.get(ctx.getSource().getServer()).getEngine();
        List<PlayerAccount> ranked = engine.getRankingsDescending();
        ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.rank.header"), false);
        if (ranked.isEmpty()) {
            ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.rank.empty"), false);
            return 1;
        }
        int limit = Math.min(10, ranked.size());
        for (int i = 0; i < limit; i++) {
            PlayerAccount acc = ranked.get(i);
            int idx = i + 1;
            ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.rank.entry",
                    idx, acc.getLastKnownName(),
                    Component.translatable(acc.getRank().getTranslationKey()),
                    String.format("%+.2f", acc.getRealizedPnl())), false);
        }
        return 1;
    }

    private static int execFx(CommandContext<CommandSourceStack> ctx) {
        MinecraftServer server = ctx.getSource().getServer();
        MarketEngine engine = StockMarketSavedData.get(server).getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        ServerPlayer player = ctx.getSource().getPlayer();
        PlayerAccount acc = player != null
                ? engine.getOrCreateAccount(player.getUUID(), player.getName().getString(), cfg)
                : null;
        if (acc != null) {
            acc.checkDailyReset(engine.getMarketTick() / MarketEngine.TICKS_PER_DAY);
        }

        ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.fx.header"), false);
        for (FxPair pair : FxPair.values()) {
            if (!cfg.isPairEnabled(pair)) {
                continue;
            }
            FxPoolState pool = engine.getFxPool(pair);
            int used = acc != null ? acc.getDailyFxDeposited(pair) : 0;
            int cap = cfg.getDailySoftCap(pair);
            ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.fx.entry",
                    pair.getCode(),
                    String.format("%.2f", pool.getCurrentBidRate(cfg)),
                    String.format("%.2f", pool.getCurrentAskRate(cfg)),
                    String.format("%.1f%%", pool.getSpreadPercent(cfg) * 100.0),
                    Component.translatable(pool.getLiquidityLevel().getTranslationKey()),
                    used, cap), false);
        }
        return 1;
    }

    private static int execBuy(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        Optional<StockId> opt = StockId.fromCode(StringArgumentType.getString(ctx, "code"));
        if (opt.isEmpty()) {
            ctx.getSource().sendFailure(Component.translatable("msg.mc_stock_market.unknown_stock"));
            return 0;
        }
        int qty = IntegerArgumentType.getInteger(ctx, "qty");
        StockMarketSavedData data = StockMarketSavedData.get(ctx.getSource().getServer());
        EngineConfig cfg = EngineConfig.fromModConfig();
        MarketEngine.TradeResult res = data.getEngine().buySpot(
                player.getUUID(), player.getName().getString(), opt.get(), qty, cfg);
        if (!res.success()) {
            ctx.getSource().sendFailure(Component.translatable(res.messageKey(), res.messageArgs()));
            return 0;
        }
        data.setDirty();
        player.level().playSound(null, player.blockPosition(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 1.1f);
        ctx.getSource().sendSuccess(() -> Component.translatable(res.messageKey(), res.messageArgs()), false);
        return 1;
    }

    private static int execSell(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        Optional<StockId> opt = StockId.fromCode(StringArgumentType.getString(ctx, "code"));
        if (opt.isEmpty()) {
            ctx.getSource().sendFailure(Component.translatable("msg.mc_stock_market.unknown_stock"));
            return 0;
        }
        int qty = IntegerArgumentType.getInteger(ctx, "qty");
        StockMarketSavedData data = StockMarketSavedData.get(ctx.getSource().getServer());
        EngineConfig cfg = EngineConfig.fromModConfig();
        var accBefore = data.getEngine().getOrCreateAccount(player.getUUID(), player.getName().getString(), cfg);
        var rankBefore = accBefore.getRank();
        MarketEngine.TradeResult res = data.getEngine().sellSpot(
                player.getUUID(), player.getName().getString(), opt.get(), qty, false, cfg);
        if (!res.success()) {
            ctx.getSource().sendFailure(Component.translatable(res.messageKey(), res.messageArgs()));
            return 0;
        }
        data.setDirty();
        player.level().playSound(null, player.blockPosition(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 1.25f);
        ctx.getSource().sendSuccess(() -> Component.translatable(res.messageKey(), res.messageArgs()), false);
        MarketTickHandler.checkRankPromotion(player, rankBefore, accBefore.getRank());
        if (res.insiderPenaltyTriggered()) {
            Component alert = Component.translatable("news.mc_stock_market.sec_audit",
                    player.getName().getString(), String.format("%.2f", res.confiscatedProfit()));
            for (ServerPlayer p : ctx.getSource().getServer().getPlayerList().getPlayers()) {
                p.sendSystemMessage(alert);
            }
        }
        return 1;
    }

    private static int execDeposit(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        Optional<FxPair> opt = FxPair.fromInput(StringArgumentType.getString(ctx, "currency"));
        EngineConfig cfg = EngineConfig.fromModConfig();
        if (opt.isEmpty() || !cfg.isPairEnabled(opt.get())) {
            ctx.getSource().sendFailure(Component.translatable("msg.mc_stock_market.unknown_fx"));
            return 0;
        }
        FxPair pair = opt.get();
        int qty = IntegerArgumentType.getInteger(ctx, "qty");
        Item item = itemForFxPair(pair);

        if (countItem(player.getInventory(), item) < qty) {
            ctx.getSource().sendFailure(Component.translatable("msg.mc_stock_market.insufficient_gems",
                    Component.translatable(pair.getTranslationKey()), qty));
            return 0;
        }

        removeItems(player.getInventory(), item, qty);
        StockMarketSavedData data = StockMarketSavedData.get(ctx.getSource().getServer());
        int online = Math.max(1, ctx.getSource().getServer().getPlayerCount());
        FxPoolState.FxQuote quote = data.getEngine().executeFxDeposit(
                player.getUUID(), player.getName().getString(), pair, qty, online, cfg);
        data.setDirty();

        player.level().playSound(null, player.blockPosition(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 1.0f);
        ctx.getSource().sendSuccess(() -> Component.translatable("msg.mc_stock_market.fx_deposit_ok",
                qty, Component.translatable(pair.getTranslationKey()),
                String.format("%.2f", quote.totalCr()),
                String.format("%.2f", quote.avgRatePerUnit())), false);
        if (quote.unitsOverSoftCap() > 0) {
            ctx.getSource().sendSuccess(() -> Component.translatable("msg.mc_stock_market.fx_soft_cap_warn",
                    quote.unitsOverSoftCap()), false);
        }
        return 1;
    }

    private static int execWithdraw(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        Optional<FxPair> opt = FxPair.fromInput(StringArgumentType.getString(ctx, "currency"));
        EngineConfig cfg = EngineConfig.fromModConfig();
        if (opt.isEmpty() || !cfg.isPairEnabled(opt.get())) {
            ctx.getSource().sendFailure(Component.translatable("msg.mc_stock_market.unknown_fx"));
            return 0;
        }
        FxPair pair = opt.get();
        int qty = IntegerArgumentType.getInteger(ctx, "qty");
        Item item = itemForFxPair(pair);

        // Strict pre-check for inventory capacity so items are never lost or spilled
        if (!hasSpaceForItems(player.getInventory(), item, qty)) {
            ctx.getSource().sendFailure(Component.translatable("msg.mc_stock_market.inventory_full", qty));
            return 0;
        }

        StockMarketSavedData data = StockMarketSavedData.get(ctx.getSource().getServer());
        FxPoolState.FxQuote preview = data.getEngine().getFxPool(pair).quoteWithdraw(qty, cfg);
        FxPoolState.FxQuote executed = data.getEngine().executeFxWithdraw(
                player.getUUID(), player.getName().getString(), pair, qty, cfg);
        if (executed == null) {
            PlayerAccount acc = data.getEngine().getOrCreateAccount(player.getUUID(), player.getName().getString(), cfg);
            ctx.getSource().sendFailure(Component.translatable("msg.mc_stock_market.insufficient_balance",
                    String.format("%.2f", preview.totalCr()), String.format("%.2f", acc.getBalance())));
            return 0;
        }

        giveItems(player.getInventory(), item, qty);
        data.setDirty();
        player.level().playSound(null, player.blockPosition(),
                SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7f, 1.1f);
        ctx.getSource().sendSuccess(() -> Component.translatable("msg.mc_stock_market.fx_withdraw_ok",
                String.format("%.2f", executed.totalCr()),
                qty, Component.translatable(pair.getTranslationKey()),
                String.format("%.2f", executed.avgRatePerUnit())), false);
        return 1;
    }

    private static int execAdminStep(CommandContext<CommandSourceStack> ctx) {
        int n = IntegerArgumentType.getInteger(ctx, "n");
        MinecraftServer server = ctx.getSource().getServer();
        StockMarketSavedData data = StockMarketSavedData.get(server);
        EngineConfig cfg = EngineConfig.fromModConfig();
        int online = Math.max(1, server.getPlayerCount());
        for (int i = 0; i < n; i++) {
            data.getEngine().advanceTick(cfg.candlePeriodTicks);
            var newsList = data.getNewsEngine().onCycleTick(data.getEngine(), online, cfg);
            MarketTickHandler.broadcastNews(server, data.getEngine(), newsList);
            MarketEngine.CycleResult res = data.getEngine().stepCycle(cfg);
            MarketTickHandler.handleCycleEvents(server, data.getEngine(), res);
            MarketTickHandler.processPostSettlementOrdersAndMargin(server, data, cfg);
        }
        com.leif.mcstockmarket.network.ModNetwork.syncAllOnlinePlayers(server);
        data.setDirty();
        ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.admin.step",
                n, data.getEngine().getCycleCount()), true);
        return 1;
    }

    private static int execAdminSetPrice(CommandContext<CommandSourceStack> ctx) {
        Optional<StockId> opt = StockId.fromCode(StringArgumentType.getString(ctx, "code"));
        if (opt.isEmpty() || opt.get().isIndexFund()) {
            ctx.getSource().sendFailure(Component.translatable("msg.mc_stock_market.unknown_stock"));
            return 0;
        }
        double price = DoubleArgumentType.getDouble(ctx, "price");
        StockMarketSavedData data = StockMarketSavedData.get(ctx.getSource().getServer());
        StockState s = data.getEngine().getStock(opt.get());
        s.setPrevPrice(s.getPrice());
        s.setPrice(price);
        data.setDirty();
        ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.admin.setprice",
                opt.get().getCode(), String.format("%.2f", price)), true);
        return 1;
    }

    private static int execAdminSentiment(CommandContext<CommandSourceStack> ctx) {
        Optional<StockId> opt = StockId.fromCode(StringArgumentType.getString(ctx, "code"));
        if (opt.isEmpty() || opt.get().isIndexFund()) {
            ctx.getSource().sendFailure(Component.translatable("msg.mc_stock_market.unknown_stock"));
            return 0;
        }
        double delta = DoubleArgumentType.getDouble(ctx, "delta");
        StockMarketSavedData data = StockMarketSavedData.get(ctx.getSource().getServer());
        data.getEngine().injectSystemSentiment(opt.get(), delta, true);
        data.setDirty();
        ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.admin.sentiment",
                opt.get().getCode(), String.format("%+.1f", delta)), true);
        return 1;
    }

    private static int execAdminNews(CommandContext<CommandSourceStack> ctx, boolean forceRumor) {
        Optional<StockId> opt = StockId.fromCode(StringArgumentType.getString(ctx, "code"));
        if (opt.isEmpty() || opt.get().isIndexFund()) {
            ctx.getSource().sendFailure(Component.translatable("msg.mc_stock_market.unknown_stock"));
            return 0;
        }
        MinecraftServer server = ctx.getSource().getServer();
        StockMarketSavedData data = StockMarketSavedData.get(server);
        boolean bullish = server.overworld().random.nextBoolean();
        boolean asRumor = forceRumor || server.overworld().random.nextBoolean();
        var broadcast = data.getNewsEngine().triggerNewsForStock(data.getEngine(), opt.get(), bullish, asRumor);
        MarketTickHandler.broadcastNews(server, data.getEngine(), List.of(broadcast));
        if (ctx.getSource().getPlayer() == null) {
            ctx.getSource().sendSuccess(() -> Component.translatable(broadcast.translationKey(), broadcast.args()), false);
        }
        data.setDirty();
        return 1;
    }

    private static int execAdminSt(CommandContext<CommandSourceStack> ctx) {
        Optional<StockId> opt = StockId.fromCode(StringArgumentType.getString(ctx, "code"));
        if (opt.isEmpty() || opt.get().isIndexFund()) {
            ctx.getSource().sendFailure(Component.translatable("msg.mc_stock_market.unknown_stock"));
            return 0;
        }
        boolean on = "on".equalsIgnoreCase(StringArgumentType.getString(ctx, "state"));
        StockMarketSavedData data = StockMarketSavedData.get(ctx.getSource().getServer());
        data.getEngine().getStock(opt.get()).setStStatus(on);
        data.setDirty();
        ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.admin.st",
                opt.get().getCode(), on ? "ON" : "OFF"), true);
        return 1;
    }

    private static int execAdminBreaker(CommandContext<CommandSourceStack> ctx) {
        boolean on = "on".equalsIgnoreCase(StringArgumentType.getString(ctx, "state"));
        StockMarketSavedData data = StockMarketSavedData.get(ctx.getSource().getServer());
        EngineConfig cfg = EngineConfig.fromModConfig();
        data.getEngine().setCircuitBreakerRemainingCycles(on ? cfg.circuitBreakerPausePeriods : 0);
        data.setDirty();
        ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.admin.breaker",
                on ? "ON" : "OFF"), true);
        return 1;
    }

    private static int execAdminFxReset(CommandContext<CommandSourceStack> ctx) {
        StockMarketSavedData data = StockMarketSavedData.get(ctx.getSource().getServer());
        for (FxPair pair : FxPair.values()) {
            data.getEngine().getFxPool(pair).setImbalance(0.0);
        }
        data.setDirty();
        ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.admin.fx_reset"), true);
        return 1;
    }

    private static int execAdminFxSet(CommandContext<CommandSourceStack> ctx) {
        Optional<FxPair> opt = FxPair.fromInput(StringArgumentType.getString(ctx, "currency"));
        if (opt.isEmpty()) {
            ctx.getSource().sendFailure(Component.translatable("msg.mc_stock_market.unknown_fx"));
            return 0;
        }
        double imb = DoubleArgumentType.getDouble(ctx, "imbalance");
        StockMarketSavedData data = StockMarketSavedData.get(ctx.getSource().getServer());
        FxPoolState pool = data.getEngine().getFxPool(opt.get());
        pool.setImbalance(imb);
        data.setDirty();
        EngineConfig cfg = EngineConfig.fromModConfig();
        ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.admin.fx_set",
                opt.get().getCode(), String.format("%.1f", imb),
                String.format("%.2f", pool.getCurrentSpotRate(cfg))), true);
        return 1;
    }

    private static int execAdminGive(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
        double amount = DoubleArgumentType.getDouble(ctx, "amount");
        StockMarketSavedData data = StockMarketSavedData.get(ctx.getSource().getServer());
        EngineConfig cfg = EngineConfig.fromModConfig();
        PlayerAccount acc = data.getEngine().getOrCreateAccount(target.getUUID(), target.getName().getString(), cfg);
        acc.addBalance(amount);
        com.leif.mcstockmarket.network.ModNetwork.syncToPlayer(target, false, 0);
        data.setDirty();
        ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.admin.give",
                target.getName().getString(), String.format("%.2f", amount)), true);
        return 1;
    }

    private static int execAdminRank(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
        int level = IntegerArgumentType.getInteger(ctx, "level");
        com.leif.mcstockmarket.core.TraderRank[] ranks = com.leif.mcstockmarket.core.TraderRank.values();
        com.leif.mcstockmarket.core.TraderRank newRank = ranks[Math.max(0, Math.min(ranks.length - 1, level))];
        StockMarketSavedData data = StockMarketSavedData.get(ctx.getSource().getServer());
        EngineConfig cfg = EngineConfig.fromModConfig();
        PlayerAccount acc = data.getEngine().getOrCreateAccount(target.getUUID(), target.getName().getString(), cfg);
        var rankBefore = acc.getRank();
        acc.setRealizedPnl(newRank.getMinNetProfit());
        MarketTickHandler.checkRankPromotion(target, rankBefore, acc.getRank());
        com.leif.mcstockmarket.network.ModNetwork.syncToPlayer(target, false, 0);
        data.setDirty();
        ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.admin.rank",
                target.getName().getString(), newRank.getLevel(),
                Component.translatable(newRank.getTranslationKey())), true);
        return 1;
    }

    private static int execAdminLimit(CommandContext<CommandSourceStack> ctx, boolean up) {
        Optional<StockId> opt = StockId.fromCode(StringArgumentType.getString(ctx, "code"));
        if (opt.isEmpty() || opt.get().isIndexFund()) {
            ctx.getSource().sendFailure(Component.translatable("msg.mc_stock_market.unknown_stock"));
            return 0;
        }
        MinecraftServer server = ctx.getSource().getServer();
        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketEngine engine = data.getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        StockId id = opt.get();
        StockState s = engine.getStock(id);

        double limitPct = s.isStStatus() ? cfg.stLimitPct : cfg.normalLimitPct;
        double oldPrice = s.getPrice();
        double rawNew = up ? oldPrice * (1.0 + limitPct) : oldPrice * (1.0 - limitPct);
        double newPrice = Math.max(StockState.MIN_PRICE, rawNew);

        s.setPrevPrice(oldPrice);
        s.setPrice(newPrice);
        double high = Math.max(oldPrice, newPrice);
        double low = Math.min(oldPrice, newPrice);
        s.appendCandle(new com.leif.mcstockmarket.core.Candle(oldPrice, high, low, newPrice, 120.0, engine.getMarketTick()));
        engine.injectSystemSentiment(id, up ? 45.0 : -45.0, true);

        // Refresh ETF composite index to reflect the sharp component move
        double etfSum = 0.0;
        int cnt = 0;
        for (StockId sid : StockId.values()) {
            if (!sid.isIndexFund()) {
                etfSum += engine.getStock(sid).getPrice();
                cnt++;
            }
        }
        if (cnt > 0) {
            StockState etf = engine.getStock(StockId.ETF);
            double etfOld = etf.getPrice();
            double etfNew = Math.max(StockState.MIN_PRICE, etfSum / cnt);
            etf.setPrevPrice(etfOld);
            etf.setPrice(etfNew);
            etf.updateLiveFormingCandle(etfNew, 0.0, engine.getMarketTick());
        }

        MarketTickHandler.processPostSettlementOrdersAndMargin(server, data, cfg);

        String newsKey = up ? "cmd.mc_stock_market.admin.limit_up_broadcast" : "cmd.mc_stock_market.admin.limit_down_broadcast";
        Component alert = Component.translatable(newsKey, id.getCode(),
                String.format("%.2f", newPrice),
                String.format("%+.1f%%", s.getChangePercent() * 100.0));
        engine.setLatestHeadline(alert.getString());
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            p.sendSystemMessage(alert);
            com.leif.mcstockmarket.network.ModNetwork.sendToast(p,
                    up ? "toast.mc_stock_market.limit_up_title" : "toast.mc_stock_market.limit_down_title",
                    id.getCode() + " " + String.format("%.2f CR (%+.1f%%)", newPrice, s.getChangePercent() * 100.0),
                    !up);
        }
        com.leif.mcstockmarket.network.ModNetwork.syncAllOnlinePlayers(server);
        data.setDirty();
        ctx.getSource().sendSuccess(() -> alert, true);
        return 1;
    }

    private static int execAdminVendRefresh(CommandContext<CommandSourceStack> ctx) {
        MinecraftServer server = ctx.getSource().getServer();
        StockMarketSavedData data = StockMarketSavedData.get(server);
        long nextDay = data.getVendingMarket().forceRotate();
        com.leif.mcstockmarket.network.ModNetwork.syncAllOnlinePlayers(server);
        data.setDirty();
        ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.admin.vendrefresh", nextDay), true);
        return 1;
    }

    private static int execAdminDeliver(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
        MinecraftServer server = ctx.getSource().getServer();
        StockMarketSavedData data = StockMarketSavedData.get(server);
        int marked = data.getVendingMarket().markPlayerOrdersDueNow(target.getUUID(), data.getEngine().getMarketTick());
        if (marked > 0) {
            int delivered = MarketTickHandler.deliverDueOnlineParcels(server, data);
            ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.admin.deliver",
                    target.getName().getString(), delivered), true);
        } else {
            // Deliver a demo multi-item consolidated Express Parcel so players can immediately test the 60 FPS unboxing screen!
            ItemStack sample = com.leif.mcstockmarket.item.ExpressParcelItem.createConsolidatedParcel(
                    List.of(
                            new com.leif.mcstockmarket.registry.ModDataComponents.ParcelItemEntry("minecraft:golden_apple", 2),
                            new com.leif.mcstockmarket.registry.ModDataComponents.ParcelItemEntry("minecraft:ender_pearl", 8),
                            new com.leif.mcstockmarket.registry.ModDataComponents.ParcelItemEntry("minecraft:experience_bottle", 12)
                    ),
                    158.0, 5.5);
            if (!target.getInventory().add(sample)) {
                target.drop(sample, false);
            }
            target.inventoryMenu.broadcastChanges();
            target.level().playSound(null, target.blockPosition(),
                    SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.9f, 1.2f);
            ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.admin.deliver_sample",
                    target.getName().getString()), true);
        }
        return 1;
    }

    private static int execAdminReset(CommandContext<CommandSourceStack> ctx) {
        StockMarketSavedData data = StockMarketSavedData.get(ctx.getSource().getServer());
        data.getEngine().resetAll(EngineConfig.fromModConfig());
        data.setDirty();
        ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.admin.reset"), true);
        return 1;
    }

    private static int execBuyLeveraged(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        Optional<StockId> opt = StockId.fromCode(StringArgumentType.getString(ctx, "code"));
        if (opt.isEmpty()) {
            ctx.getSource().sendFailure(Component.translatable("msg.mc_stock_market.unknown_stock"));
            return 0;
        }
        int qty = IntegerArgumentType.getInteger(ctx, "qty");
        int lev = IntegerArgumentType.getInteger(ctx, "leverage");
        StockMarketSavedData data = StockMarketSavedData.get(ctx.getSource().getServer());
        var res = com.leif.mcstockmarket.core.FinanceService.openLeveragedPosition(
                data.getEngine(), player.getUUID(), player.getName().getString(),
                opt.get(), false, qty, lev, EngineConfig.fromModConfig());
        if (!res.success()) {
            ctx.getSource().sendFailure(Component.translatable(res.key(), res.args()));
            return 0;
        }
        data.setDirty();
        ctx.getSource().sendSuccess(() -> Component.translatable(res.key(), res.args()), false);
        return 1;
    }

    private static int execShort(CommandContext<CommandSourceStack> ctx, int leverage) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        Optional<StockId> opt = StockId.fromCode(StringArgumentType.getString(ctx, "code"));
        if (opt.isEmpty()) {
            ctx.getSource().sendFailure(Component.translatable("msg.mc_stock_market.unknown_stock"));
            return 0;
        }
        int qty = IntegerArgumentType.getInteger(ctx, "qty");
        StockMarketSavedData data = StockMarketSavedData.get(ctx.getSource().getServer());
        var res = com.leif.mcstockmarket.core.FinanceService.openLeveragedPosition(
                data.getEngine(), player.getUUID(), player.getName().getString(),
                opt.get(), true, qty, leverage, EngineConfig.fromModConfig());
        if (!res.success()) {
            ctx.getSource().sendFailure(Component.translatable(res.key(), res.args()));
            return 0;
        }
        data.setDirty();
        ctx.getSource().sendSuccess(() -> Component.translatable(res.key(), res.args()), false);
        return 1;
    }

    private static int execCover(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        Optional<StockId> opt = StockId.fromCode(StringArgumentType.getString(ctx, "code"));
        if (opt.isEmpty()) {
            ctx.getSource().sendFailure(Component.translatable("msg.mc_stock_market.unknown_stock"));
            return 0;
        }
        StockMarketSavedData data = StockMarketSavedData.get(ctx.getSource().getServer());
        EngineConfig cfg = EngineConfig.fromModConfig();
        var accBefore = data.getEngine().getOrCreateAccount(player.getUUID(), player.getName().getString(), cfg);
        var rankBefore = accBefore.getRank();
        var res = com.leif.mcstockmarket.core.FinanceService.coverShortsForStock(
                data.getEngine(), player.getUUID(), player.getName().getString(),
                opt.get(), cfg);
        if (!res.success()) {
            ctx.getSource().sendFailure(Component.translatable(res.key(), res.args()));
            return 0;
        }
        data.setDirty();
        ctx.getSource().sendSuccess(() -> Component.translatable(res.key(), res.args()), false);
        MarketTickHandler.checkRankPromotion(player, rankBefore, accBefore.getRank());
        return 1;
    }

    private static int execPlaceOrder(CommandContext<CommandSourceStack> ctx, boolean isStopLoss) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        Optional<StockId> opt = StockId.fromCode(StringArgumentType.getString(ctx, "code"));
        if (opt.isEmpty()) {
            ctx.getSource().sendFailure(Component.translatable("msg.mc_stock_market.unknown_stock"));
            return 0;
        }
        double target = DoubleArgumentType.getDouble(ctx, "target");
        int qty = IntegerArgumentType.getInteger(ctx, "qty");
        StockMarketSavedData data = StockMarketSavedData.get(ctx.getSource().getServer());
        var type = isStopLoss
                ? com.leif.mcstockmarket.core.LimitOrder.OrderType.STOP_LOSS
                : com.leif.mcstockmarket.core.LimitOrder.OrderType.TAKE_PROFIT;
        var res = com.leif.mcstockmarket.core.FinanceService.placeLimitOrder(
                data.getEngine(), player.getUUID(), player.getName().getString(),
                opt.get(), type, target, qty, EngineConfig.fromModConfig());
        if (!res.success()) {
            ctx.getSource().sendFailure(Component.translatable(res.key(), res.args()));
            return 0;
        }
        data.setDirty();
        ctx.getSource().sendSuccess(() -> Component.translatable(res.key(), res.args()), false);
        return 1;
    }

    private static int execClearOrders(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        StockMarketSavedData data = StockMarketSavedData.get(ctx.getSource().getServer());
        PlayerAccount acc = data.getEngine().getOrCreateAccount(player.getUUID(), player.getName().getString(), EngineConfig.fromModConfig());
        int n = acc.getOrders().size();
        acc.getOrders().clear();
        data.setDirty();
        ctx.getSource().sendSuccess(() -> Component.translatable("msg.mc_stock_market.orders_cleared", n), false);
        return 1;
    }

    private static int execLoanStatus(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        StockMarketSavedData data = StockMarketSavedData.get(ctx.getSource().getServer());
        EngineConfig cfg = EngineConfig.fromModConfig();
        PlayerAccount acc = data.getEngine().getOrCreateAccount(player.getUUID(), player.getName().getString(), cfg);
        double limit = com.leif.mcstockmarket.core.FinanceService.getCreditLimit(acc, cfg);
        long remDays = acc.getLoan().hasDebt()
                ? Math.max(0L, (acc.getLoan().getDueTick() - data.getEngine().getMarketTick()) / MarketEngine.TICKS_PER_DAY)
                : 0L;
        ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.loan.status",
                String.format("%.2f", limit),
                String.format("%.2f", acc.getLoan().getPrincipal()),
                String.format("%.2f", acc.getLoan().getAccruedInterest()),
                String.format("%.2f", acc.getLoan().getTotalDebt()),
                remDays), false);
        return 1;
    }

    private static int execLoanBorrow(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        double amt = DoubleArgumentType.getDouble(ctx, "amount");
        StockMarketSavedData data = StockMarketSavedData.get(ctx.getSource().getServer());
        var res = com.leif.mcstockmarket.core.FinanceService.borrowLoan(
                data.getEngine(), player.getUUID(), player.getName().getString(), amt, EngineConfig.fromModConfig());
        if (!res.success()) {
            ctx.getSource().sendFailure(Component.translatable(res.key(), res.args()));
            return 0;
        }
        data.setDirty();
        ctx.getSource().sendSuccess(() -> Component.translatable(res.key(), res.args()), false);
        return 1;
    }

    private static int execLoanRepay(CommandContext<CommandSourceStack> ctx, double amt) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        StockMarketSavedData data = StockMarketSavedData.get(ctx.getSource().getServer());
        var res = com.leif.mcstockmarket.core.FinanceService.repayLoan(
                data.getEngine(), player.getUUID(), player.getName().getString(), amt, EngineConfig.fromModConfig());
        if (!res.success()) {
            ctx.getSource().sendFailure(Component.translatable(res.key(), res.args()));
            return 0;
        }
        data.setDirty();
        ctx.getSource().sendSuccess(() -> Component.translatable(res.key(), res.args()), false);
        return 1;
    }

    private static int execAdminDebt(CommandContext<CommandSourceStack> ctx, String mode) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
        StockMarketSavedData data = StockMarketSavedData.get(ctx.getSource().getServer());
        EngineConfig cfg = EngineConfig.fromModConfig();
        PlayerAccount acc = data.getEngine().getOrCreateAccount(target.getUUID(), target.getName().getString(), cfg);
        switch (mode) {
            case "clear" -> {
                acc.getLoan().clear();
                data.setDirty();
                ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.admin.debt_clear",
                        target.getName().getString()), true);
            }
            case "collect" -> {
                com.leif.mcstockmarket.events.DebtEnforcementHandler.spawnDebtCollectors(target, data.getEngine());
                ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.admin.debt_collect",
                        target.getName().getString()), true);
            }
            case "seize" -> {
                if (!acc.getLoan().hasDebt()) {
                    acc.getLoan().setPrincipal(500.0);
                    acc.getLoan().setDueTick(1L);
                }
                com.leif.mcstockmarket.events.DebtEnforcementHandler.enforceSeizureOnPlayer(target, data, cfg);
                ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.admin.debt_seize",
                        target.getName().getString()), true);
            }
        }
        return 1;
    }

    private static int execCertWithdraw(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        Optional<StockId> opt = StockId.fromCode(StringArgumentType.getString(ctx, "code"));
        if (opt.isEmpty()) {
            ctx.getSource().sendFailure(Component.translatable("msg.mc_stock_market.unknown_stock"));
            return 0;
        }
        int qty = IntegerArgumentType.getInteger(ctx, "qty");
        StockMarketSavedData data = StockMarketSavedData.get(ctx.getSource().getServer());
        var res = com.leif.mcstockmarket.core.EarningsService.withdrawSharesForCertificate(
                data.getEngine(), player.getUUID(), player.getName().getString(),
                opt.get(), qty, EngineConfig.fromModConfig());
        if (!res.success()) {
            ctx.getSource().sendFailure(Component.translatable(res.key(), res.args()));
            return 0;
        }
        ItemStack cert = com.leif.mcstockmarket.item.StockCertificateItem.createCertificate(opt.get(), qty);
        if (!player.getInventory().add(cert)) {
            player.drop(cert, false);
        }
        data.setDirty();
        ctx.getSource().sendSuccess(() -> Component.translatable(res.key(), res.args()), false);
        return 1;
    }

    private static int execCertDeposit(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        ItemStack held = player.getMainHandItem();
        var cert = held.get(com.leif.mcstockmarket.registry.ModDataComponents.CERTIFICATE_DATA.get());
        if (cert == null || cert.shares() <= 0) {
            ctx.getSource().sendFailure(Component.translatable("msg.mc_stock_market.cert_blank"));
            return 0;
        }
        Optional<StockId> opt = StockId.fromCode(cert.stockCode());
        if (opt.isEmpty()) {
            ctx.getSource().sendFailure(Component.translatable("msg.mc_stock_market.unknown_stock"));
            return 0;
        }
        StockMarketSavedData data = StockMarketSavedData.get(ctx.getSource().getServer());
        var res = com.leif.mcstockmarket.core.EarningsService.redeemCertificate(
                data.getEngine(), player.getUUID(), player.getName().getString(),
                opt.get(), cert.shares(), EngineConfig.fromModConfig());
        if (!res.success()) {
            ctx.getSource().sendFailure(Component.translatable(res.key(), res.args()));
            return 0;
        }
        held.shrink(1);
        data.setDirty();
        ctx.getSource().sendSuccess(() -> Component.translatable(res.key(), res.args()), false);
        return 1;
    }

    private static int execAdminEarnings(CommandContext<CommandSourceStack> ctx) {
        MinecraftServer server = ctx.getSource().getServer();
        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketTickHandler.runWeeklyEarningsAndDividends(server, data, EngineConfig.fromModConfig());
        com.leif.mcstockmarket.network.ModNetwork.syncAllOnlinePlayers(server);
        data.setDirty();
        ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.admin.earnings"), true);
        return 1;
    }

    private static int execOpenFx(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        com.leif.mcstockmarket.network.ModNetwork.syncToPlayer(player, true,
                com.leif.mcstockmarket.network.ModNetwork.SCREEN_FX);
        return 1;
    }

    private static int execOpenLoan(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        com.leif.mcstockmarket.network.ModNetwork.syncToPlayer(player, true,
                com.leif.mcstockmarket.network.ModNetwork.SCREEN_LOAN);
        return 1;
    }

    private static int execOpenPositions(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        com.leif.mcstockmarket.network.ModNetwork.syncToPlayer(player, true,
                com.leif.mcstockmarket.network.ModNetwork.SCREEN_POSITIONS);
        return 1;
    }

    private static int execGuide(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        ItemStack guide = new ItemStack(com.leif.mcstockmarket.registry.ModItems.STOCK_GUIDE_BOOK.get(), 1);
        if (!player.getInventory().add(guide)) {
            player.drop(guide, false);
        }
        ctx.getSource().sendSuccess(() -> Component.translatable("msg.mc_stock_market.guide_given"), false);
        return 1;
    }

    public static Item itemForFxPair(FxPair pair) {
        return switch (pair) {
            case EMR_CR -> Items.EMERALD;
            case DIA_CR -> Items.DIAMOND;
            case NET_CR -> Items.NETHERITE_INGOT;
        };
    }

    public static int countItem(Inventory inv, Item item) {
        int total = 0;
        for (int i = 0; i < inv.items.size(); i++) {
            ItemStack stack = inv.items.get(i);
            if (!stack.isEmpty() && stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    public static void removeItems(Inventory inv, Item item, int amount) {
        int remaining = amount;
        for (int i = 0; i < inv.items.size() && remaining > 0; i++) {
            ItemStack stack = inv.items.get(i);
            if (!stack.isEmpty() && stack.is(item)) {
                int take = Math.min(remaining, stack.getCount());
                stack.shrink(take);
                remaining -= take;
            }
        }
    }

    public static boolean hasSpaceForItems(Inventory inv, Item item, int amount) {
        int maxStack = item.getDefaultMaxStackSize();
        int capacity = 0;
        for (int i = 0; i < inv.items.size(); i++) {
            ItemStack stack = inv.items.get(i);
            if (stack.isEmpty()) {
                capacity += maxStack;
            } else if (stack.is(item) && stack.getCount() < maxStack) {
                capacity += (maxStack - stack.getCount());
            }
            if (capacity >= amount) {
                return true;
            }
        }
        return capacity >= amount;
    }

    public static void giveItems(Inventory inv, Item item, int amount) {
        int remaining = amount;
        int maxStack = item.getDefaultMaxStackSize();
        while (remaining > 0) {
            int batch = Math.min(remaining, maxStack);
            inv.add(new ItemStack(item, batch));
            remaining -= batch;
        }
    }

    private static int execOpenRelics(CommandContext<CommandSourceStack> ctx) {
        if (!(ctx.getSource().getEntity() instanceof ServerPlayer sp)) return 0;
        com.leif.mcstockmarket.network.ModNetwork.syncToPlayer(sp, true, com.leif.mcstockmarket.network.ModNetwork.TAB_RELIC_BAR);
        return 1;
    }

    private static int execOpenNewspaper(CommandContext<CommandSourceStack> ctx) {
        if (!(ctx.getSource().getEntity() instanceof ServerPlayer sp)) return 0;
        if (countItem(sp.getInventory(), com.leif.mcstockmarket.registry.ModItems.DAILY_NEWSPAPER.get()) == 0) {
            ItemStack paper = new ItemStack(com.leif.mcstockmarket.registry.ModItems.DAILY_NEWSPAPER.get(), 1);
            if (!sp.getInventory().add(paper)) {
                sp.drop(paper, false);
            }
        }
        com.leif.mcstockmarket.network.ModNetwork.syncToPlayer(sp, true, com.leif.mcstockmarket.network.ModNetwork.TAB_NEWSPAPER);
        return 1;
    }

    private static int execAdminBlackMarket(CommandContext<CommandSourceStack> ctx) {
        net.minecraft.server.level.ServerLevel level = ctx.getSource().getLevel();
        net.minecraft.world.phys.Vec3 pos = ctx.getSource().getPosition();
        var trader = com.leif.mcstockmarket.events.BlackMarketHandler.spawnBlackMarketTrader(level, pos);
        if (trader == null) return 0;
        ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.admin.blackmarket"), true);
        return 1;
    }

    private static int execAdminMacro(CommandContext<CommandSourceStack> ctx) {
        String raw = StringArgumentType.getString(ctx, "season");
        com.leif.mcstockmarket.core.MacroSeason season = com.leif.mcstockmarket.core.MacroSeason.byId(raw);
        MinecraftServer server = ctx.getSource().getServer();
        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketEngine engine = data.getEngine();
        long curDay = engine.getMarketTick() / MarketEngine.TICKS_PER_DAY;
        engine.setMacroSeason(season, curDay);
        data.setDirty();
        com.leif.mcstockmarket.network.ModNetwork.syncAllOnlinePlayers(server);
        Component msg = Component.translatable("news.mc_stock_market.macro_shift",
                Component.translatable(season.getNameTranslationKey()),
                Component.translatable(season.getDescTranslationKey()));
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            p.sendSystemMessage(msg);
        }
        ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.admin.macro",
                Component.translatable(season.getNameTranslationKey())), true);
        return 1;
    }

    private static int execOpenBoard(CommandContext<CommandSourceStack> ctx) {
        if (!(ctx.getSource().getEntity() instanceof ServerPlayer sp)) return 0;
        com.leif.mcstockmarket.network.ModNetwork.syncToPlayer(sp, true,
                com.leif.mcstockmarket.network.ModNetwork.TAB_BOARD_MEETING);
        return 1;
    }

    private static int execAdminOpenMarket(CommandContext<CommandSourceStack> ctx) {
        MinecraftServer server = ctx.getSource().getServer();
        StockMarketSavedData data = StockMarketSavedData.get(server);
        long worldDay = server.overworld().getDayTime() / 24000L;
        MarketTickHandler.triggerMorningMarketOpen(server, data, EngineConfig.fromModConfig(), worldDay);
        ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.admin.open"), true);
        return 1;
    }

    private static int execAdminCloseMarket(CommandContext<CommandSourceStack> ctx) {
        MinecraftServer server = ctx.getSource().getServer();
        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketTickHandler.triggerEveningMarketClose(server, data, EngineConfig.fromModConfig());
        ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.admin.close"), true);
        return 1;
    }

    private static int execAdminBoard(CommandContext<CommandSourceStack> ctx) {
        Optional<StockId> opt = StockId.fromCode(StringArgumentType.getString(ctx, "code"));
        if (opt.isEmpty() || opt.get() == StockId.ETF) {
            ctx.getSource().sendFailure(Component.translatable("msg.mc_stock_market.unknown_stock"));
            return 0;
        }
        MinecraftServer server = ctx.getSource().getServer();
        StockMarketSavedData data = StockMarketSavedData.get(server);
        var prop = com.leif.mcstockmarket.core.BoardVotingService.forceCreateProposal(
                data.getEngine(), opt.get(), null);
        data.setDirty();
        com.leif.mcstockmarket.network.ModNetwork.syncAllOnlinePlayers(server);
        if (prop != null) {
            Component msg = Component.translatable("news.mc_stock_market.board_convened",
                    prop.getStockId().getCode(),
                    Component.translatable("gui.mc_stock_market.board.kind." + prop.getKind().getCode(),
                            prop.getStockId().getCode()));
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                p.sendSystemMessage(msg);
            }
        }
        ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.admin.board", opt.get().getCode()), true);
        return 1;
    }

    private static int execAdminSetDirector(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
        Optional<StockId> opt = StockId.fromCode(StringArgumentType.getString(ctx, "code"));
        if (opt.isEmpty()) {
            ctx.getSource().sendFailure(Component.translatable("msg.mc_stock_market.unknown_stock"));
            return 0;
        }
        MinecraftServer server = ctx.getSource().getServer();
        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketEngine engine = data.getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        PlayerAccount acc = engine.getOrCreateAccount(target.getUUID(), target.getName().getString(), cfg);
        double price = Math.max(10.0, engine.getStock(opt.get()).getPrice());
        int needShares = Math.max(cfg.boardDirectorMinShares, (int) Math.ceil(cfg.boardDirectorMinValueCr / price) + 10);
        int cur = acc.getTotalShares(opt.get());
        if (cur < needShares) {
            acc.addShareLot(opt.get(), needShares - cur, price, 0L);
        }
        data.setDirty();
        com.leif.mcstockmarket.network.ModNetwork.syncToPlayer(target, false, -1);
        ctx.getSource().sendSuccess(() -> Component.translatable("cmd.mc_stock_market.admin.setdirector",
                target.getName().getString(), opt.get().getCode(), needShares), true);
        return 1;
    }
}
