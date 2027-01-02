package com.leif.mcstockmarket.data;

import com.leif.mcstockmarket.MCStockMarket;
import com.leif.mcstockmarket.core.Candle;
import com.leif.mcstockmarket.core.EngineConfig;
import com.leif.mcstockmarket.core.FxPair;
import com.leif.mcstockmarket.core.FxPoolState;
import com.leif.mcstockmarket.core.HoldingLot;
import com.leif.mcstockmarket.core.LeveragedPosition;
import com.leif.mcstockmarket.core.LimitOrder;
import com.leif.mcstockmarket.core.LoanState;
import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.MarketRegime;
import com.leif.mcstockmarket.core.PlayerAccount;
import com.leif.mcstockmarket.core.StockId;
import com.leif.mcstockmarket.core.StockState;
import com.leif.mcstockmarket.core.TradeRecord;
import com.leif.mcstockmarket.core.MacroSeason;
import com.leif.mcstockmarket.core.NewsEventEngine;
import com.leif.mcstockmarket.core.VendingMarketService;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class StockMarketSavedData extends SavedData {
    public static final String DATA_NAME = MCStockMarket.MOD_ID + "_state";
    public static final int CURRENT_SCHEMA_VERSION = 1;
    public static final int RELIC_BAR_SLOTS = 3; // 0=Abacus, 1=Pocket Watch, 2=Hedging Talisman

    private static final SavedData.Factory<StockMarketSavedData> FACTORY =
            new SavedData.Factory<>(StockMarketSavedData::new, StockMarketSavedData::load, null);

    private final MarketEngine engine = new MarketEngine();
    private final NewsEventEngine newsEngine = new NewsEventEngine();
    private final VendingMarketService vendingMarket = new VendingMarketService();
    private final Map<UUID, ItemStack[]> relicBars = new HashMap<>();

    public StockMarketSavedData() {
    }

    public MarketEngine getEngine() {
        return engine;
    }

    public NewsEventEngine getNewsEngine() {
        return newsEngine;
    }

    public VendingMarketService getVendingMarket() {
        return vendingMarket;
    }

    public ItemStack[] getRelicBar(UUID playerId) {
        return relicBars.computeIfAbsent(playerId, k -> new ItemStack[]{
                ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY
        });
    }

    public ItemStack getRelicSlot(UUID playerId, int slot) {
        if (playerId == null || slot < 0 || slot >= RELIC_BAR_SLOTS) return ItemStack.EMPTY;
        return getRelicBar(playerId)[slot];
    }

    public void setRelicSlot(UUID playerId, int slot, ItemStack stack) {
        if (playerId == null || slot < 0 || slot >= RELIC_BAR_SLOTS) return;
        getRelicBar(playerId)[slot] = stack != null ? stack.copy() : ItemStack.EMPTY;
        setDirty();
    }

    public static StockMarketSavedData get(MinecraftServer server) {
        com.leif.mcstockmarket.events.VendingRegistryCatalogBridge.ensurePopulated();
        ServerLevel overworld = server.overworld();
        return overworld.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("schema_version", CURRENT_SCHEMA_VERSION);
        tag.putLong("market_tick", engine.getMarketTick());
        tag.putInt("cycle_count", engine.getCycleCount());
        tag.putInt("breaker_remaining", engine.getCircuitBreakerRemainingCycles());
        tag.putLong("last_processed_day", engine.getLastProcessedDay());
        tag.putLong("last_earnings_day", engine.getLastEarningsDay());
        tag.putString("latest_headline", engine.getLatestHeadline());
        tag.putString("macro_season", engine.getMacroSeason().getId());
        tag.putLong("macro_start_day", engine.getMacroSeasonStartDay());
        tag.putInt("newspaper_edition", engine.getNewspaperEdition());
        tag.putBoolean("market_open", engine.isMarketOpen());
        tag.putInt("trading_day_count", engine.getTradingDayCount());
        tag.putInt("breaker_ticks", engine.getCircuitBreakerRemainingTicks());
        tag.putBoolean("breaker_today", engine.isCircuitBreakerTriggeredToday());
        tag.putLong("last_board_day", engine.getLastBoardProposalDay());
        tag.putString("y_gain_code", engine.getYesterdayTopGainCode());
        tag.putDouble("y_gain_price", engine.getYesterdayTopGainPrice());
        tag.putDouble("y_gain_pct", engine.getYesterdayTopGainPct());
        tag.putString("y_loss_code", engine.getYesterdayTopLossCode());
        tag.putDouble("y_loss_price", engine.getYesterdayTopLossPrice());
        tag.putDouble("y_loss_pct", engine.getYesterdayTopLossPct());

        // Stocks
        CompoundTag stocksTag = new CompoundTag();
        for (Map.Entry<StockId, StockState> entry : engine.getStocks().entrySet()) {
            StockState s = entry.getValue();
            CompoundTag st = new CompoundTag();
            st.putDouble("price", s.getPrice());
            st.putDouble("prev_price", s.getPrevPrice());
            st.putDouble("day_open", s.getDayOpenPrice());
            st.putDouble("sentiment", s.getSentiment());
            st.putDouble("overnight_sentiment", s.getOvernightSentiment());
            st.putInt("board_defense_days", s.getBoardDefenseDays());
            st.putInt("buyback_buffer_days", s.getBuybackBufferDays());
            st.putDouble("valuation_boost", s.getValuationBoostPct());
            st.putString("regime", s.getRegime().name());
            st.putInt("regime_rem", s.getRegimeCyclesRemaining());
            st.putBoolean("st_status", s.isStStatus());
            st.putInt("below_st", s.getBelowStThresholdCycles());
            st.putInt("below_bankrupt", s.getBelowBankruptcyThresholdCycles());
            st.putDouble("weekly_score", s.getWeeklyEventScore());

            ListTag weeklyList = new ListTag();
            for (Double w : s.getRecentWeeklyScores()) {
                CompoundTag wt = new CompoundTag();
                wt.putDouble("v", w);
                weeklyList.add(wt);
            }
            st.put("recent_weekly", weeklyList);
            st.put("history", saveCandles(s.getRecentHistory(StockState.MAX_HISTORY)));
            stocksTag.put(entry.getKey().getCode(), st);
        }
        tag.put("stocks", stocksTag);

        // FX Pools
        CompoundTag fxTag = new CompoundTag();
        for (Map.Entry<FxPair, FxPoolState> entry : engine.getFxPools().entrySet()) {
            FxPoolState pool = entry.getValue();
            CompoundTag pt = new CompoundTag();
            pt.putDouble("imbalance", pool.getImbalance());
            pt.putDouble("prev_spot", pool.getPrevSpotRate());
            pt.put("history", saveCandles(pool.getRecentHistory(FxPoolState.MAX_HISTORY)));
            fxTag.put(entry.getKey().name(), pt);
        }
        tag.put("fx_pools", fxTag);

        // Accounts
        ListTag accountsList = new ListTag();
        for (PlayerAccount acc : engine.getAccounts().values()) {
            CompoundTag at = new CompoundTag();
            at.putUUID("uuid", acc.getPlayerId());
            at.putString("name", acc.getLastKnownName());
            at.putDouble("balance", acc.getBalance());
            at.putDouble("realized_pnl", acc.getRealizedPnl());
            at.putLong("penalty_until", acc.getPenaltyTaxUntilTick());
            at.putLong("last_daily_reset", acc.getLastDailyResetDay());
            at.putInt("last_broker_tip", acc.getLastBrokerTipCycle());
            at.putBoolean("received_guide", acc.hasReceivedGuideBook());

            // Daily FX & Daily Supply Orders
            CompoundTag dailyFxTag = new CompoundTag();
            for (FxPair pair : FxPair.values()) {
                dailyFxTag.putInt(pair.name(), acc.getDailyFxDeposited(pair));
            }
            at.put("daily_fx", dailyFxTag);

            CompoundTag dailySupplyTag = new CompoundTag();
            for (StockId id : StockId.values()) {
                int cnt = acc.getDailySupplyDeliveries(id);
                if (cnt > 0) dailySupplyTag.putInt(id.getCode(), cnt);
            }
            at.put("daily_supply", dailySupplyTag);

            // Holdings
            CompoundTag holdingsTag = new CompoundTag();
            for (StockId id : StockId.values()) {
                List<HoldingLot> lots = acc.getLots(id);
                if (!lots.isEmpty()) {
                    ListTag lotList = new ListTag();
                    for (HoldingLot lot : lots) {
                        CompoundTag lt = new CompoundTag();
                        lt.putInt("shares", lot.getShares());
                        lt.putDouble("cost", lot.getCostPerShare());
                        lt.putLong("bought", lot.getBoughtTick());
                        lt.putLong("unlock", lot.getUnlockTick());
                        lotList.add(lt);
                    }
                    holdingsTag.put(id.getCode(), lotList);
                }
            }
            at.put("holdings", holdingsTag);

            // Limit orders
            ListTag ordersList = new ListTag();
            for (LimitOrder order : acc.getOrders()) {
                CompoundTag ot = new CompoundTag();
                ot.putUUID("id", order.getOrderId());
                ot.putString("stock", order.getStockId().getCode());
                ot.putString("type", order.getType().name());
                ot.putDouble("target", order.getTargetPrice());
                ot.putInt("shares", order.getShares());
                ot.putLong("created", order.getCreatedTick());
                ordersList.add(ot);
            }
            at.put("orders", ordersList);

            // Leveraged positions
            ListTag levList = new ListTag();
            for (LeveragedPosition pos : acc.getLeveragedPositions()) {
                CompoundTag lt = new CompoundTag();
                lt.putUUID("id", pos.getPositionId());
                lt.putString("stock", pos.getStockId().getCode());
                lt.putBoolean("short", pos.isShort());
                lt.putInt("shares", pos.getShares());
                lt.putInt("leverage", pos.getLeverage());
                lt.putDouble("entry", pos.getEntryPrice());
                lt.putDouble("margin", pos.getMargin());
                lt.putLong("opened", pos.getOpenedTick());
                levList.add(lt);
            }
            at.put("leveraged", levList);

            // FX margin/short positions
            ListTag fxPosList = new ListTag();
            for (com.leif.mcstockmarket.core.FxPosition pos : acc.getFxPositions()) {
                CompoundTag ft = new CompoundTag();
                ft.putUUID("id", pos.getPositionId());
                ft.putString("pair", pos.getPair().name());
                ft.putBoolean("short", pos.isShort());
                ft.putInt("units", pos.getUnits());
                ft.putInt("leverage", pos.getLeverage());
                ft.putDouble("entry", pos.getEntryRate());
                ft.putDouble("margin", pos.getMargin());
                ft.putLong("opened", pos.getOpenedTick());
                fxPosList.add(ft);
            }
            at.put("fx_positions", fxPosList);

            // Loan
            LoanState loan = acc.getLoan();
            CompoundTag loanTag = new CompoundTag();
            loanTag.putDouble("principal", loan.getPrincipal());
            loanTag.putDouble("interest", loan.getAccruedInterest());
            loanTag.putLong("borrowed", loan.getBorrowedTick());
            loanTag.putLong("due", loan.getDueTick());
            loanTag.putLong("last_interest_day", loan.getLastInterestDay());
            loanTag.putLong("overdue_since", loan.getOverdueSinceTick());
            loanTag.putLong("last_collector", loan.getLastCollectorTick());
            at.put("loan", loanTag);

            // Recent trades
            ListTag tradesList = new ListTag();
            for (TradeRecord tr : acc.getRecentTrades()) {
                CompoundTag tt = new CompoundTag();
                tt.putLong("tick", tr.tick());
                tt.putString("action", tr.action());
                tt.putString("symbol", tr.symbol());
                tt.putInt("qty", tr.quantity());
                tt.putDouble("price", tr.unitPrice());
                tt.putDouble("total", tr.totalCr());
                tt.putDouble("pnl", tr.realizedPnl());
                tradesList.add(tt);
            }
            at.put("trades", tradesList);

            // Offline summaries
            ListTag offlineList = new ListTag();
            for (String msg : acc.getPendingOfflineSummary()) {
                offlineList.add(StringTag.valueOf(msg));
            }
            at.put("offline_summary", offlineList);

            // v1.9.0 Black Market & Advancement state
            at.putBoolean("short_sniper", acc.isShortSniperActive());
            at.putLong("last_leaked_day", acc.getLastLeakedEarningsDay());
            at.putLong("collector_delay_day", acc.getDebtCollectorDelayedUntilDay());
            at.putDouble("total_dividends", acc.getTotalDividendsEarned());
            at.putBoolean("has_vend_buy", acc.hasVendingBuy());
            at.putBoolean("has_vend_sell", acc.hasVendingSell());
            at.putBoolean("received_newspaper", acc.hasReceivedNewspaper());
            at.putDouble("daily_bkc_sub", acc.getDailyBkcSubsidyCr());
            at.putDouble("daily_mob_bounty", acc.getDailyMobBountyCr());

            // v2.0.0 Short-Term Option Contracts
            ListTag optList = new ListTag();
            for (com.leif.mcstockmarket.core.OptionContract opt : acc.getOptionContracts()) {
                CompoundTag ot = new CompoundTag();
                ot.putUUID("id", opt.getContractId());
                ot.putString("stock", opt.getStockId().getCode());
                ot.putString("dir", opt.getDirection().name());
                ot.putString("tier", opt.getTier().name());
                ot.putString("tenor", opt.getTenor().name());
                ot.putDouble("entry", opt.getEntryPrice());
                ot.putDouble("strike", opt.getStrikePrice());
                ot.putDouble("prem", opt.getPremiumCr());
                ot.putDouble("mult", opt.getPayoutMultiplier());
                ot.putLong("open_day", opt.getOpenedDay());
                ot.putLong("exp_day", opt.getExpiryTradingDay());
                optList.add(ot);
            }
            at.put("options", optList);

            // v2.0.0 Personal Net Worth History (for experimental Profit Curve Frame)
            ListTag nwList = new ListTag();
            for (Double nw : acc.getNetWorthHistory()) {
                CompoundTag nt = new CompoundTag();
                nt.putDouble("v", nw);
                nwList.add(nt);
            }
            at.put("net_worth_hist", nwList);

            accountsList.add(at);
        }
        tag.put("accounts", accountsList);

        // v2.0.0 Active Board of Directors Proposals
        ListTag propList = new ListTag();
        for (com.leif.mcstockmarket.core.BoardProposal bp : engine.getActiveProposals()) {
            if (bp.isResolved()) continue;
            CompoundTag pt = new CompoundTag();
            pt.putUUID("id", bp.getProposalId());
            pt.putString("stock", bp.getStockId().getCode());
            pt.putString("kind", bp.getKind().name());
            pt.putLong("created_day", bp.getCreatedTradingDay());
            pt.putLong("exp_day", bp.getExpiresTradingDay());
            ListTag vList = new ListTag();
            for (Map.Entry<UUID, Boolean> ve : bp.getVotes().entrySet()) {
                CompoundTag vt = new CompoundTag();
                vt.putUUID("pid", ve.getKey());
                vt.putBoolean("a", ve.getValue());
                vt.putInt("w", bp.getVoteWeights().getOrDefault(ve.getKey(), 1));
                vList.add(vt);
            }
            pt.put("votes", vList);
            propList.add(pt);
        }
        tag.put("board_proposals", propList);

        // NewsEventEngine persistence (active rumors & next scheduled macro news)
        CompoundTag newsTag = new CompoundTag();
        newsTag.putInt("cycles_until_news", newsEngine.getCyclesUntilNextNews());
        newsTag.putString("next_stock", newsEngine.getNextScheduledStock().getCode());
        newsTag.putBoolean("next_bullish", newsEngine.isNextScheduledBullish());
        newsTag.putBoolean("prioritize_scheduled", newsEngine.isPrioritizeScheduledStockNews());
        ListTag rumorsList = new ListTag();
        for (NewsEventEngine.ActiveRumor r : newsEngine.getActiveRumors()) {
            CompoundTag rt = new CompoundTag();
            rt.putString("stock", r.stockId().getCode());
            rt.putBoolean("bullish", r.initialBullish());
            rt.putBoolean("confirm", r.willConfirm());
            rt.putInt("tmpl", r.rumorTemplateIndex());
            rt.putInt("resolve", r.resolveAtCycle());
            rumorsList.add(rt);
        }
        newsTag.put("rumors", rumorsList);
        tag.put("news_engine", newsTag);

        // VendingMarketService persistence (System Daily Market + Server-Wide Free Market)
        CompoundTag vmTag = new CompoundTag();
        vmTag.putLong("rotation_day", vendingMarket.getCurrentRotationDay());
        vmTag.put("daily_sell", saveVendingOffers(vendingMarket.getDailySellOffers()));
        vmTag.put("daily_buyback", saveVendingOffers(vendingMarket.getDailyBuybackOffers()));
        ListTag freeList = new ListTag();
        for (VendingMarketService.FreeListing fl : vendingMarket.getFreeListings()) {
            CompoundTag ft = new CompoundTag();
            ft.putUUID("id", fl.getListingId());
            ft.putUUID("seller_id", fl.getSellerId());
            ft.putString("seller_name", fl.getSellerName());
            ft.putString("item_id", fl.getItemId());
            ft.putString("display_name", fl.getDisplayName());
            ft.putInt("count", fl.getCount());
            ft.putDouble("price", fl.getPriceCr());
            ft.putLong("created", fl.getCreatedTick());
            ft.putString("nbt", fl.getSerializedNbt());
            freeList.add(ft);
        }
        vmTag.put("free_listings", freeList);
        ListTag onlineList = new ListTag();
        for (VendingMarketService.OnlineOrder oo : vendingMarket.getPendingOnlineOrders()) {
            CompoundTag ot = new CompoundTag();
            ot.putUUID("id", oo.getOrderId());
            ot.putUUID("buyer_id", oo.getBuyerId());
            ot.putString("buyer_name", oo.getBuyerName());
            ot.putString("offer_id", oo.getOfferId());
            ot.putString("item_id", oo.getItemId());
            ot.putInt("count", oo.getCount());
            ot.putDouble("item_price", oo.getItemPriceCr());
            ot.putDouble("ship_fee", oo.getShippingFeeCr());
            ot.putLong("ordered", oo.getOrderedTick());
            ot.putLong("deliver_at", oo.getDeliverAtTick());
            onlineList.add(ot);
        }
        vmTag.put("online_orders", onlineList);
        tag.put("vending_market", vmTag);

        // v1.9.0 Dedicated 3-Slot Financial Relic Bars per player
        ListTag relicList = new ListTag();
        for (Map.Entry<UUID, ItemStack[]> entry : relicBars.entrySet()) {
            ItemStack[] bar = entry.getValue();
            boolean any = false;
            for (ItemStack st : bar) {
                if (st != null && !st.isEmpty()) { any = true; break; }
            }
            if (!any) continue;
            CompoundTag rt = new CompoundTag();
            rt.putUUID("uuid", entry.getKey());
            for (int s = 0; s < RELIC_BAR_SLOTS; s++) {
                ItemStack st = bar[s];
                if (st != null && !st.isEmpty()) {
                    rt.put("slot_" + s, st.saveOptional(registries));
                }
            }
            relicList.add(rt);
        }
        tag.put("relic_bars", relicList);

        return tag;
    }

    public static StockMarketSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        StockMarketSavedData data = new StockMarketSavedData();
        MarketEngine engine = data.engine;
        EngineConfig cfg = EngineConfig.fromModConfig();
        try {
            int schema = tag.contains("schema_version", Tag.TAG_INT) ? tag.getInt("schema_version") : 0;
            if (schema > CURRENT_SCHEMA_VERSION) {
                MCStockMarket.LOGGER.warn("Loading newer MC Stock Market schema {} (current {}); applying best-effort fallback.",
                        schema, CURRENT_SCHEMA_VERSION);
            }
            engine.setMarketTick(tag.getLong("market_tick"));
            engine.setCycleCount(tag.getInt("cycle_count"));
            engine.setCircuitBreakerRemainingCycles(tag.getInt("breaker_remaining"));
            engine.setLastProcessedDay(tag.getLong("last_processed_day"));
            engine.setLastEarningsDay(tag.getLong("last_earnings_day"));
            engine.setLatestHeadline(tag.getString("latest_headline"));
            if (tag.contains("macro_season", Tag.TAG_STRING)) {
                engine.setMacroSeason(MacroSeason.byId(tag.getString("macro_season")),
                        tag.getLong("macro_start_day"));
            }
            if (tag.contains("newspaper_edition", Tag.TAG_INT)) {
                engine.setNewspaperEdition(tag.getInt("newspaper_edition"));
            }
            if (tag.contains("market_open")) engine.setMarketOpen(tag.getBoolean("market_open"));
            if (tag.contains("trading_day_count")) engine.setTradingDayCount(tag.getInt("trading_day_count"));
            if (tag.contains("breaker_ticks")) engine.setCircuitBreakerRemainingTicks(tag.getInt("breaker_ticks"));
            if (tag.contains("y_gain_code", Tag.TAG_STRING)) {
                engine.setYesterdaySnapshot(
                        tag.getString("y_gain_code"), tag.getDouble("y_gain_price"), tag.getDouble("y_gain_pct"),
                        tag.getString("y_loss_code"), tag.getDouble("y_loss_price"), tag.getDouble("y_loss_pct"));
            }
            if (tag.contains("breaker_today")) engine.setCircuitBreakerTriggeredToday(tag.getBoolean("breaker_today"));
            if (tag.contains("last_board_day")) engine.setLastBoardProposalDay(tag.getLong("last_board_day"));

            // Stocks
            if (tag.contains("stocks", Tag.TAG_COMPOUND)) {
                CompoundTag stocksTag = tag.getCompound("stocks");
                for (StockId id : StockId.values()) {
                    if (!stocksTag.contains(id.getCode(), Tag.TAG_COMPOUND)) {
                        continue;
                    }
                    CompoundTag st = stocksTag.getCompound(id.getCode());
                    StockState state = engine.getStock(id);
                    state.setPrice(st.contains("price") ? st.getDouble("price") : id.getBasePrice());
                    state.setPrevPrice(st.contains("prev_price") ? st.getDouble("prev_price") : state.getPrice());
                    state.setDayOpenPrice(st.contains("day_open") ? st.getDouble("day_open") : state.getPrice());
                    state.setSentiment(st.getDouble("sentiment"));
                    state.setOvernightSentiment(st.getDouble("overnight_sentiment"));
                    state.setBoardDefenseDays(st.getInt("board_defense_days"));
                    state.setBuybackBufferDays(st.getInt("buyback_buffer_days"));
                    state.setValuationBoostPct(st.getDouble("valuation_boost"));
                    try {
                        state.setRegime(MarketRegime.valueOf(st.getString("regime")));
                    } catch (IllegalArgumentException ignored) {
                        state.setRegime(MarketRegime.SIDEWAYS);
                    }
                    state.setRegimeCyclesRemaining(st.contains("regime_rem") ? st.getInt("regime_rem") : 15);
                    state.setStStatus(st.getBoolean("st_status"));
                    state.setBelowStThresholdCycles(st.getInt("below_st"));
                    state.setBelowBankruptcyThresholdCycles(st.getInt("below_bankrupt"));
                    state.setWeeklyEventScore(st.getDouble("weekly_score"));

                    state.getRecentWeeklyScores().clear();
                    ListTag weeklyList = st.getList("recent_weekly", Tag.TAG_COMPOUND);
                    for (int i = 0; i < weeklyList.size(); i++) {
                        state.pushWeeklyScoreHistory(weeklyList.getCompound(i).getDouble("v"));
                    }

                    loadCandles(st.getList("history", Tag.TAG_COMPOUND), state.getHistory(), state.getPrice());
                }
            }

            // FX Pools
            if (tag.contains("fx_pools", Tag.TAG_COMPOUND)) {
                CompoundTag fxTag = tag.getCompound("fx_pools");
                for (FxPair pair : FxPair.values()) {
                    if (!fxTag.contains(pair.name(), Tag.TAG_COMPOUND)) {
                        continue;
                    }
                    CompoundTag pt = fxTag.getCompound(pair.name());
                    FxPoolState pool = engine.getFxPool(pair);
                    pool.setImbalance(pt.getDouble("imbalance"));
                    pool.setPrevSpotRate(pt.contains("prev_spot") ? pt.getDouble("prev_spot") : pair.getDefaultBaseRate());
                    loadCandles(pt.getList("history", Tag.TAG_COMPOUND), pool.getHistory(), pool.getCurrentSpotRate(cfg));
                }
            }

            // Accounts
            ListTag accountsList = tag.getList("accounts", Tag.TAG_COMPOUND);
            for (int i = 0; i < accountsList.size(); i++) {
                CompoundTag at = accountsList.getCompound(i);
                if (!at.hasUUID("uuid")) {
                    continue;
                }
                UUID uuid = at.getUUID("uuid");
                String name = at.getString("name");
                double balance = at.contains("balance") ? at.getDouble("balance") : cfg.startingCr;
                PlayerAccount acc = new PlayerAccount(uuid, name, balance);
                acc.setRealizedPnl(at.getDouble("realized_pnl"));
                acc.setPenaltyTaxUntilTick(at.getLong("penalty_until"));
                acc.setLastDailyResetDay(at.getLong("last_daily_reset"));
                acc.setLastBrokerTipCycle(at.contains("last_broker_tip") ? at.getInt("last_broker_tip") : -1);
                acc.setReceivedGuideBook(at.getBoolean("received_guide"));

                CompoundTag dailyFxTag = at.getCompound("daily_fx");
                for (FxPair pair : FxPair.values()) {
                    acc.setDailyFxDeposited(pair, dailyFxTag.getInt(pair.name()));
                }

                CompoundTag dailySupplyTag = at.getCompound("daily_supply");
                for (StockId id : StockId.values()) {
                    if (dailySupplyTag.contains(id.getCode())) {
                        acc.setDailySupplyDeliveries(id, dailySupplyTag.getInt(id.getCode()));
                    }
                }

                CompoundTag holdingsTag = at.getCompound("holdings");
                for (StockId id : StockId.values()) {
                    if (holdingsTag.contains(id.getCode(), Tag.TAG_LIST)) {
                        ListTag lotList = holdingsTag.getList(id.getCode(), Tag.TAG_COMPOUND);
                        for (int j = 0; j < lotList.size(); j++) {
                            CompoundTag lt = lotList.getCompound(j);
                            int shares = lt.getInt("shares");
                            if (shares > 0) {
                                acc.getLots(id).add(new HoldingLot(
                                        shares,
                                        lt.getDouble("cost"),
                                        lt.getLong("bought"),
                                        lt.getLong("unlock")
                                ));
                            }
                        }
                    }
                }

                ListTag ordersList = at.getList("orders", Tag.TAG_COMPOUND);
                for (int j = 0; j < ordersList.size(); j++) {
                    CompoundTag ot = ordersList.getCompound(j);
                    StockId.fromCode(ot.getString("stock")).ifPresent(sid -> {
                        try {
                            LimitOrder.OrderType type = LimitOrder.OrderType.valueOf(ot.getString("type"));
                            UUID oid = ot.hasUUID("id") ? ot.getUUID("id") : UUID.randomUUID();
                            acc.getOrders().add(new LimitOrder(oid, sid, type,
                                    ot.getDouble("target"), ot.getInt("shares"), ot.getLong("created")));
                        } catch (IllegalArgumentException ignored) {
                        }
                    });
                }

                ListTag levList = at.getList("leveraged", Tag.TAG_COMPOUND);
                for (int j = 0; j < levList.size(); j++) {
                    CompoundTag lt = levList.getCompound(j);
                    StockId.fromCode(lt.getString("stock")).ifPresent(sid -> {
                        UUID pid = lt.hasUUID("id") ? lt.getUUID("id") : UUID.randomUUID();
                        acc.getLeveragedPositions().add(new LeveragedPosition(
                                pid, sid, lt.getBoolean("short"), lt.getInt("shares"),
                                lt.getInt("leverage"), lt.getDouble("entry"),
                                lt.getDouble("margin"), lt.getLong("opened")
                        ));
                    });
                }

                ListTag fxPosList = at.getList("fx_positions", Tag.TAG_COMPOUND);
                for (int j = 0; j < fxPosList.size(); j++) {
                    CompoundTag ft = fxPosList.getCompound(j);
                    FxPair.fromInput(ft.getString("pair")).ifPresent(pair -> {
                        UUID pid = ft.hasUUID("id") ? ft.getUUID("id") : UUID.randomUUID();
                        acc.getFxPositions().add(new com.leif.mcstockmarket.core.FxPosition(
                                pid, pair, ft.getBoolean("short"), ft.getInt("units"),
                                ft.getInt("leverage"), ft.getDouble("entry"),
                                ft.getDouble("margin"), ft.getLong("opened")
                        ));
                    });
                }

                if (at.contains("loan", Tag.TAG_COMPOUND)) {
                    CompoundTag loanTag = at.getCompound("loan");
                    LoanState loan = acc.getLoan();
                    loan.setPrincipal(loanTag.getDouble("principal"));
                    loan.setAccruedInterest(loanTag.getDouble("interest"));
                    loan.setBorrowedTick(loanTag.getLong("borrowed"));
                    loan.setDueTick(loanTag.getLong("due"));
                    loan.setLastInterestDay(loanTag.contains("last_interest_day") ? loanTag.getLong("last_interest_day") : -1L);
                    loan.setOverdueSinceTick(loanTag.contains("overdue_since") ? loanTag.getLong("overdue_since") : -1L);
                    loan.setLastCollectorTick(loanTag.getLong("last_collector"));
                }

                ListTag tradesList = at.getList("trades", Tag.TAG_COMPOUND);
                for (int j = tradesList.size() - 1; j >= 0; j--) {
                    CompoundTag tt = tradesList.getCompound(j);
                    acc.addTradeRecord(new TradeRecord(
                            tt.getLong("tick"), tt.getString("action"), tt.getString("symbol"),
                            tt.getInt("qty"), tt.getDouble("price"), tt.getDouble("total"), tt.getDouble("pnl")
                    ));
                }

                ListTag offlineList = at.getList("offline_summary", Tag.TAG_STRING);
                for (int j = 0; j < offlineList.size(); j++) {
                    acc.addOfflineSummary(offlineList.getString(j));
                }

                acc.setShortSniperActive(at.getBoolean("short_sniper"));
                if (at.contains("last_leaked_day")) acc.setLastLeakedEarningsDay(at.getLong("last_leaked_day"));
                if (at.contains("collector_delay_day")) acc.setDebtCollectorDelayedUntilDay(at.getLong("collector_delay_day"));
                acc.setTotalDividendsEarned(at.getDouble("total_dividends"));
                acc.setHasVendingBuy(at.getBoolean("has_vend_buy"));
                acc.setHasVendingSell(at.getBoolean("has_vend_sell"));
                acc.setReceivedNewspaper(at.getBoolean("received_newspaper"));
                acc.setDailyBkcSubsidyCr(at.getDouble("daily_bkc_sub"));
                acc.setDailyMobBountyCr(at.getDouble("daily_mob_bounty"));

                ListTag optList = at.getList("options", Tag.TAG_COMPOUND);
                for (int j = 0; j < optList.size(); j++) {
                    CompoundTag ot = optList.getCompound(j);
                    StockId.fromCode(ot.getString("stock")).ifPresent(sid -> {
                        try {
                            UUID oid = ot.hasUUID("id") ? ot.getUUID("id") : UUID.randomUUID();
                            var dir = com.leif.mcstockmarket.core.OptionContract.Direction.valueOf(ot.getString("dir"));
                            var tier = com.leif.mcstockmarket.core.OptionContract.Tier.fromCode(ot.getString("tier"));
                            var tenor = com.leif.mcstockmarket.core.OptionContract.Tenor.fromCode(ot.getString("tenor"));
                            acc.getOptionContracts().add(new com.leif.mcstockmarket.core.OptionContract(
                                    oid, sid, dir, tier, tenor,
                                    ot.getDouble("entry"), ot.getDouble("strike"),
                                    ot.getDouble("prem"), ot.getDouble("mult"),
                                    ot.getLong("open_day"), ot.getLong("exp_day")));
                        } catch (IllegalArgumentException ignored) {}
                    });
                }

                ListTag nwList = at.getList("net_worth_hist", Tag.TAG_COMPOUND);
                if (!nwList.isEmpty()) {
                    acc.getNetWorthHistory().clear();
                    for (int j = 0; j < nwList.size(); j++) {
                        acc.recordNetWorthSample(nwList.getCompound(j).getDouble("v"));
                    }
                }

                engine.getAccounts().put(uuid, acc);
            }

            // v2.0.0 Active Board Proposals
            engine.getActiveProposals().clear();
            ListTag propList = tag.getList("board_proposals", Tag.TAG_COMPOUND);
            for (int i = 0; i < propList.size(); i++) {
                CompoundTag pt = propList.getCompound(i);
                StockId.fromCode(pt.getString("stock")).ifPresent(sid -> {
                    UUID pid = pt.hasUUID("id") ? pt.getUUID("id") : UUID.randomUUID();
                    var kind = com.leif.mcstockmarket.core.BoardProposal.Kind.fromCode(pt.getString("kind"));
                    var bp = new com.leif.mcstockmarket.core.BoardProposal(pid, sid, kind,
                            pt.getLong("created_day"), pt.getLong("exp_day"));
                    ListTag vList = pt.getList("votes", Tag.TAG_COMPOUND);
                    for (int j = 0; j < vList.size(); j++) {
                        CompoundTag vt = vList.getCompound(j);
                        if (vt.hasUUID("pid")) {
                            bp.castVote(vt.getUUID("pid"), vt.getBoolean("a"), vt.getInt("w"));
                        }
                    }
                    engine.getActiveProposals().add(bp);
                });
            }

            // NewsEventEngine persistence
            if (tag.contains("news_engine", Tag.TAG_COMPOUND)) {
                CompoundTag nt = tag.getCompound("news_engine");
                if (nt.contains("cycles_until_news")) {
                    data.newsEngine.setCyclesUntilNextNews(nt.getInt("cycles_until_news"));
                }
                StockId.fromCode(nt.getString("next_stock")).ifPresent(data.newsEngine::setNextScheduledStock);
                data.newsEngine.setNextScheduledBullish(nt.getBoolean("next_bullish"));
                data.newsEngine.setPrioritizeScheduledStockNews(nt.getBoolean("prioritize_scheduled"));
                data.newsEngine.getActiveRumors().clear();
                ListTag rumorsList = nt.getList("rumors", Tag.TAG_COMPOUND);
                for (int i = 0; i < rumorsList.size(); i++) {
                    CompoundTag rt = rumorsList.getCompound(i);
                    StockId.fromCode(rt.getString("stock")).ifPresent(sid ->
                            data.newsEngine.getActiveRumors().add(new NewsEventEngine.ActiveRumor(
                                    sid, rt.getBoolean("bullish"), rt.getBoolean("confirm"),
                                    rt.getInt("tmpl"), rt.getInt("resolve"))));
                }
            }

            // Populate full vanilla registry survival vending pool before rotating!
            com.leif.mcstockmarket.events.VendingRegistryCatalogBridge.ensurePopulated();

            // VendingMarketService persistence
            if (tag.contains("vending_market", Tag.TAG_COMPOUND)) {
                CompoundTag vm = tag.getCompound("vending_market");
                data.vendingMarket.setCurrentRotationDay(vm.getLong("rotation_day"));
                loadVendingOffers(vm.getList("daily_sell", Tag.TAG_COMPOUND), data.vendingMarket.getDailySellOffers(), false);
                loadVendingOffers(vm.getList("daily_buyback", Tag.TAG_COMPOUND), data.vendingMarket.getDailyBuybackOffers(), true);
                data.vendingMarket.getFreeListings().clear();
                ListTag freeList = vm.getList("free_listings", Tag.TAG_COMPOUND);
                for (int i = 0; i < freeList.size(); i++) {
                    CompoundTag ft = freeList.getCompound(i);
                    if (!ft.hasUUID("id") || !ft.hasUUID("seller_id")) continue;
                    data.vendingMarket.getFreeListings().add(new VendingMarketService.FreeListing(
                            ft.getUUID("id"),
                            ft.getUUID("seller_id"),
                            ft.getString("seller_name"),
                            ft.getString("item_id"),
                            ft.getString("display_name"),
                            ft.getInt("count"),
                            ft.getDouble("price"),
                            ft.getLong("created"),
                            ft.getString("nbt")
                    ));
                }
                data.vendingMarket.getPendingOnlineOrders().clear();
                ListTag onlineList = vm.getList("online_orders", Tag.TAG_COMPOUND);
                for (int i = 0; i < onlineList.size(); i++) {
                    CompoundTag ot = onlineList.getCompound(i);
                    if (!ot.hasUUID("id") || !ot.hasUUID("buyer_id")) continue;
                    data.vendingMarket.getPendingOnlineOrders().add(new VendingMarketService.OnlineOrder(
                            ot.getUUID("id"),
                            ot.getUUID("buyer_id"),
                            ot.getString("buyer_name"),
                            ot.getString("offer_id"),
                            ot.getString("item_id"),
                            ot.getInt("count"),
                            ot.getDouble("item_price"),
                            ot.getDouble("ship_fee"),
                            ot.getLong("ordered"),
                            ot.getLong("deliver_at")
                    ));
                }
            }
            data.vendingMarket.ensureDailyRotation(engine.getMarketTick() / MarketEngine.TICKS_PER_DAY);

            // v1.9.0 Dedicated 3-Slot Financial Relic Bars
            if (tag.contains("relic_bars", Tag.TAG_LIST)) {
                ListTag relicList = tag.getList("relic_bars", Tag.TAG_COMPOUND);
                for (int i = 0; i < relicList.size(); i++) {
                    CompoundTag rt = relicList.getCompound(i);
                    if (!rt.hasUUID("uuid")) continue;
                    UUID pid = rt.getUUID("uuid");
                    ItemStack[] bar = data.getRelicBar(pid);
                    for (int s = 0; s < RELIC_BAR_SLOTS; s++) {
                        String key = "slot_" + s;
                        if (rt.contains(key, Tag.TAG_COMPOUND)) {
                            bar[s] = ItemStack.parseOptional(registries, rt.getCompound(key));
                        }
                    }
                }
            }
        } catch (Exception e) {
            MCStockMarket.LOGGER.error("Error loading MC Stock Market SavedData; keeping recovered defaults.", e);
        }
        return data;
    }

    private static ListTag saveVendingOffers(List<VendingMarketService.DailyOffer> offers) {
        ListTag list = new ListTag();
        for (VendingMarketService.DailyOffer o : offers) {
            CompoundTag ot = new CompoundTag();
            ot.putString("id", o.getOfferId());
            ot.putString("item", o.getItemId());
            ot.putInt("qty", o.getBundleQty());
            ot.putString("stock", o.getLinkedStock().getCode());
            ot.putString("cat", o.getCategory().getCode());
            ot.putDouble("base", o.getBaseCr());
            ot.putInt("max", o.getMaxStock());
            ot.putInt("used", o.getUsedStock());
            list.add(ot);
        }
        return list;
    }

    private static void loadVendingOffers(ListTag list, List<VendingMarketService.DailyOffer> target, boolean buyback) {
        target.clear();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag ot = list.getCompound(i);
            StockId sid = StockId.fromCode(ot.getString("stock")).orElse(StockId.DSM);
            String offerId = ot.getString("id");
            VendingMarketService.VendingCategory cat = ot.contains("cat")
                    ? VendingMarketService.VendingCategory.fromCode(ot.getString("cat"))
                    : VendingMarketService.inferCategory(offerId, sid);
            target.add(new VendingMarketService.DailyOffer(
                    offerId,
                    ot.getString("item"),
                    ot.getInt("qty"),
                    sid,
                    cat,
                    ot.getDouble("base"),
                    ot.getInt("max"),
                    buyback,
                    ot.getInt("used")
            ));
        }
    }

    private static ListTag saveCandles(List<Candle> candles) {
        ListTag list = new ListTag();
        for (Candle c : candles) {
            CompoundTag ct = new CompoundTag();
            ct.putDouble("o", c.open());
            ct.putDouble("h", c.high());
            ct.putDouble("l", c.low());
            ct.putDouble("c", c.close());
            ct.putDouble("v", c.volume());
            ct.putLong("t", c.tick());
            list.add(ct);
        }
        return list;
    }

    private static void loadCandles(ListTag list, java.util.Deque<Candle> target, double fallbackPrice) {
        target.clear();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag ct = list.getCompound(i);
            double o = ct.getDouble("o");
            double h = ct.getDouble("h");
            double l = ct.getDouble("l");
            double c = ct.getDouble("c");
            double v = ct.getDouble("v");
            long t = ct.getLong("t");
            if (Double.isFinite(o) && Double.isFinite(c) && c > 0.0) {
                target.addLast(new Candle(o, h, l, c, v, t));
            }
        }
        if (target.isEmpty()) {
            target.addLast(Candle.singlePoint(fallbackPrice, 0L));
        }
    }
}
