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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 1-Slot Consolidated Wall Street Express Parcel (v1.8.1):
 * Holds 1 or many items ordered on the same Minecraft day inside a single inventory slot!
 * Right-click plays the crisp 60 FPS animated ParcelUnboxScreen revealing all items inside
 * (plus any combined-shipping refund received) and a 1-click "Claim All to Inventory" button.
 */
public class ExpressParcelItem extends Item {
    public ExpressParcelItem(Properties properties) {
        super(properties);
    }

    public static ItemStack createParcel(String itemId, int count, double totalPaidCr) {
        return createConsolidatedParcel(
                List.of(new ModDataComponents.ParcelItemEntry(itemId, Math.max(1, count))),
                totalPaidCr, 0.0);
    }

    public static ItemStack createConsolidatedParcel(List<ModDataComponents.ParcelItemEntry> rawItems,
                                                     double totalPaidCr, double shippingRefundCr) {
        // Merge duplicate itemIds cleanly while preserving order
        Map<String, Integer> merged = new LinkedHashMap<>();
        for (var e : rawItems) {
            if (e != null && e.itemId() != null && e.count() > 0) {
                merged.merge(e.itemId(), e.count(), Integer::sum);
            }
        }
        List<ModDataComponents.ParcelItemEntry> compact = merged.entrySet().stream()
                .map(en -> new ModDataComponents.ParcelItemEntry(en.getKey(), en.getValue()))
                .toList();
        ItemStack stack = new ItemStack(ModItems.EXPRESS_PARCEL.get(), 1);
        stack.set(ModDataComponents.PARCEL_DATA.get(),
                new ModDataComponents.ParcelData(compact, Math.max(0.0, totalPaidCr), Math.max(0.0, shippingRefundCr)));
        return stack;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            ModDataComponents.ParcelData pd = stack.get(ModDataComponents.PARCEL_DATA.get());
            if (pd == null || pd.items().isEmpty()) {
                sp.sendSystemMessage(Component.translatable("msg.mc_stock_market.parcel.empty"));
                return InteractionResultHolder.fail(stack);
            }
            sp.level().playSound(null, sp.blockPosition(),
                    SoundEvents.BUNDLE_REMOVE_ONE, SoundSource.PLAYERS, 0.85f, 1.15f);
            PacketDistributor.sendToPlayer(sp, new ParcelUnboxPayload(
                    hand == InteractionHand.MAIN_HAND ? 0 : 1,
                    pd.items(), pd.totalPaidCr(), pd.shippingRefundCr()));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        ModDataComponents.ParcelData pd = stack.get(ModDataComponents.PARCEL_DATA.get());
        return pd != null && !pd.items().isEmpty();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ModDataComponents.ParcelData pd = stack.get(ModDataComponents.PARCEL_DATA.get());
        if (pd != null && !pd.items().isEmpty()) {
            int shown = 0;
            for (var entry : pd.items()) {
                if (shown >= 4) {
                    tooltip.add(Component.translatable("tooltip.mc_stock_market.parcel.more",
                            pd.items().size() - shown).withStyle(ChatFormatting.YELLOW));
                    break;
                }
                ResourceLocation rl = ResourceLocation.tryParse(entry.itemId());
                Item item = rl != null ? BuiltInRegistries.ITEM.get(rl) : Items.AIR;
                Component itemName = item != Items.AIR ? item.getDescription() : Component.literal(entry.itemId());
                tooltip.add(Component.translatable("tooltip.mc_stock_market.parcel.contents",
                        itemName, entry.count()).withStyle(ChatFormatting.GOLD));
                shown++;
            }
            if (pd.shippingRefundCr() > 0.01) {
                tooltip.add(Component.translatable("tooltip.mc_stock_market.parcel.ship_refund",
                        String.format("%.2f", pd.shippingRefundCr())).withStyle(ChatFormatting.GREEN));
            }
            tooltip.add(Component.translatable("tooltip.mc_stock_market.parcel.hint").withStyle(ChatFormatting.AQUA));
        } else {
            tooltip.add(Component.translatable("tooltip.mc_stock_market.parcel.empty").withStyle(ChatFormatting.GRAY));
        }
    }
}
