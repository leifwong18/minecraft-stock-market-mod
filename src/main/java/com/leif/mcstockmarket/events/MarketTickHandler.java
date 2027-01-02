package com.leif.mcstockmarket.events;

import com.leif.mcstockmarket.core.EngineConfig;
import com.leif.mcstockmarket.core.FinanceService;
import com.leif.mcstockmarket.core.LoanState;
import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.NewsEventEngine;
import com.leif.mcstockmarket.core.PlayerAccount;
import com.leif.mcstockmarket.core.StockId;
import com.leif.mcstockmarket.data.StockMarketSavedData;
import com.leif.mcstockmarket.network.ModNetwork;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.raid.Raid;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class MarketTickHandler {
    private static boolean wasNight = false;
    private static final Set<Integer> PROCESSED_RAID_IDS = new HashSet<>();

    public static void resetSessionState() {
        wasNight = false;
        PROCESSED_RAID_IDS.clear();
    }

    public static void checkRankPromotion(ServerPlayer player,
                                          com.leif.mcstockmarket.core.TraderRank before,
                                          com.leif.mcstockmarket.core.TraderRank after) {
        if (player == null || before == null || after == null || after.getLevel() <= before.getLevel()) {
            return;
        }
        Component rankName = Component.translatable(after.getTranslationKey());
        player.sendSystemMessage(Component.translatable("msg.mc_stock_market.rank_up", rankName));
        player.level().playSound(null, player.blockPosition(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.15f);
        MajorShareholderHandler.spawnCelebrationFirework(player);
        ModNetwork.sendToast(player, "toast.mc_stock_market.rank_up_title", after.getTranslationKey(), false);
    }

    public static int deliverDueOnlineParcels(MinecraftServer server, StockMarketSavedData data) {
        if (server == null || data == null) return 0;
        MarketEngine engine = data.getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        long now = engine.getMarketTick();
        int deliveredParcels = 0;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            var shipment = data.getVendingMarket().pollAndConsolidateDueOrders(
                    engine, player.getUUID(), player.getName().getString(), now, cfg);
            if (shipment == null || shipment.orders().isEmpty()) continue;

            List<com.leif.mcstockmarket.registry.ModDataComponents.ParcelItemEntry> entries = new java.util.ArrayList<>();
            for (var order : shipment.orders()) {
                entries.add(new com.leif.mcstockmarket.registry.ModDataComponents.ParcelItemEntry(
                        order.getItemId(), order.getCount()));
            }
            net.minecraft.world.item.ItemStack parcel =
                    com.leif.mcstockmarket.item.ExpressParcelItem.createConsolidatedParcel(
                            entries, shipment.netPaidCr(), shipment.shippingRefundCr());
            if (!player.getInventory().add(parcel)) {
                player.drop(parcel, false);
            }
            deliveredParcels++;
            player.inventoryMenu.broadcastChanges();
            player.containerMenu.broadcastChanges();
            player.level().playSound(null, player.blockPosition(),
                    SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.9f, 1.2f);
            if (shipment.shippingRefundCr() > 0.01) {
                player.sendSystemMessage(Component.translatable("msg.mc_stock_market.online.delivered_bundle",
                        shipment.orders().size(), String.format("%.2f", shipment.shippingRefundCr())));
                StockAdvancementHelper.grant(player, "bundle_saver", 80.0);
            } else {
                player.sendSystemMessage(Component.translatable("msg.mc_stock_market.online.delivered",
                        shipment.orders().size()));
            }
            ModNetwork.sendToast(player, "toast.mc_stock_market.parcel_arrived_title",
                    Component.translatable("toast.mc_stock_market.parcel_arrived_body", shipment.orders().size()).getString(), false);
            ModNetwork.syncToPlayer(player, false, 0);
        }
        if (deliveredParcels > 0) {
            data.setDirty();
        }
        return deliveredParcels;
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketEngine engine = data.getEngine();
        NewsEventEngine newsEngine = data.getNewsEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();

        engine.advanceTick(1L);
        long tick = engine.getMarketTick();
        ServerLevel overworld = server.overworld();
        long worldDayTime = Math.floorMod(overworld.getDayTime(), MarketEngine.TICKS_PER_DAY);
        long worldDay = overworld.getDayTime() / MarketEngine.TICKS_PER_DAY;
        engine.setCurrentWorldDayTime(worldDayTime);

        // Tick active IGS Private Security Iron Golems every 0.5s (10 ticks)
        if (tick % 10L == 0L) {
            IgsSecurityHandler.tickActiveGuards(server);
        }

        // Check world phase, raids, mature online deliveries, and day/night market open/close once per second
        if (tick % 20L == 0L) {
            checkWorldPhaseAndRaids(server, engine, cfg, data);
            deliverDueOnlineParcels(server, data);

            boolean isDayHours = worldDayTime < MarketEngine.MARKET_CLOSE_TIME;
            if (cfg.enableNightMarketClose) {
                if (!isDayHours && engine.isMarketOpen()) {
                    triggerEveningMarketClose(server, data, cfg);
                } else if (isDayHours && !engine.isMarketOpen()) {
                    triggerMorningMarketOpen(server, data, cfg, worldDay);
                }
            } else {
                if (!engine.isMarketOpen()) {
                    engine.setMarketOpen(true);
                }
                if (worldDay > engine.getLastProcessedDay()) {
                    triggerEveningMarketClose(server, data, cfg);
                    triggerMorningMarketOpen(server, data, cfg, worldDay);
                }
            }
        }

        // Apply periodic Major Shareholder & Board Director survival buffs every 2 seconds
        if (tick % 40L == 0L) {
            MajorShareholderHandler.tickPeriodicBuffs(server, engine, cfg);
        }

        // 2-Second Live Intraday Tick (evolves live price & rightmost candle while market is open; stays frozen at night!)
        int liveStep = Math.max(10, cfg.realtimeTickTicks);
        int candleStep = Math.max(60, cfg.candlePeriodTicks);
        if (tick % liveStep == 0L) {
            if (!engine.isTradingHaltedForNight(cfg)) {
                MarketEngine.CycleResult stepRes = engine.stepIntradayTick(cfg);
                handleCycleEvents(server, engine, stepRes);
                if (tick % candleStep == 0L) {
                    engine.sealIntradayCandle(cfg);
                }
                processPostSettlementOrdersAndMargin(server, data, cfg);
                processOnlineOverdueDebtors(server, data, cfg);
            }

            // Periodic AI news & environmental check (~every 30s = 600 ticks)
            if (tick % 600L == 0L) {
                int online = Math.max(1, server.getPlayerCount());
                applyPreSettlementEnvironmentEffects(server, engine, online, cfg);
                List<NewsEventEngine.NewsBroadcast> newsList = newsEngine.onCycleTick(engine, online, cfg);
                broadcastNews(server, engine, newsList);
                if (newsList.isEmpty()) {
                    pushLiveAiBriefing(engine);
                }
                data.setDirty();
            }

            ModNetwork.syncAllOnlinePlayers(server);
        }
    }

    /**
     * Triggered at Overworld 06:00 (dayTime == 0) OR immediately when players sleep through the night!
     */
    public static void triggerMorningMarketOpen(MinecraftServer server, StockMarketSavedData data,
                                                EngineConfig cfg, long worldDay) {
        MarketEngine engine = data.getEngine();
        MarketEngine.DayOpenReport openRep = engine.openTradingDay(cfg);
        long effDay = Math.max(worldDay, engine.getLastProcessedDay() + 1L);
        engine.setLastProcessedDay(effDay);

        boolean seasonChanged = engine.onNewDayMacroCheck(effDay);
        data.getVendingMarket().ensureDailyRotation(effDay);
        for (PlayerAccount acc : engine.getAccounts().values()) {
            acc.checkDailyReset(effDay);
        }
        FinanceService.accrueDailyLoanInterest(engine, effDay, cfg);

        // Resolve any expired Board Proposals
        var expiredRes = com.leif.mcstockmarket.core.BoardVotingService.resolveExpiredProposals(
                engine, engine.getTradingDayCount(), cfg);
        for (var r : expiredRes) {
            broadcastBoardResolution(server, engine, r);
        }

        // Morning Opening Bell + Opening Gap Briefing
        Component openMsg = Component.translatable("news.mc_stock_market.market_open_bell",
                openRep.tradingDay(),
                openRep.biggestGapStock().getCode(),
                String.format("%+.2f%%", openRep.biggestGapPct() * 100.0),
                String.format("%.2f", openRep.etfOpenPrice()));
        engine.setLatestHeadline(openMsg.getString());
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            p.sendSystemMessage(openMsg);
            p.level().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.9f, 1.15f);
            ModNetwork.sendToast(p, "toast.mc_stock_market.market_open_title",
                    "Day " + openRep.tradingDay() + " | " + openRep.biggestGapStock().getCode()
                            + " " + String.format("%+.1f%%", openRep.biggestGapPct() * 100.0), false);
        }

        if (seasonChanged) {
            var s = engine.getMacroSeason();
            Component msg = Component.translatable("news.mc_stock_market.macro_shift",
                    Component.translatable(s.getNameTranslationKey()),
                    Component.translatable(s.getDescTranslationKey()));
            engine.setLatestHeadline(msg.getString());
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                p.sendSystemMessage(msg);
                ModNetwork.sendToast(p, "toast.mc_stock_market.macro_title", s.getNameTranslationKey(), false);
            }
        }

        if (effDay - engine.getLastEarningsDay() >= cfg.earningsPeriodDays) {
            engine.setLastEarningsDay(effDay);
            runWeeklyDividends(server, data, cfg);
        }
        data.setDirty();
        ModNetwork.syncAllOnlinePlayers(server);
    }

    /**
     * Triggered at Overworld 19:00 (dayTime == 13,000): locks today's Daily K-line, settles options, and opens Board Proposals.
     */
    public static void triggerEveningMarketClose(MinecraftServer server, StockMarketSavedData data, EngineConfig cfg) {
        MarketEngine engine = data.getEngine();
        MarketEngine.CycleResult closeRes = engine.closeTradingDay(cfg);
        handleCycleEvents(server, engine, closeRes);

        // Settle expiring Short-Term Option Contracts at today's official closing price!
        var optEvents = com.leif.mcstockmarket.core.OptionService.settleExpiringOptions(engine, engine.getTradingDayCount());
        for (var ev : optEvents) {
            ServerPlayer sp = server.getPlayerList().getPlayer(ev.playerId());
            if (sp != null) {
                if (ev.won()) {
                    sp.sendSystemMessage(Component.translatable("msg.mc_stock_market.option.settled_win",
                            ev.stockId().getCode(), ev.direction().name(),
                            String.format("%.2f", ev.closePrice()), String.format("%.2f", ev.payoutCr())));
                    sp.level().playSound(null, sp.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1.25f);
                    ModNetwork.sendToast(sp, "toast.mc_stock_market.option_win_title",
                            ev.stockId().getCode() + " +" + String.format("%.1f CR", ev.payoutCr()), false);
                    if (ev.payoutCr() - ev.premiumCr() >= 300.0) {
                        MajorShareholderHandler.spawnCelebrationFirework(sp);
                    }
                } else {
                    sp.sendSystemMessage(Component.translatable("msg.mc_stock_market.option.settled_loss",
                            ev.stockId().getCode(), ev.direction().name(),
                            String.format("%.2f", ev.closePrice()), String.format("%.2f", ev.strikePrice())));
                }
            }
        }

        // Generate Board of Directors proposals every 2 trading days
        var newProps = com.leif.mcstockmarket.core.BoardVotingService.maybeGenerateProposals(
                engine, engine.getTradingDayCount(), cfg);
        for (var prop : newProps) {
            for (var dir : com.leif.mcstockmarket.core.BoardVotingService.findBoardDirectors(engine, prop.getStockId(), cfg)) {
                ServerPlayer sp = server.getPlayerList().getPlayer(dir.getPlayerId());
                if (sp != null) {
                    sp.sendSystemMessage(Component.translatable("msg.mc_stock_market.board.new_proposal", prop.getStockId().getCode()));
                    ModNetwork.sendToast(sp, "toast.mc_stock_market.board_proposal_title", prop.getStockId().getCode(), false);
                }
            }
        }

        // Evening Closing Bell
        double etfClose = engine.getStock(StockId.ETF).getPrice();
        double etfChg = engine.getStock(StockId.ETF).getChangePercent() * 100.0;
        Component closeMsg = Component.translatable("news.mc_stock_market.market_close_bell",
                engine.getTradingDayCount(), String.format("%.2f", etfClose), String.format("%+.2f%%", etfChg));
        engine.setLatestHeadline(closeMsg.getString());
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            p.sendSystemMessage(closeMsg);
            p.level().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.8f, 0.75f);
        }
        data.setDirty();
        ModNetwork.syncAllOnlinePlayers(server);
    }

    public static void broadcastBoardResolution(MinecraftServer server, MarketEngine engine,
                                                com.leif.mcstockmarket.core.BoardVotingService.ResolutionOutcome r) {
        if (server == null || r == null) return;
        Component msg = Component.translatable(r.summaryKey(), r.summaryArgs());
        engine.setLatestHeadline(msg.getString());
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            p.sendSystemMessage(msg);
            p.level().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.7f, 1.1f);
        }
    }

    public static void processPostSettlementOrdersAndMargin(MinecraftServer server,
                                                            StockMarketSavedData data,
                                                            EngineConfig cfg) {
        MarketEngine engine = data.getEngine();

        List<FinanceService.OrderTriggerEvent> triggered = FinanceService.processLimitOrders(engine, cfg);
        for (FinanceService.OrderTriggerEvent ev : triggered) {
            ServerPlayer player = server.getPlayerList().getPlayer(ev.playerId());
            if (player != null) {
                player.sendSystemMessage(Component.translatable("msg.mc_stock_market.order_triggered",
                        ev.type().name(), ev.stockId().getCode(), ev.sharesSold(),
                        String.format("%.2f", ev.price()), String.format("%.2f", ev.proceeds()),
                        String.format("%+.2f", ev.pnl())));
                player.level().playSound(null, player.blockPosition(),
                        SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7f, 1.3f);
                if (ev.pnl() >= 300.0) {
                    MajorShareholderHandler.spawnCelebrationFirework(player);
                }
            }
        }

        Set<UUID> onlineIds = new HashSet<>();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            onlineIds.add(p.getUUID());
        }
        List<FinanceService.MarginLiquidationEvent> liqs = FinanceService.processMarginLiquidations(engine, onlineIds, cfg);
        for (FinanceService.MarginLiquidationEvent ev : liqs) {
            Component alert = Component.translatable("news.mc_stock_market.margin_liquidated",
                    ev.playerName(), ev.stockId().getCode(), ev.leverage(),
                    ev.isShort() ? "SHORT" : "LONG", String.format("%.2f", ev.lostMargin()));
            engine.setLatestHeadline(alert.getString());
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                p.sendSystemMessage(alert);
            }
            ServerPlayer victim = server.getPlayerList().getPlayer(ev.playerId());
            if (victim != null) {
                victim.level().playSound(null, victim.blockPosition(),
                        SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.7f, 0.8f);
                // Real survival consequence: brief 10s Weakness I ("shell-shocked") on margin liquidation
                victim.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.WEAKNESS, 200, 0, false, true, true));
                ModNetwork.sendToast(victim, "toast.mc_stock_market.margin_liq_title",
                        ev.stockId().getCode() + " -" + String.format("%.1f CR", ev.lostMargin()), true);
            }
        }

        List<FinanceService.FxLiquidationEvent> fxLiqs = FinanceService.processFxLiquidations(engine, onlineIds, cfg);
        for (FinanceService.FxLiquidationEvent ev : fxLiqs) {
            Component alert = Component.translatable("news.mc_stock_market.margin_liquidated",
                    ev.playerName(), ev.pair().getCode(), ev.leverage(),
                    ev.isShort() ? "SHORT" : "LONG", String.format("%.2f", ev.lostMargin()));
            engine.setLatestHeadline(alert.getString());
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                p.sendSystemMessage(alert);
            }
            ServerPlayer victim = server.getPlayerList().getPlayer(ev.playerId());
            if (victim != null) {
                victim.level().playSound(null, victim.blockPosition(),
                        SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.7f, 0.8f);
                victim.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.WEAKNESS, 200, 0, false, true, true));
                ModNetwork.sendToast(victim, "toast.mc_stock_market.margin_liq_title",
                        ev.pair().getCode() + " -" + String.format("%.1f CR", ev.lostMargin()), true);
            }
        }
    }

    private static void processOnlineOverdueDebtors(MinecraftServer server, StockMarketSavedData data, EngineConfig cfg) {
        MarketEngine engine = data.getEngine();
        long now = engine.getMarketTick();

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PlayerAccount acc = engine.getAccounts().get(player.getUUID());
            if (acc == null) continue;
            LoanState loan = acc.getLoan();
            if (!loan.isOverdue(now)) continue;

            if (loan.getOverdueSinceTick() < 0L) {
                loan.setOverdueSinceTick(now);
            }

            // Seize cash, stocks, and inventory items (exempting stock_phone)
            DebtEnforcementHandler.enforceSeizureOnPlayer(player, data, cfg);

            // If still in debt after seizure & overdue >= 1 day, spawn Debt Collectors every half-day (unless PR Amnesty delayed)
            long curDay = now / MarketEngine.TICKS_PER_DAY;
            if (loan.hasDebt() && cfg.enableDebtCollectors
                    && curDay >= acc.getDebtCollectorDelayedUntilDay()
                    && (now - loan.getOverdueSinceTick()) >= MarketEngine.TICKS_PER_DAY
                    && (now - loan.getLastCollectorTick()) >= (MarketEngine.TICKS_PER_DAY / 2L)) {
                loan.setLastCollectorTick(now);
                DebtEnforcementHandler.spawnDebtCollectors(player, engine);
                data.setDirty();
            }
        }
    }

    public static void runWeeklyDividends(MinecraftServer server, StockMarketSavedData data, EngineConfig cfg) {
        runWeeklyEarningsAndDividends(server, data, cfg);
    }

    public static void runWeeklyEarningsAndDividends(MinecraftServer server, StockMarketSavedData data, EngineConfig cfg) {
        MarketEngine engine = data.getEngine();
        List<com.leif.mcstockmarket.core.EarningsService.EarningsReport> reports =
                com.leif.mcstockmarket.core.EarningsService.settleEarningsSeason(engine);

        for (com.leif.mcstockmarket.core.EarningsService.EarningsReport r : reports) {
            if (r.isBeat() || r.isMiss()) {
                String key = r.isBeat() ? "news.mc_stock_market.earnings_beat" : "news.mc_stock_market.earnings_miss";
                Component msg = Component.translatable(key,
                        r.stockId().getCode(),
                        String.format("%.1f", r.actualScore()),
                        String.format("%.1f", r.expectedScore()),
                        String.format("%+.2f%%", r.gapPct() * 100.0),
                        String.format("%.2f", r.newPrice()));
                engine.setLatestHeadline(msg.getString());
                for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                    player.sendSystemMessage(msg);
                    if (r.isBeat()) {
                        player.level().playSound(null, player.blockPosition(),
                                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5f, 1.2f);
                        ModNetwork.sendToast(player, "toast.mc_stock_market.earnings_beat_title",
                                r.stockId().getCode() + " " + String.format("%+.1f%%", r.gapPct() * 100.0), false);
                    }
                }
            }
        }

        List<FinanceService.DividendPayout> payouts = FinanceService.distributeWeeklyDividends(engine, cfg);
        for (FinanceService.DividendPayout p : payouts) {
            PlayerAccount pa = engine.getAccounts().get(p.playerId());
            if (pa != null) {
                pa.addDividendsEarned(p.cashDividend());
                ServerPlayer sp = server.getPlayerList().getPlayer(p.playerId());
                if (sp != null && pa.getTotalDividendsEarned() >= 1000.0) {
                    StockAdvancementHelper.grant(sp, "dividend_earner", 150.0);
                }
            }
        }
        MajorShareholderHandler.deliverWeeklyDividends(server, payouts);
    }

    private static void checkWorldPhaseAndRaids(MinecraftServer server, MarketEngine engine,
                                                EngineConfig cfg, StockMarketSavedData data) {
        ServerLevel overworld = server.overworld();
        int online = Math.max(1, server.getPlayerCount());
        double envMult = engine.resolveAdaptiveMode(online, cfg).getEnvMultiplier();

        long dayTime = overworld.getDayTime() % 24_000L;
        boolean isNight = dayTime >= 13_000L && dayTime < 23_000L;
        if (isNight && !wasNight) {
            engine.injectSystemSentiment(StockId.VAG, +15.0 * envMult, true);
            int moonPhase = overworld.getMoonPhase();
            if (moonPhase == 0) {
                engine.injectSystemSentiment(StockId.IGS, +20.0 * envMult, true);
                WorldEventListener.checkSystemFlash(server, engine, StockId.IGS, "news.mc_stock_market.event.igs_full_moon");
            } else if (moonPhase == 4) {
                engine.injectSystemSentiment(StockId.IGS, -15.0 * envMult, true);
            }
            data.setDirty();
        }
        wasNight = isNight;

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.level() instanceof ServerLevel sl) {
                Raid raid = sl.getRaidAt(player.blockPosition());
                if (raid != null && raid.isActive() && PROCESSED_RAID_IDS.add(raid.getId())) {
                    engine.injectSystemSentiment(StockId.IGS, +45.0 * envMult, true);
                    WorldEventListener.checkSystemFlash(server, engine, StockId.IGS, "news.mc_stock_market.event.igs_raid");
                    data.setDirty();
                }
            }
        }
        if (PROCESSED_RAID_IDS.size() > 64) {
            PROCESSED_RAID_IDS.clear();
        }
    }

    private static void applyPreSettlementEnvironmentEffects(MinecraftServer server, MarketEngine engine,
                                                             int online, EngineConfig cfg) {
        ServerLevel overworld = server.overworld();
        double envMult = engine.resolveAdaptiveMode(online, cfg).getEnvMultiplier();

        if (overworld.isThundering()) {
            engine.injectSystemSentiment(StockId.RST, -10.0 * envMult, true);
            WorldEventListener.checkSystemFlash(server, engine, StockId.RST, "news.mc_stock_market.event.rst_thunder");
        } else if (overworld.isRaining()) {
            // v2.0.0 Rainy weather gently boosts VAG agriculture (favorable harvest outlook!)
            engine.injectSystemSentiment(StockId.VAG, +6.0 * envMult, true);
        }

        int placed = WorldEventListener.consumeCycleBlocksPlaced();
        if (placed < 20 && !server.getPlayerList().getPlayers().isEmpty()) {
            engine.injectSystemSentiment(StockId.BKC, -8.0, true);
        }
    }

    public static void pushLiveAiBriefing(MarketEngine engine) {
        StockId best = StockId.DSM;
        StockId worst = StockId.DSM;
        double bestChg = -Double.MAX_VALUE;
        double worstChg = Double.MAX_VALUE;
        for (StockId id : StockId.individualStocks()) {
            double chg = engine.getStock(id).getChangePercent();
            if (chg > bestChg) { bestChg = chg; best = id; }
            if (chg < worstChg) { worstChg = chg; worst = id; }
        }
        double etfPrice = engine.getStock(StockId.ETF).getPrice();
        double etfChg = engine.getStock(StockId.ETF).getChangePercent() * 100.0;
        String key = etfChg >= 0.5 ? "news.mc_stock_market.ai_brief.bull"
                : (etfChg <= -0.5 ? "news.mc_stock_market.ai_brief.bear" : "news.mc_stock_market.ai_brief.mix");
        Component msg = Component.translatable(key,
                String.format("%.1f", etfPrice),
                String.format("%+.2f%%", etfChg),
                best.getCode(), String.format("%+.2f%%", bestChg * 100.0),
                worst.getCode(), String.format("%+.2f%%", worstChg * 100.0));
        engine.setLatestHeadline(msg.getString());
    }

    public static void broadcastNews(MinecraftServer server, MarketEngine engine,
                                     List<NewsEventEngine.NewsBroadcast> broadcasts) {
        for (NewsEventEngine.NewsBroadcast b : broadcasts) {
            Component msg = Component.translatable(b.translationKey(), b.args());
            engine.setLatestHeadline(msg.getString());
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                player.sendSystemMessage(msg);
                if ("CONFIRM".equals(b.kind()) || "DEBUNK".equals(b.kind())
                        || "GLOBAL".equals(b.kind()) || "FX".equals(b.kind())) {
                    player.level().playSound(null, player.blockPosition(),
                            SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 0.5f,
                            b.sentimentDelta() >= 0 ? 1.3f : 0.7f);
                }
            }
        }
    }

    public static void handleCycleEvents(MinecraftServer server, MarketEngine engine, MarketEngine.CycleResult result) {
        for (MarketEngine.CycleEvent ev : result.events()) {
            Component msg = Component.translatable(ev.translationKey(), ev.args());
            engine.setLatestHeadline(msg.getString());
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                player.sendSystemMessage(msg);
                if ("BREAKER_START".equals(ev.type()) || "BANKRUPTCY".equals(ev.type())) {
                    player.level().playSound(null, player.blockPosition(),
                            SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.7f, 0.6f);
                }
            }
        }
    }
}
