package com.leif.mcstockmarket.item;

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
 * The Block Street Daily (v1.9.0):
 * Right-click right from your inventory anytime to read today's Macro Season, Top Gainer/Loser,
 * Market Headlines, Vending Machine Daily Spotlight, and Earnings Countdown!
 * Exempt from overdue debt seizure.
 */
public class DailyNewspaperItem extends Item {
    public DailyNewspaperItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            level.playSound(null, sp.blockPosition(),
                    SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.8f, 1.05f);
            ModNetwork.syncToPlayer(sp, true, ModNetwork.TAB_NEWSPAPER);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.mc_stock_market.newspaper.line1").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.mc_stock_market.newspaper.line2").withStyle(ChatFormatting.GRAY));
    }
}
