package com.leif.mcstockmarket.item;

import com.leif.mcstockmarket.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Helper for detecting and consuming durability on the 3 Dungeon Financial Relics (v1.7.0):
 * - Golden Abacus (durability 45): offhand or hotbar -> 30% trade fee/tax reduction
 * - Insider Pocket Watch (durability 12): offhand or hotbar -> 70% -> 85% broker tip accuracy
 * - Hedging Talisman (durability 8): offhand or anywhere in inventory -> 50% SEC penalty & collector shield
 */
public final class RelicHelper {
    public static final double ABACUS_FEE_MULTIPLIER = 0.70;
    public static final double TALISMAN_SEC_MULTIPLIER = 0.50;

    private RelicHelper() {}

    public static ItemStack findInOffhandOrHotbar(ServerPlayer player, Item target) {
        if (player == null) return ItemStack.EMPTY;
        ItemStack off = player.getOffhandItem();
        if (off.is(target)) return off;
        for (int i = 0; i < 9 && i < player.getInventory().items.size(); i++) {
            ItemStack st = player.getInventory().items.get(i);
            if (st.is(target)) return st;
        }
        return ItemStack.EMPTY;
    }

    public static ItemStack findInOffhandOrInventory(ServerPlayer player, Item target) {
        if (player == null) return ItemStack.EMPTY;
        ItemStack off = player.getOffhandItem();
        if (off.is(target)) return off;
        for (int i = 0; i < player.getInventory().items.size(); i++) {
            ItemStack st = player.getInventory().items.get(i);
            if (st.is(target)) return st;
        }
        return ItemStack.EMPTY;
    }

    public static boolean hasGoldenAbacus(ServerPlayer player) {
        return !findInOffhandOrHotbar(player, ModItems.GOLDEN_ABACUS.get()).isEmpty();
    }

    public static boolean hasInsiderPocketWatch(ServerPlayer player) {
        return !findInOffhandOrHotbar(player, ModItems.INSIDER_POCKET_WATCH.get()).isEmpty();
    }

    public static boolean hasHedgingTalisman(ServerPlayer player) {
        return !findInOffhandOrInventory(player, ModItems.HEDGING_TALISMAN.get()).isEmpty();
    }

    public static boolean damageRelic(ServerPlayer player, ItemStack stack, int amount) {
        if (player == null || stack.isEmpty() || amount <= 0) return false;
        if (player.getAbilities().instabuild) return true;
        if (!stack.isDamageableItem()) return true;

        int newDamage = stack.getDamageValue() + amount;
        if (newDamage >= stack.getMaxDamage()) {
            boolean wasOffhand = (stack == player.getOffhandItem());
            stack.shrink(1);
            if (wasOffhand) {
                player.onEquippedItemBroken(stack.getItem(), EquipmentSlot.OFFHAND);
            }
            player.level().playSound(null, player.blockPosition(),
                    SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.8f, 1.0f);
        } else {
            stack.setDamageValue(newDamage);
        }
        player.inventoryMenu.broadcastChanges();
        return true;
    }

    public static boolean consumeGoldenAbacus(ServerPlayer player) {
        ItemStack st = findInOffhandOrHotbar(player, ModItems.GOLDEN_ABACUS.get());
        if (st.isEmpty()) return false;
        return damageRelic(player, st, 1);
    }

    public static boolean consumeInsiderPocketWatch(ServerPlayer player) {
        ItemStack st = findInOffhandOrHotbar(player, ModItems.INSIDER_POCKET_WATCH.get());
        if (st.isEmpty()) return false;
        return damageRelic(player, st, 1);
    }

    public static boolean consumeHedgingTalisman(ServerPlayer player, int amount) {
        ItemStack st = findInOffhandOrInventory(player, ModItems.HEDGING_TALISMAN.get());
        if (st.isEmpty()) return false;
        return damageRelic(player, st, amount);
    }
}
