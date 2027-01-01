package com.leif.mcstockmarket.item;

import com.leif.mcstockmarket.network.ParcelUnboxPayload;
import com.leif.mcstockmarket.registry.ModDataComponents;
import com.leif.mcstockmarket.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * 1-Slot Wall Street Express Parcel delivered after Online Shop orders mature (v1.8.0).
 * Right-clicking opens the crisp 60 FPS animated ParcelUnboxScreen revealing the contents
 * and offering a 1-click "Claim to Inventory" button (parcel stays safe until claimed!).
 */
public class ExpressParcelItem extends Item {
    public ExpressParcelItem(Properties properties) {
        super(properties);
    }

    public static ItemStack createParcel(String itemId, int count, double totalPaidCr) {
        ItemStack stack = new ItemStack(ModItems.EXPRESS_PARCEL.get(), 1);
        stack.set(ModDataComponents.PARCEL_DATA.get(),
                new ModDataComponents.ParcelData(itemId, Math.max(1, count), Math.max(0.0, totalPaidCr)));
        return stack;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            ModDataComponents.ParcelData pd = stack.get(ModDataComponents.PARCEL_DATA.get());
            if (pd == null || pd.count() <= 0) {
                sp.sendSystemMessage(Component.translatable("msg.mc_stock_market.parcel.empty"));
                return InteractionResultHolder.fail(stack);
            }
            sp.level().playSound(null, sp.blockPosition(),
                    SoundEvents.BUNDLE_REMOVE_ONE, SoundSource.PLAYERS, 0.85f, 1.15f);
            PacketDistributor.sendToPlayer(sp, new ParcelUnboxPayload(
                    hand == InteractionHand.MAIN_HAND ? 0 : 1,
                    pd.itemId(), pd.count(), pd.totalPaidCr()));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(ModDataComponents.PARCEL_DATA.get());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ModDataComponents.ParcelData pd = stack.get(ModDataComponents.PARCEL_DATA.get());
        if (pd != null) {
            ResourceLocation rl = ResourceLocation.tryParse(pd.itemId());
            Item item = rl != null ? BuiltInRegistries.ITEM.get(rl) : Items.AIR;
            Component itemName = item != Items.AIR ? item.getDescription() : Component.literal(pd.itemId());
            tooltip.add(Component.translatable("tooltip.mc_stock_market.parcel.contents",
                    itemName, pd.count()).withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.translatable("tooltip.mc_stock_market.parcel.hint").withStyle(ChatFormatting.AQUA));
        } else {
            tooltip.add(Component.translatable("tooltip.mc_stock_market.parcel.empty").withStyle(ChatFormatting.GRAY));
        }
    }
}
