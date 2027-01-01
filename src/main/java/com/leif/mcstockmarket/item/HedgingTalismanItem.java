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
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Hedging Talisman Relic (durability 8, repairable with Emeralds).
 * Works passively from ANY backpack slot OR the dedicated 3-Slot Financial Relic Bar (halves SEC insider penalty & shields from debt collectors).
 * Right-click equips straight into the Financial Relic Bar!
 */
public class HedgingTalismanItem extends Item {
    public HedgingTalismanItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            if (sp.isShiftKeyDown()) {
                ModNetwork.syncToPlayer(sp, true, ModNetwork.TAB_RELIC_BAR);
                return InteractionResultHolder.sidedSuccess(stack, false);
            }
            if (RelicHelper.equipFromHand(sp, hand)) {
                ModNetwork.syncToPlayer(sp, false, 0);
                return InteractionResultHolder.sidedSuccess(sp.getItemInHand(hand), false);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return repair.is(Items.EMERALD) || super.isValidRepairItem(toRepair, repair);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.mc_stock_market.hedging_talisman.effect").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.mc_stock_market.hedging_talisman.usage").withStyle(ChatFormatting.GRAY));
    }
}
