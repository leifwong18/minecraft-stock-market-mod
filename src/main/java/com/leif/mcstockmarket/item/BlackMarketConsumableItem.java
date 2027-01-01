package com.leif.mcstockmarket.item;

import com.leif.mcstockmarket.core.EngineConfig;
import com.leif.mcstockmarket.core.LoanState;
import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.PlayerAccount;
import com.leif.mcstockmarket.core.StockId;
import com.leif.mcstockmarket.core.StockState;
import com.leif.mcstockmarket.core.VendingMarketService;
import com.leif.mcstockmarket.data.StockMarketSavedData;
import com.leif.mcstockmarket.events.StockAdvancementHelper;
import com.leif.mcstockmarket.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Unified consumable item class for the 4 v1.9.0 Black Market consumables:
 * - LEAKED_EARNINGS_DRAFT: 100% accurately reveals next weekly earnings beat/miss for a stock (1/cycle)
 * - PR_AMNESTY_LETTER: Clears SEC insider penalty OR halves overdue interest & delays Debt Collectors 1 day
 * - EXPRESS_AIRDROP_PASS: Immediately delivers & consolidates all pending online shop orders
 * - SHORT_SNIPER_ORDER: Grants 0% fee + 15% wider liquidation buffer on next short position
 */
public class BlackMarketConsumableItem extends Item {
    public enum Kind {
        LEAKED_EARNINGS_DRAFT("leaked_earnings"),
        PR_AMNESTY_LETTER("pr_amnesty"),
        EXPRESS_AIRDROP_PASS("express_airdrop"),
        SHORT_SNIPER_ORDER("short_sniper");

        private final String key;
        Kind(String key) { this.key = key; }
        public String getKey() { return key; }
    }

    private final Kind kind;

    public BlackMarketConsumableItem(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public Kind getKind() {
        return kind;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide() || !(player instanceof ServerPlayer sp) || sp.getServer() == null) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }

        StockMarketSavedData data = StockMarketSavedData.get(sp.getServer());
        MarketEngine engine = data.getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        PlayerAccount acc = engine.getOrCreateAccount(sp.getUUID(), sp.getName().getString(), cfg);
        long currentDay = engine.getMarketTick() / MarketEngine.TICKS_PER_DAY;
        boolean consumed = false;

