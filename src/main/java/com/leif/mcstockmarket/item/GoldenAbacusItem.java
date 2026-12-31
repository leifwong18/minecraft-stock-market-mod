package com.leif.mcstockmarket.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Golden Abacus Relic (durability 45, repairable with Gold Ingots).
 * Holding in offhand or hotbar reduces stock & FX trading fees/taxes by 30% (1 durability per completed trade).
 */
public class GoldenAbacusItem extends Item {
    public GoldenAbacusItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return repair.is(Items.GOLD_INGOT) || super.isValidRepairItem(toRepair, repair);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.mc_stock_market.golden_abacus.effect").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.mc_stock_market.golden_abacus.usage").withStyle(ChatFormatting.GRAY));
    }
}
