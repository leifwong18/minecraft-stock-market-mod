package com.leif.mcstockmarket.item;

import com.leif.mcstockmarket.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Handheld Online CR Vending Terminal (v1.8.0):
 * Right-click anywhere in the world to order categorized goods with a modest shipping fee.
 * Orders arrive in 1 Minecraft day as a 1-slot Express Parcel, and are 100% refundable before delivery!
 */
public class OnlineShopItem extends Item {
    public OnlineShopItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            ModNetwork.syncToPlayer(sp, true, ModNetwork.SCREEN_ONLINE_SHOP);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.mc_stock_market.online_shop.line1").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.mc_stock_market.online_shop.line2").withStyle(ChatFormatting.GRAY));
    }
}
