package com.leif.mcstockmarket.item;

import com.leif.mcstockmarket.core.EarningsService;
import com.leif.mcstockmarket.core.EngineConfig;
import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.PlayerAccount;
import com.leif.mcstockmarket.core.StockId;
import com.leif.mcstockmarket.data.StockMarketSavedData;
import com.leif.mcstockmarket.network.ModNetwork;
import com.leif.mcstockmarket.registry.ModDataComponents;
import com.leif.mcstockmarket.registry.ModItems;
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
import java.util.Optional;

/**
 * Physical paper Stock Certificate carrying DataComponent stock code + share count (v1.6.0).
 * - Blank certificate:
 *   * Right-click -> Opens the Stock Exchange [Supply & Perks] tab directly so you can imprint any stock!
 *   * Shift + Right-click -> Instantly imprints 1 share of your largest stock holding right onto this blank certificate!
 * - Issued certificate (glowing):
 *   * Right-click -> Redeems the shares straight into your securities account!
 */
public class StockCertificateItem extends Item {
    public StockCertificateItem(Properties properties) {
        super(properties);
    }

    public static ItemStack createCertificate(StockId stockId, int shares) {
        ItemStack stack = new ItemStack(ModItems.STOCK_CERTIFICATE.get(), 1);
        stack.set(ModDataComponents.CERTIFICATE_DATA.get(),
                new ModDataComponents.StockCertificateData(stockId.getCode(), shares));
        return stack;
    }

    public static boolean isBlank(ItemStack stack) {
        if (stack.isEmpty() || !stack.is(ModItems.STOCK_CERTIFICATE.get())) return false;
        ModDataComponents.StockCertificateData cert = stack.get(ModDataComponents.CERTIFICATE_DATA.get());
        return cert == null || cert.shares() <= 0;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        ModDataComponents.StockCertificateData cert = stack.get(ModDataComponents.CERTIFICATE_DATA.get());

        // Case 1: Blank Stock Certificate -> Shift+Right-Click auto-imprints 1 share; Normal Right-Click opens Perks tab!
        if (cert == null || cert.shares() <= 0) {
            ItemStack returnStack = stack;
            if (!level.isClientSide() && player instanceof ServerPlayer sp && sp.getServer() != null) {
                StockMarketSavedData data = StockMarketSavedData.get(sp.getServer());
                MarketEngine engine = data.getEngine();
                EngineConfig cfg = EngineConfig.fromModConfig();

                if (sp.isShiftKeyDown()) {
                    PlayerAccount acc = engine.getOrCreateAccount(sp.getUUID(), sp.getName().getString(), cfg);
                    StockId bestStock = null;
                    int bestShares = 0;
                    for (StockId id : StockId.values()) {
                        int unlocked = acc.getUnlockedShares(id, engine.getMarketTick());
                        if (unlocked > bestShares) {
                            bestShares = unlocked;
                            bestStock = id;
                        }
                    }
                    if (bestStock == null || bestShares <= 0) {
                        ModNetwork.sendFeedback(sp, Component.translatable("msg.mc_stock_market.cert_blank_no_shares"), false);
                    } else {
                        var res = EarningsService.withdrawSharesForCertificate(engine, sp.getUUID(),
                                sp.getName().getString(), bestStock, 1, cfg);
                        ModNetwork.sendFeedback(sp, Component.translatable(res.key(), res.args()), res.success());
                        if (res.success()) {
                            ItemStack issued = createCertificate(bestStock, 1);
                            if (sp.getAbilities().instabuild) {
                                // Creative mode: keep blank cert stack and place glowing issued cert in inventory
                                if (!sp.getInventory().add(issued)) {
                                    sp.drop(issued, false);
                                }
                            } else {
                                stack.shrink(1);
                                if (stack.isEmpty()) {
                                    // MUST return `issued` from use(); returning the shrunk empty `stack`
                                    // causes ServerPlayerGameMode.useItem() to overwrite the hand back to AIR!
                                    sp.setItemInHand(hand, issued);
                                    returnStack = issued;
                                } else if (!sp.getInventory().add(issued)) {
                                    sp.drop(issued, false);
                                }
                            }
                            sp.inventoryMenu.broadcastChanges();
                            sp.level().playSound(null, sp.blockPosition(),
                                    SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8f, 1.15f);
                            data.setDirty();
                            ModNetwork.syncToPlayer(sp, false, 0);
                        }
                    }
                } else {
                    // Open Exchange directly on [Supply & Perks] tab (index 2) so player can choose stock & qty!
                    ModNetwork.syncToPlayer(sp, true, 2);
                    ModNetwork.sendFeedback(sp, Component.translatable("msg.mc_stock_market.cert_blank_open"), true);
                }
            }
            return InteractionResultHolder.sidedSuccess(returnStack, level.isClientSide());
        }

        // Case 2: Issued Stock Certificate -> Redeem into securities account!
        Optional<StockId> idOpt = StockId.fromCode(cert.stockCode());
        if (idOpt.isEmpty()) {
            return InteractionResultHolder.fail(stack);
        }

        if (!level.isClientSide() && player instanceof ServerPlayer sp && sp.getServer() != null) {
            StockMarketSavedData data = StockMarketSavedData.get(sp.getServer());
            var res = EarningsService.redeemCertificate(data.getEngine(), sp.getUUID(),
                    sp.getName().getString(), idOpt.get(), cert.shares(), EngineConfig.fromModConfig());
            ModNetwork.sendFeedback(sp, Component.translatable(res.key(), res.args()), res.success());
            if (res.success()) {
                stack.shrink(1);
                sp.inventoryMenu.broadcastChanges();
                com.leif.mcstockmarket.events.StockAdvancementHelper.grant(sp, "paper_wealth", 60.0);
                data.setDirty();
                sp.level().playSound(null, sp.blockPosition(),
                        SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7f, 1.3f);
                ModNetwork.syncToPlayer(sp, false, 0);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        ModDataComponents.StockCertificateData cert = stack.get(ModDataComponents.CERTIFICATE_DATA.get());
        return cert != null && cert.shares() > 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ModDataComponents.StockCertificateData cert = stack.get(ModDataComponents.CERTIFICATE_DATA.get());
        if (cert == null || cert.shares() <= 0) {
            tooltip.add(Component.translatable("tooltip.mc_stock_market.cert.blank").withStyle(ChatFormatting.YELLOW));
            tooltip.add(Component.translatable("tooltip.mc_stock_market.cert.blank_hint").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.mc_stock_market.cert.info",
                    cert.stockCode(), cert.shares()).withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.translatable("tooltip.mc_stock_market.cert.redeem").withStyle(ChatFormatting.GREEN));
        }
    }
}