        switch (kind) {
            case LEAKED_EARNINGS_DRAFT -> {
                if (acc.getLastLeakedEarningsDay() == engine.getLastEarningsDay() && engine.getLastEarningsDay() >= 0
                        && acc.getLastLeakedEarningsDay() >= 0 && acc.getLastLeakedEarningsDay() == currentDay) {
                    sp.sendSystemMessage(Component.translatable("msg.mc_stock_market.bm.leaked_cooldown"));
                    return InteractionResultHolder.fail(stack);
                }
                // Pick the stock with the strongest current weekly event score divergence (100% accurate preview!)
                List<StockId> inds = StockId.individualStocks();
                StockId best = inds.get(level.random.nextInt(inds.size()));
                double bestAbs = -1.0;
                for (StockId id : inds) {
                    StockState st = engine.getStock(id);
                    double gap = Math.abs(st.getWeeklyEventScore() - st.getExpectedWeeklyScore());
                    if (gap > bestAbs) {
                        bestAbs = gap;
                        best = id;
                    }
                }
                StockState targetState = engine.getStock(best);
                boolean bullish = (targetState.getWeeklyEventScore() >= targetState.getExpectedWeeklyScore());
                // Nudge weekly score slightly in the revealed direction so the forecast stays 100% true!
                targetState.addWeeklyEventScore(bullish ? 15.0 : -15.0);
                long nextEarningsDay = engine.getLastEarningsDay() + Math.max(1, cfg.earningsPeriodDays);
                long daysLeft = Math.max(1L, nextEarningsDay - currentDay);
                acc.setLastLeakedEarningsDay(currentDay);

                sp.sendSystemMessage(Component.translatable(
                        bullish ? "msg.mc_stock_market.bm.leaked_bull" : "msg.mc_stock_market.bm.leaked_bear",
                        best.getCode(), daysLeft));
                level.playSound(null, sp.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.9f, 0.85f);
                consumed = true;
            }
            case PR_AMNESTY_LETTER -> {
                boolean hadSec = acc.isPenaltyTaxActive(engine.getMarketTick());
                LoanState loan = acc.getLoan();
                boolean hadOverdue = loan.hasDebt();
                if (!hadSec && !hadOverdue) {
                    sp.sendSystemMessage(Component.translatable("msg.mc_stock_market.bm.pr_nothing"));
                    return InteractionResultHolder.fail(stack);
                }
                if (hadSec) {
                    acc.setPenaltyTaxUntilTick(0L);
                    sp.sendSystemMessage(Component.translatable("msg.mc_stock_market.bm.pr_sec_cleared"));
                } else {
                    double cut = Math.round(loan.getAccruedInterest() * 0.50 * 100.0) / 100.0;
                    loan.setAccruedInterest(Math.max(0.0, loan.getAccruedInterest() - cut));
                    acc.setDebtCollectorDelayedUntilDay(currentDay + 1L);
                    sp.sendSystemMessage(Component.translatable("msg.mc_stock_market.bm.pr_debt_relief",
                            String.format("%.2f", cut)));
                }
                level.playSound(null, sp.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 1.15f);
                StockAdvancementHelper.grant(sp, "clean_escape");
                consumed = true;
            }
            case EXPRESS_AIRDROP_PASS -> {
                VendingMarketService vm = data.getVendingMarket();
                int marked = vm.markPlayerOrdersDueNow(sp.getUUID(), engine.getMarketTick());
                if (marked <= 0) {
                    sp.sendSystemMessage(Component.translatable("msg.mc_stock_market.bm.airdrop_none"));
                    return InteractionResultHolder.fail(stack);
                }
                VendingMarketService.ConsolidatedShipment shipment = vm.pollAndConsolidateDueOrders(
                        engine, sp.getUUID(), sp.getName().getString(), engine.getMarketTick(), cfg);
                if (shipment != null) {
                    java.util.List<com.leif.mcstockmarket.registry.ModDataComponents.ParcelItemEntry> entries = new java.util.ArrayList<>();
                    for (var o : shipment.orders()) {
                        entries.add(new com.leif.mcstockmarket.registry.ModDataComponents.ParcelItemEntry(o.getItemId(), o.getCount()));
                    }
                    ItemStack parcel = ExpressParcelItem.createConsolidatedParcel(
                            entries, shipment.netPaidCr(), shipment.shippingRefundCr());
                    if (!sp.getInventory().add(parcel)) {
                        sp.drop(parcel, false);
                    }
                    if (shipment.orders().size() >= 2) {
                        StockAdvancementHelper.grant(sp, "bundle_saver");
                    }
                    sp.sendSystemMessage(Component.translatable("msg.mc_stock_market.bm.airdrop_ok",
                            shipment.orders().size(), String.format("%.2f", shipment.shippingRefundCr())));
                    level.playSound(null, sp.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 0.9f, 1.1f);
                    consumed = true;
                }
            }
            case SHORT_SNIPER_ORDER -> {
                if (acc.isShortSniperActive()) {
                    sp.sendSystemMessage(Component.translatable("msg.mc_stock_market.bm.sniper_already"));
                    return InteractionResultHolder.fail(stack);
                }
                acc.setShortSniperActive(true);
                sp.sendSystemMessage(Component.translatable("msg.mc_stock_market.bm.sniper_ok"));
                level.playSound(null, sp.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.6f, 1.4f);
                consumed = true;
            }
        }

        if (consumed) {
            if (!sp.getAbilities().instabuild) {
                stack.shrink(1);
            }
            data.setDirty();
            StockAdvancementHelper.grant(sp, "black_market_regular");
            ModNetwork.syncToPlayer(sp, false, 0);
            return InteractionResultHolder.sidedSuccess(stack, false);
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.mc_stock_market.bm." + kind.getKey() + ".effect")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.mc_stock_market.bm." + kind.getKey() + ".usage")
                .withStyle(ChatFormatting.GRAY));
    }
}
