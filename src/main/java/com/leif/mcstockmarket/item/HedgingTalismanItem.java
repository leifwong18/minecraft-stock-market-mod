package com.leif.mcstockmarket.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Hedging Talisman Relic (durability 8, repairable with Emeralds or Gold Ingots).
 * - Halves SEC insider windfall audit confiscation (consumes 2 durability).
 * - Grants Resistance II + Absorption II (6s) and knocks back Exchange Debt Collectors / Raiders on hit
 *   with a 15s internal cooldown (consumes 1 durability).
 */
public class HedgingTalismanItem extends Item {
    public HedgingTalismanItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return repair.is(Items.EMERALD) || repair.is(Items.GOLD_INGOT) || super.isValidRepairItem(toRepair, repair);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.mc_stock_market.hedging_talisman.sec").withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.translatable("tooltip.mc_stock_market.hedging_talisman.shield").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.mc_stock_market.hedging_talisman.usage").withStyle(ChatFormatting.GRAY));
    }
}
