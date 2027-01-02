package com.leif.mcstockmarket.network;

import com.leif.mcstockmarket.MCStockMarket;
import com.leif.mcstockmarket.ModConfig;
import com.leif.mcstockmarket.client.ClientHooks;
import com.leif.mcstockmarket.commands.StockCommand;
import com.leif.mcstockmarket.core.Candle;
import com.leif.mcstockmarket.core.CorporateOrderService;
import com.leif.mcstockmarket.core.EarningsService;
import com.leif.mcstockmarket.core.EngineConfig;
import com.leif.mcstockmarket.core.FinanceService;
import com.leif.mcstockmarket.core.FxPair;
import com.leif.mcstockmarket.core.FxPoolState;
import com.leif.mcstockmarket.core.FxPosition;
import com.leif.mcstockmarket.core.LeveragedPosition;
import com.leif.mcstockmarket.core.LimitOrder;
import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.PlayerAccount;
import com.leif.mcstockmarket.core.StockId;
import com.leif.mcstockmarket.core.StockState;
import com.leif.mcstockmarket.core.TradeRecord;
import com.leif.mcstockmarket.data.StockMarketSavedData;
import com.leif.mcstockmarket.events.BrokerVillagerHandler;
import com.leif.mcstockmarket.events.IgsSecurityHandler;
import com.leif.mcstockmarket.events.MajorShareholderHandler;
import com.leif.mcstockmarket.events.MarketTickHandler;
import com.leif.mcstockmarket.events.WorldEventListener;
import com.leif.mcstockmarket.item.RelicHelper;
import com.leif.mcstockmarket.item.StockCertificateItem;
import com.leif.mcstockmarket.core.VendingMarketService;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class ModNetwork {
    public static final int CLIENT_HISTORY_LIMIT = 40;
    public static final int SCREEN_FX = 10;
    public static final int SCREEN_LOAN = 11;
    public static final int SCREEN_POSITIONS = 12;
    public static final int SCREEN_VENDING = 13;
    public static final int SCREEN_BROKER = 14;
    public static final int SCREEN_ONLINE_SHOP = 15;
    public static final int TAB_RELIC_BAR = 16;
    public static final int TAB_BLACK_MARKET = 17;
    public static final int TAB_NEWSPAPER = 18;
    public static final int TAB_BOARD_MEETING = 19;
    public static final int TAB_REDSTONE_SENSOR = 20;
    public static final int SCREEN_BANK = SCREEN_FX;

    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(MCStockMarket.MOD_ID).versioned("6");
        registrar.playToClient(MarketSyncPayload.TYPE, MarketSyncPayload.STREAM_CODEC, ModNetwork::handleSyncClient);
        registrar.playToClient(MarketToastPayload.TYPE, MarketToastPayload.STREAM_CODEC, ModNetwork::handleToastClient);
        registrar.playToClient(GuiFeedbackPayload.TYPE, GuiFeedbackPayload.STREAM_CODEC, ModNetwork::handleGuiFeedbackClient);
        registrar.playToClient(CertificateUnsealPayload.TYPE, CertificateUnsealPayload.STREAM_CODEC, ModNetwork::handleCertificateUnsealClient);
        registrar.playToClient(LedBoardOpenPayload.TYPE, LedBoardOpenPayload.STREAM_CODEC, ModNetwork::handleLedBoardOpenClient);
        registrar.playToClient(ParcelUnboxPayload.TYPE, ParcelUnboxPayload.STREAM_CODEC, ModNetwork::handleParcelUnboxClient);
        registrar.playToServer(TradeActionPayload.TYPE, TradeActionPayload.STREAM_CODEC, ModNetwork::handleTradeActionServer);
        registrar.playToServer(LedBoardUpdatePayload.TYPE, LedBoardUpdatePayload.STREAM_CODEC, ModNetwork::handleLedBoardUpdateServer);
        registrar.playToServer(ParcelClaimPayload.TYPE, ParcelClaimPayload.STREAM_CODEC, ModNetwork::handleParcelClaimServer);
    }

    private static void handleSyncClient(MarketSyncPayload payload, IPayloadContext ctx) {
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) {
            ctx.enqueueWork(() -> ClientHooks.handleMarketSync(payload.snapshot(), payload.openScreen(), payload.initialTab()));
        }
    }

    private static void handleToastClient(MarketToastPayload payload, IPayloadContext ctx) {
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) {
            ctx.enqueueWork(() -> ClientHooks.showToast(payload.titleKey(), payload.bodyText(), payload.warning()));
        }
    }

    private static void handleGuiFeedbackClient(GuiFeedbackPayload payload, IPayloadContext ctx) {
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) {
            ctx.enqueueWork(() -> ClientHooks.showGuiFeedback(payload.message(), payload.success()));
        }
    }

    private static void handleCertificateUnsealClient(CertificateUnsealPayload payload, IPayloadContext ctx) {
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) {
            ctx.enqueueWork(() -> ClientHooks.openCertificateUnseal(
                    payload.isBond(), payload.stockCode(), payload.shares(), payload.valueCr(), payload.rarityTier()));
        }
    }

    private static void handleLedBoardOpenClient(LedBoardOpenPayload payload, IPayloadContext ctx) {
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) {
            ctx.enqueueWork(() -> ClientHooks.openLedBoardConfig(
                    payload.pos(), payload.displayMode(), payload.target(),
                    payload.alertMode(), payload.threshold(), payload.currentPrice()));
        }
    }

    private static void handleParcelUnboxClient(ParcelUnboxPayload payload, IPayloadContext ctx) {
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) {
            ctx.enqueueWork(() -> ClientHooks.openParcelUnbox(
                    payload.handOrdinal(), payload.items(), payload.totalPaidCr(), payload.shippingRefundCr()));
        }
    }

    private static void handleLedBoardUpdateServer(LedBoardUpdatePayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            if (!player.level().isLoaded(payload.pos())) return;
            if (player.blockPosition().distSqr(payload.pos()) > 256.0) return;
            if (player.level().getBlockEntity(payload.pos()) instanceof com.leif.mcstockmarket.block.StockLedBoardBlockEntity be) {
                be.applyWallConfig(player, payload.displayMode(), payload.target(),
                        payload.alertMode(), payload.threshold(), payload.autoThreshold());
            }
        });
    }

    private static void handleParcelClaimServer(ParcelClaimPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            net.minecraft.world.InteractionHand hand = payload.handOrdinal() == 1
                    ? net.minecraft.world.InteractionHand.OFF_HAND
                    : net.minecraft.world.InteractionHand.MAIN_HAND;
            ItemStack parcel = player.getItemInHand(hand);
            if (!parcel.is(com.leif.mcstockmarket.registry.ModItems.EXPRESS_PARCEL.get())) {
                hand = (hand == net.minecraft.world.InteractionHand.MAIN_HAND)
                        ? net.minecraft.world.InteractionHand.OFF_HAND
                        : net.minecraft.world.InteractionHand.MAIN_HAND;
                parcel = player.getItemInHand(hand);
                if (!parcel.is(com.leif.mcstockmarket.registry.ModItems.EXPRESS_PARCEL.get())) return;
            }
            var pd = parcel.get(com.leif.mcstockmarket.registry.ModDataComponents.PARCEL_DATA.get());
            if (pd == null || pd.items().isEmpty()) return;

            // Consume the 1-slot parcel first (freeing its slot), then unpack every consolidated item!
            parcel.shrink(1);
            int totalTypes = 0;
            int totalCount = 0;
            for (var entry : pd.items()) {
                Item item = resolveItem(entry.itemId());
                if (item == Items.AIR || entry.count() <= 0) continue;
                totalTypes++;
                totalCount += entry.count();
                int remaining = entry.count();
                int maxStack = Math.max(1, item.getDefaultMaxStackSize());
                while (remaining > 0) {
                    int batch = Math.min(remaining, maxStack);
                    ItemStack reward = new ItemStack(item, batch);
                    if (!player.getInventory().add(reward)) {
                        player.drop(reward, false);
                    }
                    remaining -= batch;
                }
            }
            player.inventoryMenu.broadcastChanges();
            player.containerMenu.broadcastChanges();
            player.level().playSound(null, player.blockPosition(),
                    SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1.3f);
            if (totalTypes == 1) {
                var first = pd.items().get(0);
                Item firstItem = resolveItem(first.itemId());
                player.sendSystemMessage(Component.translatable("msg.mc_stock_market.parcel.claimed",
                        firstItem.getDescription(), first.count()));
            } else {
                player.sendSystemMessage(Component.translatable("msg.mc_stock_market.parcel.claimed_multi",
                        totalTypes, totalCount));
            }
        });
    }

    public static void sendToast(ServerPlayer player, String titleKey, String bodyText, boolean warning) {
        PacketDistributor.sendToPlayer(player, new MarketToastPayload(titleKey, bodyText, warning));
    }

    /**
     * Sends prominent in-GUI feedback banner (visible directly inside Stock/FX/Loan screens!)
     * PLUS chat log + subtle audio cue on error.
     */
    public static void sendFeedback(ServerPlayer player, Component message, boolean success) {
        PacketDistributor.sendToPlayer(player, new GuiFeedbackPayload(message, success));
        player.sendSystemMessage(message);
        if (!success) {
            player.level().playSound(null, player.blockPosition(),
                    SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.55f, 1.0f);
        }
    }

    public static void syncToPlayer(ServerPlayer player, boolean openScreen, int initialTab) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        CompoundTag snapshot = buildSnapshotForPlayer(server, player);
        PacketDistributor.sendToPlayer(player, new MarketSyncPayload(snapshot, openScreen, initialTab));
    }

    public static void syncToPlayerWithBlackMarket(ServerPlayer player, net.minecraft.world.entity.npc.WanderingTrader trader) {
        syncToPlayerWithBlackMarket(player, trader, true);
    }

    public static void syncToPlayerWithBlackMarket(ServerPlayer player, net.minecraft.world.entity.npc.WanderingTrader trader, boolean openScreen) {
        MinecraftServer server = player.getServer();
        if (server == null || trader == null) return;
        CompoundTag snapshot = buildSnapshotForPlayer(server, player);
        snapshot.put("black_market", com.leif.mcstockmarket.events.BlackMarketHandler.serializeOffersForSync(trader));
        PacketDistributor.sendToPlayer(player, new MarketSyncPayload(snapshot, openScreen, TAB_BLACK_MARKET));
    }

    public static void syncToPlayerWithRedstoneSensor(ServerPlayer player, net.minecraft.core.BlockPos pos,
                                                      String stockCode, String mode, double threshold, int power) {
        MinecraftServer server = player.getServer();
        if (server == null || pos == null) return;
        CompoundTag snapshot = buildSnapshotForPlayer(server, player);
        CompoundTag s = new CompoundTag();
        s.putLong("pos", pos.asLong());
        s.putString("stock", stockCode != null ? stockCode : "DSM");
        s.putString("mode", mode != null ? mode : "ABOVE");
        s.putDouble("threshold", threshold);
        s.putInt("power", power);
        snapshot.put("redstone_sensor", s);
        PacketDistributor.sendToPlayer(player, new MarketSyncPayload(snapshot, true, TAB_REDSTONE_SENSOR));
    }

    public static void syncAllOnlinePlayers(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            syncToPlayer(player, false, 0);
        }
    }

    public static Item itemForSupply(StockId id) {
        return switch (id) {
            case DSM -> Items.IRON_INGOT;
            case IGS -> Items.ARROW;
            case BKC -> Items.STONE_BRICKS;
            case EEX -> Items.ENDER_PEARL;
            case VAG -> Items.WHEAT;
            case RST -> Items.REDSTONE_BLOCK;
            case ETF -> Items.EMERALD;
        };
    }

    public static CompoundTag buildSnapshotForPlayer(MinecraftServer server, ServerPlayer player) {
        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketEngine engine = data.getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        PlayerAccount acc = engine.getOrCreateAccount(player.getUUID(), player.getName().getString(), cfg);
        acc.checkDailyReset(engine.getMarketTick() / MarketEngine.TICKS_PER_DAY);

        int online = Math.max(1, server.getPlayerCount());
        MarketEngine.AdaptiveMode mode = engine.resolveAdaptiveMode(online, cfg);

        CompoundTag root = new CompoundTag();
        root.putLong("market_tick", engine.getMarketTick());
        root.putInt("cycle_count", engine.getCycleCount());
        root.putInt("settlement_ticks", cfg.candlePeriodTicks);
        root.putInt("realtime_ticks", cfg.realtimeTickTicks);
        root.putInt("candle_ticks", cfg.candlePeriodTicks);
        root.putInt("earnings_period_days", cfg.earningsPeriodDays);
        root.putLong("last_earnings_day", engine.getLastEarningsDay());
        root.putInt("breaker_remaining", engine.getCircuitBreakerRemainingCycles());
        root.putString("adaptive_mode", mode.name());
        root.putString("hot_stock", engine.getHotStock().getCode());
        root.putString("cold_stock", engine.getColdStock().getCode());
        root.putString("headline", engine.getLatestHeadline());
        ListTag headlinesTag = new ListTag();
        for (String h : engine.getRecentHeadlines()) {
            headlinesTag.add(net.minecraft.nbt.StringTag.valueOf(h));
        }
        root.put("recent_headlines", headlinesTag);
        root.putBoolean("cn_colors", ModConfig.isCnColorScheme());

        // Account summary (include FX position unrealized PnL too)
        double fxUnreal = 0.0;
        for (FxPosition fp : acc.getFxPositions()) {
            fxUnreal += fp.computeUnrealizedPnl(engine.getFxPool(fp.getPair()).getCurrentSpotRate(cfg));
        }
        root.putDouble("balance", acc.getBalance());
        root.putDouble("realized_pnl", acc.getRealizedPnl());
        root.putDouble("portfolio_value", acc.getPortfolioMarketValue(engine.getStocks()));
        root.putDouble("unrealized_pnl", acc.getUnrealizedPnl(engine.getStocks()) + fxUnreal);
        root.putInt("rank_ordinal", acc.getRank().ordinal());
        root.putLong("penalty_rem_ticks", Math.max(0L, acc.getPenaltyTaxUntilTick() - engine.getMarketTick()));

        // Loan summary
        root.putDouble("loan_principal", acc.getLoan().getPrincipal());
        root.putDouble("loan_interest", acc.getLoan().getAccruedInterest());
        root.putLong("loan_due_tick", acc.getLoan().getDueTick());
        root.putBoolean("loan_overdue", acc.getLoan().isOverdue(engine.getMarketTick()));
        root.putDouble("loan_limit", Math.max(cfg.baseLoanLimit, acc.getRank().getLoanLimit()));

        // Inventory gem counts for FX UI
        root.putInt("inv_emerald", StockCommand.countItem(player.getInventory(), Items.EMERALD));
        root.putInt("inv_diamond", StockCommand.countItem(player.getInventory(), Items.DIAMOND));
        root.putInt("inv_netherite", StockCommand.countItem(player.getInventory(), Items.NETHERITE_INGOT));

        // Stocks (7)
        ListTag stockList = new ListTag();
        for (StockId id : StockId.values()) {
            StockState s = engine.getStock(id);
            CorporateOrderService.SupplySpec spec = CorporateOrderService.getOrderSpec(id);
            CompoundTag st = new CompoundTag();
            st.putString("code", id.getCode());
            st.putDouble("price", s.getPrice());
            st.putDouble("prev_price", s.getPrevPrice());
            st.putBoolean("st", s.isStStatus());
            st.putInt("shares", acc.getTotalShares(id));
            st.putInt("unlocked", acc.getUnlockedShares(id, engine.getMarketTick()));
            st.putDouble("avg_cost", acc.getAverageCost(id));
            st.putLong("lock_sec", acc.getRemainingLockTicks(id, engine.getMarketTick()) / 20L);
            st.putBoolean("major", acc.isMajorShareholder(id, s.getPrice(), engine.getMarketTick()));
            st.putInt("supply_used", acc.getDailySupplyDeliveries(id));
            st.putInt("supply_max", CorporateOrderService.MAX_DAILY_DELIVERIES_PER_STOCK);
            st.putInt("supply_req", spec.requiredQty());
            st.putDouble("supply_reward", spec.rewardCr());
            st.putInt("supply_have", id.isIndexFund() ? 0 : StockCommand.countItem(player.getInventory(), itemForSupply(id)));
            st.put("candles", encodeCandles(s.getRecentHistory(CLIENT_HISTORY_LIMIT)));
            stockList.add(st);
        }
        root.put("stocks", stockList);

        // FX Pools (3)
        ListTag fxList = new ListTag();
        for (FxPair pair : FxPair.values()) {
            FxPoolState pool = engine.getFxPool(pair);
            CompoundTag ft = new CompoundTag();
            ft.putString("pair", pair.name());
            ft.putString("code", pair.getCode());
            ft.putString("alias", pair.getAlias());
            ft.putBoolean("enabled", cfg.isPairEnabled(pair));
            ft.putDouble("spot", pool.getCurrentSpotRate(cfg));
            ft.putDouble("bid", pool.getCurrentBidRate(cfg));
            ft.putDouble("ask", pool.getCurrentAskRate(cfg));
            ft.putDouble("spread", pool.getSpreadPercent(cfg));
            ft.putDouble("change24h", pool.getChange24hPercent(cfg));
            ft.putString("level_key", pool.getLiquidityLevel().getTranslationKey());
            ft.putInt("daily_used", acc.getDailyFxDeposited(pair));
            ft.putInt("daily_cap", cfg.getDailySoftCap(pair));
            ft.put("candles", encodeCandles(pool.getRecentHistory(CLIENT_HISTORY_LIMIT)));
            fxList.add(ft);
        }
        root.put("fx_pools", fxList);

        // Limit Orders
        ListTag ordersList = new ListTag();
        for (LimitOrder o : acc.getOrders()) {
            CompoundTag ot = new CompoundTag();
            ot.putString("id", o.getOrderId().toString());
            ot.putString("code", o.getStockId().getCode());
            ot.putString("type", o.getType().name());
            ot.putDouble("target", o.getTargetPrice());
            ot.putInt("shares", o.getShares());
            ordersList.add(ot);
        }
        root.put("orders", ordersList);

        // Stock Leveraged / Short Positions
        ListTag levList = new ListTag();
        for (LeveragedPosition p : acc.getLeveragedPositions()) {
            CompoundTag lt = new CompoundTag();
            lt.putString("id", p.getPositionId().toString());
            lt.putString("code", p.getStockId().getCode());
            lt.putBoolean("short", p.isShort());
            lt.putInt("shares", p.getShares());
            lt.putInt("leverage", p.getLeverage());
            lt.putDouble("entry", p.getEntryPrice());
            lt.putDouble("margin", p.getMargin());
            lt.putDouble("pnl", p.computeUnrealizedPnl(engine.getStock(p.getStockId()).getPrice()));
            levList.add(lt);
        }
        root.put("leveraged", levList);

        // FX Leveraged / Short Positions
        ListTag fxPosList = new ListTag();
        for (FxPosition p : acc.getFxPositions()) {
            double curSpot = engine.getFxPool(p.getPair()).getCurrentSpotRate(cfg);
            CompoundTag ft = new CompoundTag();
            ft.putString("id", p.getPositionId().toString());
            ft.putString("pair_code", p.getPair().getCode());
            ft.putString("pair_alias", p.getPair().getAlias());
            ft.putBoolean("short", p.isShort());
            ft.putInt("units", p.getUnits());
            ft.putInt("leverage", p.getLeverage());
            ft.putDouble("entry", p.getEntryRate());
            ft.putDouble("current", curSpot);
            ft.putDouble("margin", p.getMargin());
            ft.putDouble("pnl", p.computeUnrealizedPnl(curSpot));
            fxPosList.add(ft);
        }
        root.put("fx_positions", fxPosList);

        // Recent Trades
        ListTag tradesList = new ListTag();
        for (TradeRecord tr : acc.getRecentTrades()) {
            CompoundTag tt = new CompoundTag();
            tt.putString("action", tr.action());
            tt.putString("symbol", tr.symbol());
            tt.putInt("qty", tr.quantity());
            tt.putDouble("price", tr.unitPrice());
            tt.putDouble("total", tr.totalCr());
            tt.putDouble("pnl", tr.realizedPnl());
            tradesList.add(tt);
        }
        root.put("trades", tradesList);

        // v1.7.0 Relics, IGS Security, Broker Desk & Dual-Mode CR Vending Market
        root.putBoolean("has_abacus", RelicHelper.hasGoldenAbacus(player));
        root.putBoolean("has_watch", RelicHelper.hasInsiderPocketWatch(player));
        root.putInt("active_igs_guards", IgsSecurityHandler.countActiveGuards(server, player.getUUID()));
        root.putBoolean("igs_major", acc.isMajorShareholder(StockId.IGS, engine.getStock(StockId.IGS).getPrice(), engine.getMarketTick()));

        int cdRem = acc.getLastBrokerTipCycle() >= 0
                ? Math.max(0, BrokerVillagerHandler.TIP_COOLDOWN_CYCLES - (engine.getCycleCount() - acc.getLastBrokerTipCycle()))
                : 0;
        root.putInt("broker_tip_cd", cdRem);
        BrokerVillagerHandler.ActivePlayerTip activeTip = BrokerVillagerHandler.getActiveTip(player.getUUID(), engine.getCycleCount());
        if (activeTip != null) {
            int remCycles = Math.max(1, activeTip.targetCycle() - engine.getCycleCount());
            int etaSec = Math.max(1, (remCycles * cfg.candlePeriodTicks) / 20);
            root.putString("broker_tip_stock", activeTip.stockCode());
            root.putBoolean("broker_tip_bull", activeTip.bullish());
            root.putBoolean("broker_tip_rumor", activeTip.aboutRumor());
            root.putBoolean("broker_tip_confirm", activeTip.confirm());
            root.putInt("broker_tip_eta_sec", etaSec);
            root.putInt("broker_tip_acc", activeTip.accuracyPct());
        } else {
            root.putString("broker_tip_stock", "");
            root.putInt("broker_tip_eta_sec", 0);
        }

        VendingMarketService vm = data.getVendingMarket();
        vm.ensureDailyRotation(engine.getMarketTick() / MarketEngine.TICKS_PER_DAY);
        root.put("vending_sells", encodeVendingOffers(vm.getDailySellOffers(), engine, player));
        root.put("vending_buys", encodeVendingOffers(vm.getDailyBuybackOffers(), engine, player));

        ListTag freeTag = new ListTag();
        for (VendingMarketService.FreeListing fl : vm.getFreeListings()) {
            CompoundTag ft = new CompoundTag();
            ft.putString("id", fl.getListingId().toString());
            ft.putString("seller_id", fl.getSellerId().toString());
            ft.putString("seller_name", fl.getSellerName());
            ft.putString("item", fl.getItemId());
            ft.putString("display", fl.getDisplayName());
            ft.putInt("count", fl.getCount());
            ft.putDouble("price", fl.getPriceCr());
            ft.putString("nbt", fl.getSerializedNbt());
            freeTag.add(ft);
        }
        root.put("vending_free", freeTag);

        ListTag onlineOrdersTag = new ListTag();
        long nowTick = engine.getMarketTick();
        for (VendingMarketService.OnlineOrder oo : vm.getPlayerPendingOrders(player.getUUID())) {
            CompoundTag ot = new CompoundTag();
            ot.putString("id", oo.getOrderId().toString());
            ot.putString("item", oo.getItemId());
            ot.putInt("count", oo.getCount());
            ot.putDouble("price", oo.getItemPriceCr());
            ot.putDouble("ship", oo.getShippingFeeCr());
            ot.putLong("rem_ticks", oo.getRemainingTicks(nowTick));
            onlineOrdersTag.add(ot);
        }
        root.put("online_orders", onlineOrdersTag);

        // v1.9.0 Macro Season, Daily Newspaper Spotlight, Wealth Leader & 3-Slot Financial Relic Bar
        long curDay = engine.getMarketTick() / MarketEngine.TICKS_PER_DAY;
        root.putString("macro_season", engine.getMacroSeason().getId());
        root.putInt("macro_days_left", engine.getMacroDaysRemaining(curDay));
        root.putInt("newspaper_edition", engine.getNewspaperEdition());
        root.putString("np_y_gain_code", engine.getYesterdayTopGainCode());
        root.putDouble("np_y_gain_price", engine.getYesterdayTopGainPrice());
        root.putDouble("np_y_gain_pct", engine.getYesterdayTopGainPct());
        root.putString("np_y_loss_code", engine.getYesterdayTopLossCode());
        root.putDouble("np_y_loss_price", engine.getYesterdayTopLossPrice());
        root.putDouble("np_y_loss_pct", engine.getYesterdayTopLossPct());
        root.putBoolean("short_sniper", acc.isShortSniperActive());

        List<VendingMarketService.DailyOffer> sells = data.getVendingMarket().getDailySellOffers();
        if (sells.size() > 0) {
            var o1 = sells.get(0);
            Item it1 = resolveItem(o1.getItemId());
            root.putString("np_spot1", (it1 != Items.AIR ? it1.getDescription().getString() : o1.getItemId())
                    + " x" + o1.getBundleQty() + " -> " + String.format("%.1f CR", o1.computeLivePrice(engine)));
        }
        if (sells.size() > 1) {
            var o2 = sells.get(Math.min(sells.size() - 1, sells.size() - 1));
            Item it2 = resolveItem(o2.getItemId());
            root.putString("np_spot2", (it2 != Items.AIR ? it2.getDescription().getString() : o2.getItemId())
                    + " x" + o2.getBundleQty() + " -> " + String.format("%.1f CR", o2.computeLivePrice(engine)));
        }
        List<VendingMarketService.DailyOffer> buys = data.getVendingMarket().getDailyBuybackOffers();
        if (!buys.isEmpty()) {
            var ob = buys.get(0);
            Item itb = resolveItem(ob.getItemId());
            root.putString("np_buyback", (itb != Items.AIR ? itb.getDescription().getString() : ob.getItemId())
                    + " x" + ob.getBundleQty() + " +" + String.format("%.1f CR", ob.computeLivePrice(engine)));
        }
        PlayerAccount richest = null;
        double maxWorth = -1.0;
        for (PlayerAccount pa : engine.getAccounts().values()) {
            double nw = pa.getTotalNetWorth(engine.getStocks());
            if (nw > maxWorth) { maxWorth = nw; richest = pa; }
        }
        if (richest != null) {
            root.putString("np_leader", "Top #1: " + richest.getLastKnownName() + " (" + String.format("%.0f CR", maxWorth) + ")");
        }

        for (int s = 0; s < StockMarketSavedData.RELIC_BAR_SLOTS; s++) {
            ItemStack stored = data.getRelicSlot(player.getUUID(), s);
            boolean eq = !stored.isEmpty();
            root.putBoolean("relic_eq_" + s, eq);
            Item expected = com.leif.mcstockmarket.item.RelicHelper.expectedItemForSlot(s);
            root.putBoolean("relic_inv_" + s, expected != null
                    && !com.leif.mcstockmarket.item.RelicHelper.findInOffhandOrInventory(player, expected).isEmpty());
            if (eq && stored.isDamageableItem()) {
                root.putInt("relic_dur_" + s, Math.max(0, stored.getMaxDamage() - stored.getDamageValue()));
                root.putInt("relic_max_" + s, stored.getMaxDamage());
            } else {
                root.putInt("relic_dur_" + s, 0);
                root.putInt("relic_max_" + s, 0);
            }
        }

        root.putBoolean("market_open", !engine.isTradingHaltedForNight(cfg));
        root.putInt("trading_day", engine.getTradingDayCount());
        root.putLong("ticks_to_transition", engine.getTicksUntilNextMarketTransition());

        // v2.0.0 Player Active Short-Term Option Contracts
        ListTag optList = new ListTag();
        for (com.leif.mcstockmarket.core.OptionContract opt : acc.getOptionContracts()) {
            CompoundTag ot = new CompoundTag();
            ot.putString("id", opt.getContractId().toString());
            ot.putString("stock", opt.getStockId().getCode());
            ot.putString("dir", opt.getDirection().name());
            ot.putString("tier", opt.getTier().name());
            ot.putString("tenor", opt.getTenor().name());
            ot.putDouble("strike", opt.getStrikePrice());
            ot.putDouble("prem", opt.getPremiumCr());
            ot.putDouble("mult", opt.getPayoutMultiplier());
            ot.putLong("exp_day", opt.getExpiryTradingDay());
            ot.putDouble("cur_price", engine.getStock(opt.getStockId()).getPrice());
            optList.add(ot);
        }
        root.put("options", optList);

        // v2.0.0 Active Board of Directors Proposals
        ListTag propList = new ListTag();
        for (com.leif.mcstockmarket.core.BoardProposal bp : engine.getActiveProposals()) {
            if (bp.isResolved()) continue;
            CompoundTag pt = new CompoundTag();
            pt.putString("id", bp.getProposalId().toString());
            pt.putString("stock", bp.getStockId().getCode());
            pt.putString("kind", bp.getKind().name());
            pt.putLong("exp_day", bp.getExpiresTradingDay());
            pt.putInt("a_w", bp.getOptionAWeight());
            pt.putInt("b_w", bp.getOptionBWeight());
            boolean eligible = acc.isBoardDirector(bp.getStockId(),
                    engine.getStock(bp.getStockId()).getPrice(), engine.getMarketTick(), cfg);
            pt.putBoolean("eligible", eligible);
            pt.putBoolean("voted", bp.hasVoted(player.getUUID()));
            propList.add(pt);
        }
        root.put("board_proposals", propList);

        com.leif.mcstockmarket.events.StockAdvancementHelper.checkWealthAndRankMilestones(player, engine, acc);
        return root;
    }

    private static ListTag encodeVendingOffers(List<VendingMarketService.DailyOffer> offers,
                                               MarketEngine engine, ServerPlayer player) {
        ListTag list = new ListTag();
        for (VendingMarketService.DailyOffer o : offers) {
            CompoundTag ot = new CompoundTag();
            ot.putString("id", o.getOfferId());
            ot.putString("item", o.getItemId());
            ot.putInt("qty", o.getBundleQty());
            ot.putString("stock", o.getLinkedStock().getCode());
            ot.putString("cat", o.getCategory().getCode());
            ot.putDouble("base", o.getBaseCr());
            ot.putDouble("live", o.computeLivePrice(engine));
            ot.putInt("rem", o.getRemainingStock());
            ot.putInt("max", o.getMaxStock());
            Item item = resolveItem(o.getItemId());
            ot.putInt("have", item != Items.AIR ? StockCommand.countItem(player.getInventory(), item) : 0);
            list.add(ot);
        }
        return list;
    }

    private static Item resolveItem(String itemId) {
        ResourceLocation rl = ResourceLocation.tryParse(itemId);
        return rl != null ? BuiltInRegistries.ITEM.get(rl) : Items.AIR;
    }

    private static ListTag encodeCandles(List<Candle> candles) {
        ListTag list = new ListTag();
        for (Candle c : candles) {
            CompoundTag ct = new CompoundTag();
            ct.putDouble("o", c.open());
            ct.putDouble("h", c.high());
            ct.putDouble("l", c.low());
            ct.putDouble("c", c.close());
            list.add(ct);
        }
        return list;
    }

    private static void handleTradeActionServer(TradeActionPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            MinecraftServer server = player.getServer();
            if (server == null) return;

            StockMarketSavedData data = StockMarketSavedData.get(server);
            MarketEngine engine = data.getEngine();
            EngineConfig cfg = EngineConfig.fromModConfig();
            PlayerAccount acc = engine.getOrCreateAccount(player.getUUID(), player.getName().getString(), cfg);
            var rankBefore = acc.getRank();
            int online = Math.max(1, server.getPlayerCount());

            switch (payload.action()) {
                case "REFRESH" -> {
                    syncToPlayer(player, false, 0);
                    return;
                }
                case "BUY_SPOT" -> {
                    Optional<StockId> idOpt = StockId.fromCode(payload.symbol());
                    if (idOpt.isEmpty()) break;
                    boolean hasAbacus = RelicHelper.hasGoldenAbacus(player);
                    if (hasAbacus) cfg.relicFeeMultiplier = RelicHelper.ABACUS_FEE_MULTIPLIER;
                    int qty = payload.quantity();
                    if (qty < 0) {
                        double unitWithTax = engine.getStock(idOpt.get()).getPrice() * (1.0 + cfg.buyTaxRate * cfg.relicFeeMultiplier);
                        qty = (int) Math.floor(acc.getBalance() / Math.max(0.01, unitWithTax));
                    }
                    MarketEngine.TradeResult res = engine.buySpot(player.getUUID(), player.getName().getString(), idOpt.get(), qty, cfg);
                    sendFeedback(player, Component.translatable(res.messageKey(), res.messageArgs()), res.success());
                    if (res.success()) {
                        if (hasAbacus) RelicHelper.consumeGoldenAbacus(player);
                        if (acc.isMajorShareholder(idOpt.get(), engine.getStock(idOpt.get()).getPrice(), engine.getMarketTick())) {
                            com.leif.mcstockmarket.events.StockAdvancementHelper.grant(player, "major_shareholder", 150.0);
                        }
                        player.level().playSound(null, player.blockPosition(),
                                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 1.1f);
                        data.setDirty();
                    }
                }
                case "SELL_SPOT" -> {
                    Optional<StockId> idOpt = StockId.fromCode(payload.symbol());
                    if (idOpt.isEmpty()) break;
                    boolean hasAbacus = RelicHelper.hasGoldenAbacus(player);
                    boolean hasTalisman = RelicHelper.hasHedgingTalisman(player);
                    if (hasAbacus) cfg.relicFeeMultiplier = RelicHelper.ABACUS_FEE_MULTIPLIER;
                    if (hasTalisman) cfg.relicSecPenaltyMultiplier = RelicHelper.TALISMAN_SEC_MULTIPLIER;
                    int qty = payload.quantity();
                    if (qty < 0) {
                        qty = acc.getUnlockedShares(idOpt.get(), engine.getMarketTick());
                    }
                    MarketEngine.TradeResult res = engine.sellSpot(player.getUUID(), player.getName().getString(), idOpt.get(), qty, false, cfg);
                    sendFeedback(player, Component.translatable(res.messageKey(), res.messageArgs()), res.success());
                    if (res.success()) {
                        if (hasAbacus) RelicHelper.consumeGoldenAbacus(player);
                        if (res.realizedPnl() > 0.01) {
                            com.leif.mcstockmarket.events.StockAdvancementHelper.grant(player, "first_profit", 50.0);
                        }
                        if (res.insiderPenaltyTriggered() && hasTalisman) {
                            com.leif.mcstockmarket.events.StockAdvancementHelper.grant(player, "clean_escape", 100.0);
                        }
                        player.level().playSound(null, player.blockPosition(),
                                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 1.25f);
                        if (res.realizedPnl() >= 300.0) {
                            MajorShareholderHandler.spawnCelebrationFirework(player);
                        }
                        if (res.insiderPenaltyTriggered()) {
                            if (hasTalisman) RelicHelper.consumeHedgingTalisman(player, 2);
                            Component alert = Component.translatable("news.mc_stock_market.sec_audit",
                                    player.getName().getString(), String.format("%.2f", res.confiscatedProfit()));
                            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                                p.sendSystemMessage(alert);
                            }
                            sendToast(player, "toast.mc_stock_market.sec_title",
                                    String.format("-%.2f CR", res.confiscatedProfit()), true);
                        }
                        data.setDirty();
                    }
                }
                case "FX_DEPOSIT" -> {
                    Optional<FxPair> pairOpt = FxPair.fromInput(payload.symbol());
                    if (pairOpt.isEmpty() || !cfg.isPairEnabled(pairOpt.get())) break;
                    FxPair pair = pairOpt.get();
                    Item item = StockCommand.itemForFxPair(pair);
                    int have = StockCommand.countItem(player.getInventory(), item);
                    int qty = payload.quantity() < 0 ? have : payload.quantity();
                    if (qty <= 0 || have < qty) {
                        sendFeedback(player, Component.translatable("msg.mc_stock_market.insufficient_gems",
                                Component.translatable(pair.getTranslationKey()), Math.max(1, qty)), false);
                        break;
                    }
                    StockCommand.removeItems(player.getInventory(), item, qty);
                    FxPoolState.FxQuote quote = engine.executeFxDeposit(player.getUUID(), player.getName().getString(),
                            pair, qty, online, cfg);
                    data.setDirty();
                    player.level().playSound(null, player.blockPosition(),
                            SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 1.0f);
                    sendFeedback(player, Component.translatable("msg.mc_stock_market.fx_deposit_ok",
                            qty, Component.translatable(pair.getTranslationKey()),
                            String.format("%.2f", quote.totalCr()), String.format("%.2f", quote.avgRatePerUnit())), true);
                }
                case "FX_WITHDRAW" -> {
                    Optional<FxPair> pairOpt = FxPair.fromInput(payload.symbol());
                    if (pairOpt.isEmpty() || !cfg.isPairEnabled(pairOpt.get())) break;
                    FxPair pair = pairOpt.get();
                    Item item = StockCommand.itemForFxPair(pair);
                    int qty = payload.quantity();
                    if (qty < 0) {
                        int lo = 0, hi = 576;
                        while (lo < hi) {
                            int mid = (lo + hi + 1) / 2;
                            if (engine.getFxPool(pair).quoteWithdraw(mid, cfg).totalCr() <= acc.getBalance()
                                    && StockCommand.hasSpaceForItems(player.getInventory(), item, mid)) {
                                lo = mid;
                            } else {
                                hi = mid - 1;
                            }
                        }
                        qty = lo;
                    }
                    if (qty <= 0) {
                        sendFeedback(player, Component.translatable("msg.mc_stock_market.insufficient_balance",
                                String.format("%.2f", engine.getFxPool(pair).getCurrentAskRate(cfg)),
                                String.format("%.2f", acc.getBalance())), false);
                        break;
                    }
                    if (!StockCommand.hasSpaceForItems(player.getInventory(), item, qty)) {
                        sendFeedback(player, Component.translatable("msg.mc_stock_market.inventory_full", qty), false);
                        break;
                    }
                    FxPoolState.FxQuote preview = engine.getFxPool(pair).quoteWithdraw(qty, cfg);
                    FxPoolState.FxQuote executed = engine.executeFxWithdraw(player.getUUID(), player.getName().getString(),
                            pair, qty, cfg);
                    if (executed == null) {
                        sendFeedback(player, Component.translatable("msg.mc_stock_market.insufficient_balance",
                                String.format("%.2f", preview.totalCr()), String.format("%.2f", acc.getBalance())), false);
                        break;
                    }
                    StockCommand.giveItems(player.getInventory(), item, qty);
                    data.setDirty();
                    player.level().playSound(null, player.blockPosition(),
                            SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7f, 1.1f);
                    sendFeedback(player, Component.translatable("msg.mc_stock_market.fx_withdraw_ok",
                            String.format("%.2f", executed.totalCr()),
                            qty, Component.translatable(pair.getTranslationKey()),
                            String.format("%.2f", executed.avgRatePerUnit())), true);
                }
                default -> handleExtendedAction(server, player, data, payload, cfg);
            }
            MarketTickHandler.checkRankPromotion(player, rankBefore, acc.getRank());
            syncToPlayer(player, false, 0);
        });
    }

    private static void handleExtendedAction(MinecraftServer server, ServerPlayer player,
                                             StockMarketSavedData data, TradeActionPayload payload, EngineConfig cfg) {
        MarketEngine engine = data.getEngine();
        PlayerAccount acc = engine.getOrCreateAccount(player.getUUID(), player.getName().getString(), cfg);
        double realizedBefore = acc.getRealizedPnl();
        FinanceService.ActionResult res = null;

        switch (payload.action()) {
            case "LOAN_BORROW" -> {
                double limit = FinanceService.getCreditLimit(acc, cfg);
                double avail = Math.max(0.0, limit - acc.getLoan().getPrincipal());
                double amt = payload.quantity() < 0 ? avail : payload.quantity();
                res = FinanceService.borrowLoan(engine, player.getUUID(), player.getName().getString(), amt, cfg);
            }
            case "LOAN_REPAY" -> {
                double amt = payload.quantity() < 0 ? 0.0 : payload.quantity();
                res = FinanceService.repayLoan(engine, player.getUUID(), player.getName().getString(), amt, cfg);
                if (res.success() && !acc.getLoan().hasDebt()) {
                    com.leif.mcstockmarket.events.StockAdvancementHelper.grant(player, "loan_repaid", 80.0);
                }
            }
            case "PLACE_ORDER" -> {
                Optional<StockId> idOpt = StockId.fromCode(payload.symbol());
                if (idOpt.isEmpty()) return;
                LimitOrder.OrderType type = payload.auxInt() == 1
                        ? LimitOrder.OrderType.STOP_LOSS : LimitOrder.OrderType.TAKE_PROFIT;
                int qty = payload.quantity() < 0 ? acc.getTotalShares(idOpt.get()) : payload.quantity();
                res = FinanceService.placeLimitOrder(
                        engine, player.getUUID(), player.getName().getString(),
                        idOpt.get(), type, payload.auxValue(), qty, cfg);
            }
            case "CANCEL_ORDER" -> {
                try {
                    UUID oid = UUID.fromString(payload.symbol());
                    boolean ok = FinanceService.cancelLimitOrder(engine, player.getUUID(), oid);
                    if (ok) {
                        sendFeedback(player, Component.translatable("msg.mc_stock_market.order_cancelled"), true);
                        data.setDirty();
                    }
                } catch (IllegalArgumentException ignored) {}
            }
            case "OPEN_MARGIN", "OPEN_SHORT" -> {
                Optional<StockId> idOpt = StockId.fromCode(payload.symbol());
                if (idOpt.isEmpty()) return;
                boolean hasAbacus = RelicHelper.hasGoldenAbacus(player);
                if (hasAbacus) cfg.relicFeeMultiplier = RelicHelper.ABACUS_FEE_MULTIPLIER;
                boolean isShort = "OPEN_SHORT".equals(payload.action());
                int lev = Math.max(1, payload.auxInt());
                int qty = payload.quantity();
                if (qty < 0) {
                    double price = engine.getStock(idOpt.get()).getPrice();
                    double unitReq = (price / lev) + (price * cfg.buyTaxRate * cfg.relicFeeMultiplier);
                    qty = (int) Math.floor(acc.getBalance() / Math.max(0.01, unitReq));
                }
                res = FinanceService.openLeveragedPosition(
                        engine, player.getUUID(), player.getName().getString(),
                        idOpt.get(), isShort, qty, lev, cfg);
                if (res.success() && hasAbacus) RelicHelper.consumeGoldenAbacus(player);
            }
            case "CLOSE_MARGIN" -> {
                try {
                    boolean hasAbacus = RelicHelper.hasGoldenAbacus(player);
                    if (hasAbacus) cfg.relicFeeMultiplier = RelicHelper.ABACUS_FEE_MULTIPLIER;
                    UUID pid = UUID.fromString(payload.symbol());
                    boolean wasShort = acc.getLeveragedPositions().stream().anyMatch(p -> p.getPositionId().equals(pid) && p.isShort());
                    int lev = acc.getLeveragedPositions().stream().filter(p -> p.getPositionId().equals(pid))
                            .mapToInt(com.leif.mcstockmarket.core.LeveragedPosition::getLeverage).findFirst().orElse(1);
                    res = FinanceService.closeLeveragedPosition(
                            engine, player.getUUID(), player.getName().getString(), pid, cfg);
                    if (res.success()) {
                        if (hasAbacus) RelicHelper.consumeGoldenAbacus(player);
                        double gain = acc.getRealizedPnl() - realizedBefore;
                        if (gain > 0.01) com.leif.mcstockmarket.events.StockAdvancementHelper.grant(player, "first_profit", 50.0);
                        if (wasShort && gain >= 500.0) com.leif.mcstockmarket.events.StockAdvancementHelper.grant(player, "short_hunter", 150.0);
                        if (lev >= 3 && gain >= 1000.0) com.leif.mcstockmarket.events.StockAdvancementHelper.grant(player, "leverage_master", 200.0);
                        if (gain >= 300.0) {
                            MajorShareholderHandler.spawnCelebrationFirework(player);
                        }
                    }
                } catch (IllegalArgumentException ignored) {}
            }
            case "CLOSE_ALL_MARGIN" -> {
                boolean hasAbacus = RelicHelper.hasGoldenAbacus(player);
                if (hasAbacus) cfg.relicFeeMultiplier = RelicHelper.ABACUS_FEE_MULTIPLIER;
                boolean hadShort = acc.getLeveragedPositions().stream().anyMatch(com.leif.mcstockmarket.core.LeveragedPosition::isShort);
                int maxLev = acc.getLeveragedPositions().stream()
                        .mapToInt(com.leif.mcstockmarket.core.LeveragedPosition::getLeverage).max().orElse(1);
                res = FinanceService.closeAllLeveragedPositions(
                        engine, player.getUUID(), player.getName().getString(), cfg);
                if (res.success()) {
                    if (hasAbacus) RelicHelper.consumeGoldenAbacus(player);
                    double gain = acc.getRealizedPnl() - realizedBefore;
                    if (gain > 0.01) com.leif.mcstockmarket.events.StockAdvancementHelper.grant(player, "first_profit", 50.0);
                    if (hadShort && gain >= 500.0) com.leif.mcstockmarket.events.StockAdvancementHelper.grant(player, "short_hunter", 150.0);
                    if (maxLev >= 3 && gain >= 1000.0) com.leif.mcstockmarket.events.StockAdvancementHelper.grant(player, "leverage_master", 200.0);
                    if (gain >= 300.0) {
                        MajorShareholderHandler.spawnCelebrationFirework(player);
                    }
                }
            }
            case "OPEN_FX_LONG", "OPEN_FX_SHORT" -> {
                Optional<FxPair> pairOpt = FxPair.fromInput(payload.symbol());
                if (pairOpt.isEmpty()) return;
                boolean hasAbacus = RelicHelper.hasGoldenAbacus(player);
                if (hasAbacus) cfg.relicFeeMultiplier = RelicHelper.ABACUS_FEE_MULTIPLIER;
                boolean isShort = "OPEN_FX_SHORT".equals(payload.action());
                int lev = Math.max(1, payload.auxInt());
                int qty = payload.quantity();
                if (qty < 0) {
                    double spot = engine.getFxPool(pairOpt.get()).getCurrentSpotRate(cfg);
                    double unitReq = (spot / lev) + (spot * 0.002 * cfg.relicFeeMultiplier);
                    qty = (int) Math.floor(acc.getBalance() / Math.max(0.01, unitReq));
                }
                res = FinanceService.openFxPosition(
                        engine, player.getUUID(), player.getName().getString(),
                        pairOpt.get(), isShort, qty, lev, cfg);
                if (res.success()) {
                    if (hasAbacus) RelicHelper.consumeGoldenAbacus(player);
                    com.leif.mcstockmarket.events.StockAdvancementHelper.grant(player, "fx_arbitrage", 60.0);
                }
            }
            case "CLOSE_FX_POS" -> {
                try {
                    boolean hasAbacus = RelicHelper.hasGoldenAbacus(player);
                    if (hasAbacus) cfg.relicFeeMultiplier = RelicHelper.ABACUS_FEE_MULTIPLIER;
                    UUID pid = UUID.fromString(payload.symbol());
                    res = FinanceService.closeFxPosition(
                            engine, player.getUUID(), player.getName().getString(), pid, cfg);
                    if (res.success()) {
                        if (hasAbacus) RelicHelper.consumeGoldenAbacus(player);
                        com.leif.mcstockmarket.events.StockAdvancementHelper.grant(player, "fx_arbitrage", 60.0);
                        if ((acc.getRealizedPnl() - realizedBefore) >= 300.0) {
                            MajorShareholderHandler.spawnCelebrationFirework(player);
                        }
                    }
                } catch (IllegalArgumentException ignored) {}
            }
            case "CLOSE_ALL_FX_POS" -> {
                boolean hasAbacus = RelicHelper.hasGoldenAbacus(player);
                if (hasAbacus) cfg.relicFeeMultiplier = RelicHelper.ABACUS_FEE_MULTIPLIER;
                res = FinanceService.closeAllFxPositions(
                        engine, player.getUUID(), player.getName().getString(), cfg);
                if (res.success()) {
                    if (hasAbacus) RelicHelper.consumeGoldenAbacus(player);
                    if ((acc.getRealizedPnl() - realizedBefore) >= 300.0) {
                        MajorShareholderHandler.spawnCelebrationFirework(player);
                    }
                }
            }
            default -> handlePhase5Action(server, player, data, payload, cfg);
        }

        if (res != null) {
            sendFeedback(player, Component.translatable(res.key(), res.args()), res.success());
            if (res.success()) {
                player.level().playSound(null, player.blockPosition(),
                        SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 1.15f);
                data.setDirty();
            }
        }
    }

    private static void handlePhase5Action(MinecraftServer server, ServerPlayer player,
                                           StockMarketSavedData data, TradeActionPayload payload, EngineConfig cfg) {
        if ("WITHDRAW_CERT".equals(payload.action())) {
            Optional<StockId> idOpt = StockId.fromCode(payload.symbol());
            if (idOpt.isEmpty()) return;
            var res = EarningsService.withdrawSharesForCertificate(
                    data.getEngine(), player.getUUID(), player.getName().getString(),
                    idOpt.get(), payload.quantity(), cfg);
            sendFeedback(player, Component.translatable(res.key(), res.args()), res.success());
            if (res.success()) {
                // Consume 1 blank certificate if the player holds one (main inventory or offhand) in non-creative mode
                if (!player.getAbilities().instabuild) {
                    boolean consumed = false;
                    for (int i = 0; i < player.getInventory().items.size(); i++) {
                        ItemStack invStack = player.getInventory().items.get(i);
                        if (StockCertificateItem.isBlank(invStack)) {
                            invStack.shrink(1);
                            consumed = true;
                            break;
                        }
                    }
                    if (!consumed) {
                        for (int i = 0; i < player.getInventory().offhand.size(); i++) {
                            ItemStack offStack = player.getInventory().offhand.get(i);
                            if (StockCertificateItem.isBlank(offStack)) {
                                offStack.shrink(1);
                                break;
                            }
                        }
                    }
                }
                ItemStack cert = StockCertificateItem.createCertificate(idOpt.get(), payload.quantity());
                if (!player.getInventory().add(cert)) {
                    player.drop(cert, false);
                }
                player.inventoryMenu.broadcastChanges();
                player.containerMenu.broadcastChanges();
                player.level().playSound(null, player.blockPosition(),
                        SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8f, 1.1f);
                data.setDirty();
            }
        } else if ("DELIVER_SUPPLY".equals(payload.action())) {
            Optional<StockId> idOpt = StockId.fromCode(payload.symbol());
            if (idOpt.isEmpty() || idOpt.get().isIndexFund()) return;
            StockId id = idOpt.get();
            MarketEngine engine = data.getEngine();
            PlayerAccount acc = engine.getOrCreateAccount(player.getUUID(), player.getName().getString(), cfg);
            acc.checkDailyReset(engine.getMarketTick() / MarketEngine.TICKS_PER_DAY);
            if (acc.getDailySupplyDeliveries(id) >= CorporateOrderService.MAX_DAILY_DELIVERIES_PER_STOCK) {
                sendFeedback(player, Component.translatable("msg.mc_stock_market.supply_daily_limit",
                        id.getCode(), CorporateOrderService.MAX_DAILY_DELIVERIES_PER_STOCK), false);
                return;
            }
            CorporateOrderService.SupplySpec spec = CorporateOrderService.getOrderSpec(id);
            Item item = itemForSupply(id);
            int have = StockCommand.countItem(player.getInventory(), item);
            if (have < spec.requiredQty()) {
                sendFeedback(player, Component.translatable("msg.mc_stock_market.supply_missing",
                        spec.requiredQty(), item.getDescription(), have), false);
                return;
            }
            StockCommand.removeItems(player.getInventory(), item, spec.requiredQty());
            var res = CorporateOrderService.executeDelivery(
                    engine, player.getUUID(), player.getName().getString(), id, cfg);
            sendFeedback(player, Component.translatable(res.key(), res.args()), res.success());
            if (res.success()) {
                WorldEventListener.showActionBarLink(player, engine, id, spec.sentimentBoost());
                player.level().playSound(null, player.blockPosition(),
                        SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.3f);
                data.setDirty();
            }
        } else {
            handleV170Action(server, player, data, payload, cfg);
        }
    }

    private static void handleV170Action(MinecraftServer server, ServerPlayer player,
                                         StockMarketSavedData data, TradeActionPayload payload, EngineConfig cfg) {
        MarketEngine engine = data.getEngine();
        VendingMarketService vm = data.getVendingMarket();
        switch (payload.action()) {
            case "OPEN_RELIC_BAR" -> syncToPlayer(player, true, TAB_RELIC_BAR);
            case "OPEN_NEWSPAPER" -> syncToPlayer(player, true, TAB_NEWSPAPER);
            case "RELIC_EQUIP" -> {
                int slot = 0;
                try { slot = Integer.parseInt(payload.symbol()); } catch (Exception ignored) {}
                if (com.leif.mcstockmarket.item.RelicHelper.equipFromInventory(player, slot)) {
                    com.leif.mcstockmarket.events.StockAdvancementHelper.checkWealthAndRankMilestones(player, engine,
                            engine.getOrCreateAccount(player.getUUID(), player.getName().getString(), cfg));
                    syncToPlayer(player, false, 0);
                }
            }
            case "RELIC_UNEQUIP" -> {
                int slot = 0;
                try { slot = Integer.parseInt(payload.symbol()); } catch (Exception ignored) {}
                if (com.leif.mcstockmarket.item.RelicHelper.unequipToInventory(player, slot)) {
                    syncToPlayer(player, false, 0);
                }
            }
            case "BM_BUY" -> {
                int entId = -1;
                try { entId = Integer.parseInt(payload.symbol()); } catch (Exception ignored) {}
                com.leif.mcstockmarket.events.BlackMarketHandler.handlePurchase(player, entId, payload.quantity());
            }
            case "BROKER_TIP_CR" -> BrokerVillagerHandler.handleBuyInsiderTip(server, player, true);
            case "BROKER_TIP_EMR" -> BrokerVillagerHandler.handleBuyInsiderTip(server, player, false);
            case "BROKER_BUY_ITEM" -> BrokerVillagerHandler.handleBrokerBuyItem(server, player, payload.symbol());
            case "HIRE_IGS_STD" -> IgsSecurityHandler.hireWithCr(player, false);
            case "HIRE_IGS_ELITE" -> IgsSecurityHandler.hireWithCr(player, true);
            case "VENDING_SYS_BUY" -> {
                VendingMarketService.DailyOffer offer = vm.findSellOffer(payload.symbol());
                if (offer == null) {
                    sendFeedback(player, Component.translatable("msg.mc_stock_market.vending.offer_expired"), false);
                    return;
                }
                Item item = resolveItem(offer.getItemId());
                if (item == Items.AIR) return;
                if (!StockCommand.hasSpaceForItems(player.getInventory(), item, offer.getBundleQty())) {
                    sendFeedback(player, Component.translatable("msg.mc_stock_market.inventory_full", offer.getBundleQty()), false);
                    return;
                }
                var res = vm.buyFromSystem(engine, player.getUUID(), player.getName().getString(), offer.getOfferId(), cfg);
                sendFeedback(player, Component.translatable(res.key(), res.args()), res.success());
                if (res.success()) {
                    PlayerAccount accV = engine.getOrCreateAccount(player.getUUID(), player.getName().getString(), cfg);
                    accV.setHasVendingBuy(true);
                    if (accV.hasVendingSell()) {
                        com.leif.mcstockmarket.events.StockAdvancementHelper.grant(player, "vending_shopper", 100.0);
                    }
                    StockCommand.giveItems(player.getInventory(), item, offer.getBundleQty());
                    player.inventoryMenu.broadcastChanges();
                    player.level().playSound(null, player.blockPosition(),
                            SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7f, 1.15f);
                    data.setDirty();
                    syncAllOnlinePlayers(server);
                }
            }
            case "VENDING_SYS_SELL" -> {
                VendingMarketService.DailyOffer offer = vm.findBuybackOffer(payload.symbol());
                if (offer == null) {
                    sendFeedback(player, Component.translatable("msg.mc_stock_market.vending.offer_expired"), false);
                    return;
                }
                Item item = resolveItem(offer.getItemId());
                if (item == Items.AIR) return;
                int have = StockCommand.countItem(player.getInventory(), item);
                if (have < offer.getBundleQty()) {
                    sendFeedback(player, Component.translatable("msg.mc_stock_market.supply_missing",
                            offer.getBundleQty(), item.getDescription(), have), false);
                    return;
                }
                var res = vm.sellToSystem(engine, player.getUUID(), player.getName().getString(), offer.getOfferId(), cfg);
                sendFeedback(player, Component.translatable(res.key(), res.args()), res.success());
                if (res.success()) {
                    PlayerAccount accV = engine.getOrCreateAccount(player.getUUID(), player.getName().getString(), cfg);
                    accV.setHasVendingSell(true);
                    if (accV.hasVendingBuy()) {
                        com.leif.mcstockmarket.events.StockAdvancementHelper.grant(player, "vending_shopper", 100.0);
                    }
                    StockCommand.removeItems(player.getInventory(), item, offer.getBundleQty());
                    player.inventoryMenu.broadcastChanges();
                    player.level().playSound(null, player.blockPosition(),
                            SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7f, 1.2f);
                    data.setDirty();
                    syncAllOnlinePlayers(server);
                }
            }
            case "VENDING_FREE_LIST" -> {
                ItemStack held = player.getMainHandItem();
                if (held.isEmpty()) {
                    sendFeedback(player, Component.translatable("msg.mc_stock_market.vending.hold_item"), false);
                    return;
                }
                String itemId = BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
                String displayName = held.getHoverName().getString();
                int count = held.getCount();
                String snbt = held.save(server.registryAccess(), new CompoundTag()).toString();
                var res = vm.createFreeListing(player.getUUID(), player.getName().getString(),
                        itemId, displayName, count, payload.auxValue(), engine.getMarketTick(), snbt);
                sendFeedback(player, Component.translatable(res.key(), res.args()), res.success());
                if (res.success()) {
                    player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    player.inventoryMenu.broadcastChanges();
                    player.level().playSound(null, player.blockPosition(),
                            SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7f, 1.15f);
                    data.setDirty();
                    syncAllOnlinePlayers(server);
                }
            }
            case "VENDING_FREE_BUY" -> {
                UUID lid;
                try {
                    lid = UUID.fromString(payload.symbol());
                } catch (IllegalArgumentException e) {
                    return;
                }
                VendingMarketService.FreeListing preview = vm.findFreeListing(lid);
                if (preview == null) {
                    sendFeedback(player, Component.translatable("msg.mc_stock_market.vending.listing_gone"), false);
                    return;
                }
                ServerPlayer sellerOnline = server.getPlayerList().getPlayer(preview.getSellerId());
                var outcome = vm.buyFreeListing(engine, player.getUUID(), player.getName().getString(),
                        lid, sellerOnline != null, cfg);
                if (outcome.success()) {
                    com.leif.mcstockmarket.events.StockAdvancementHelper.grant(player, "free_market_trader", 80.0);
                    if (sellerOnline != null) {
                        com.leif.mcstockmarket.events.StockAdvancementHelper.grant(sellerOnline, "free_market_trader", 80.0);
                    }
                }
                sendFeedback(player, Component.translatable(outcome.key(), outcome.args()), outcome.success());
                if (outcome.success() && outcome.listing() != null) {
                    ItemStack delivered = deserializeStack(server, outcome.listing().getSerializedNbt(),
                            outcome.listing().getItemId(), outcome.listing().getCount());
                    if (!player.getInventory().add(delivered)) {
                        player.drop(delivered, false);
                    }
                    player.inventoryMenu.broadcastChanges();
                    player.level().playSound(null, player.blockPosition(),
                            SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.65f, 1.25f);
                    if (sellerOnline != null) {
                        sellerOnline.sendSystemMessage(Component.translatable("msg.mc_stock_market.vending.free_sold_notify",
                                outcome.listing().getDisplayName(), outcome.listing().getCount(),
                                String.format("%.2f", outcome.sellerNetCr()), player.getName().getString()));
                        sellerOnline.level().playSound(null, sellerOnline.blockPosition(),
                                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7f, 1.3f);
                    }
                    data.setDirty();
                    syncAllOnlinePlayers(server);
                }
            }
            case "VENDING_FREE_CANCEL" -> {
                UUID lid;
                try {
                    lid = UUID.fromString(payload.symbol());
                } catch (IllegalArgumentException e) {
                    return;
                }
                VendingMarketService.FreeListing cancelled = vm.cancelFreeListing(player.getUUID(), lid, player.hasPermissions(2));
                if (cancelled == null) {
                    sendFeedback(player, Component.translatable("msg.mc_stock_market.vending.listing_gone"), false);
                    return;
                }
                ItemStack returned = deserializeStack(server, cancelled.getSerializedNbt(),
                        cancelled.getItemId(), cancelled.getCount());
                if (!player.getInventory().add(returned)) {
                    player.drop(returned, false);
                }
                player.inventoryMenu.broadcastChanges();
                sendFeedback(player, Component.translatable("msg.mc_stock_market.vending.cancel_ok",
                        cancelled.getDisplayName(), cancelled.getCount()), true);
                data.setDirty();
                syncAllOnlinePlayers(server);
            }
            case "ONLINE_ORDER" -> {
                var res = vm.placeOnlineOrder(engine, player.getUUID(), player.getName().getString(),
                        payload.symbol(), cfg);
                sendFeedback(player, Component.translatable(res.key(), res.args()), res.success());
                if (res.success()) {
                    player.level().playSound(null, player.blockPosition(),
                            SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7f, 1.25f);
                    data.setDirty();
                    syncAllOnlinePlayers(server);
                }
            }
            case "ONLINE_REFUND" -> {
                UUID oid;
                try {
                    oid = UUID.fromString(payload.symbol());
                } catch (IllegalArgumentException e) {
                    return;
                }
                var res = vm.refundOnlineOrder(engine, player.getUUID(), player.getName().getString(), oid, cfg);
                sendFeedback(player, Component.translatable(res.key(), res.args()), res.success());
                if (res.success()) {
                    player.level().playSound(null, player.blockPosition(),
                            SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7f, 1.0f);
                    data.setDirty();
                    syncAllOnlinePlayers(server);
                }
            }
            case "BUY_OPTION" -> {
                // symbol = "STOCK|CALL_or_PUT|TIER|TENOR", targetPrice = premiumCr
                String[] parts = payload.symbol().split("\\|");
                if (parts.length < 4) return;
                Optional<StockId> sidOpt = StockId.fromCode(parts[0]);
                if (sidOpt.isEmpty()) return;
                var dir = "PUT".equalsIgnoreCase(parts[1])
                        ? com.leif.mcstockmarket.core.OptionContract.Direction.PUT
                        : com.leif.mcstockmarket.core.OptionContract.Direction.CALL;
                var tier = com.leif.mcstockmarket.core.OptionContract.Tier.fromCode(parts[2]);
                var tenor = com.leif.mcstockmarket.core.OptionContract.Tenor.fromCode(parts[3]);
                boolean hasAbacus = RelicHelper.hasGoldenAbacus(player);
                if (hasAbacus) cfg.relicFeeMultiplier = RelicHelper.ABACUS_FEE_MULTIPLIER;
                var res = com.leif.mcstockmarket.core.OptionService.buyOption(
                        engine, player.getUUID(), player.getName().getString(),
                        sidOpt.get(), dir, tier, tenor, payload.auxValue(), cfg);
                sendFeedback(player, Component.translatable(res.key(), res.args()), res.success());
                if (res.success()) {
                    if (hasAbacus) RelicHelper.consumeGoldenAbacus(player);
                    player.level().playSound(null, player.blockPosition(),
                            SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7f, 1.25f);
                    data.setDirty();
                    syncToPlayer(player, false, 0);
                }
            }
            case "OPEN_BOARD" -> {
                syncToPlayer(player, true, TAB_BOARD_MEETING);
            }
            case "BOARD_VOTE" -> {
                UUID pid;
                try {
                    pid = UUID.fromString(payload.symbol());
                } catch (IllegalArgumentException e) {
                    return;
                }
                boolean optA = payload.quantity() > 0;
                var vo = com.leif.mcstockmarket.core.BoardVotingService.castVote(
                        engine, player.getUUID(), player.getName().getString(), pid, optA, cfg);
                sendFeedback(player, Component.translatable(vo.msgKey(), vo.msgArgs()), vo.success());
                if (vo.success()) {
                    if (vo.resolution() != null) {
                        MarketTickHandler.broadcastBoardResolution(server, engine, vo.resolution());
                    }
                    data.setDirty();
                    syncAllOnlinePlayers(server);
                }
            }
            case "SENSOR_CONFIG" -> {
                // symbol = "packedPos|STOCK|MODE", auxValue = threshold
                String[] parts = payload.symbol().split("\\|");
                if (parts.length < 3) return;
                long packed;
                try {
                    packed = Long.parseLong(parts[0]);
                } catch (NumberFormatException e) {
                    return;
                }
                net.minecraft.core.BlockPos pos = net.minecraft.core.BlockPos.of(packed);
                if (player.blockPosition().distSqr(pos) <= 144.0
                        && player.level().getBlockEntity(pos) instanceof com.leif.mcstockmarket.block.StockRedstoneSensorBlockEntity be) {
                    be.configure(parts[1], parts[2], payload.auxValue());
                    player.sendSystemMessage(Component.translatable("msg.mc_stock_market.sensor.saved",
                            be.getStockCode(), be.getMode(), String.format("%.2f", be.getThreshold()), be.getCurrentPower()));
                    player.level().playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.7f, 1.2f);
                }
            }
            default -> {}
        }
    }

    private static ItemStack deserializeStack(MinecraftServer server, String snbt, String fallbackId, int count) {
        if (snbt != null && !snbt.isBlank()) {
            try {
                CompoundTag parsed = TagParser.parseTag(snbt);
                ItemStack stack = ItemStack.parseOptional(server.registryAccess(), parsed);
                if (!stack.isEmpty()) return stack;
            } catch (Exception ignored) {}
        }
        Item item = resolveItem(fallbackId);
        return item != Items.AIR ? new ItemStack(item, Math.max(1, count)) : ItemStack.EMPTY;
    }
}
