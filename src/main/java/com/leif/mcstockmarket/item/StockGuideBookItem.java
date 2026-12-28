package com.leif.mcstockmarket.item;

import com.leif.mcstockmarket.client.ClientHooks;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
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
 * Multilingual Stock Market Player Guide Book automatically given to every player on first join.
 * Renders dynamically in the client's currently selected Minecraft language (en_us, zh_cn, zh_tw, zh_hk [Cantonese]).
 */
public class StockGuideBookItem extends Item {
    public StockGuideBookItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide() && net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) {
            ClientHooks.openGuideBook();
        } else if (!level.isClientSide()) {
            level.playSound(null, player.blockPosition(),
                    SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.7f, 1.0f);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.mc_stock_market.guide_book").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.mc_stock_market.guide_book.lang").withStyle(ChatFormatting.GREEN));
    }
}
