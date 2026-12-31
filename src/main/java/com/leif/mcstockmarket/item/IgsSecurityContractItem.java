package com.leif.mcstockmarket.item;

import com.leif.mcstockmarket.events.IgsSecurityHandler;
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
 * Physical IGS Security Contract item (v1.7.0).
 * Right-click deploys 1 Standard IGS Private Security Iron Golem immediately on the spot (no extra CR cost).
 */
public class IgsSecurityContractItem extends Item {
    public IgsSecurityContractItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            boolean deployed = IgsSecurityHandler.deployFromContract(sp);
            if (deployed) {
                if (!sp.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                sp.inventoryMenu.broadcastChanges();
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.mc_stock_market.igs_contract.desc").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.mc_stock_market.igs_contract.hint").withStyle(ChatFormatting.GRAY));
    }
}
