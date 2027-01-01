package com.leif.mcstockmarket.item;

import com.leif.mcstockmarket.data.StockMarketSavedData;
import com.leif.mcstockmarket.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Helper for detecting, equipping, and consuming durability on the 3 Dungeon Financial Relics (v1.9.0):
 * - Dedicated 3-Slot Financial Relic Bar (Slot 0 = Golden Abacus, Slot 1 = Insider Watch, Slot 2 = Hedging Talisman)
 * - ALSO works passively from ANY slot in the player's normal backpack (no mainhand/offhand required!)
 */
public final class RelicHelper {
    public static final double ABACUS_FEE_MULTIPLIER = 0.70;
    public static final double TALISMAN_SEC_MULTIPLIER = 0.50;

    public static final int SLOT_ABACUS = 0;
    public static final int SLOT_WATCH = 1;
    public static final int SLOT_TALISMAN = 2;

    private RelicHelper() {}

    public static Item expectedItemForSlot(int slot) {
        return switch (slot) {
            case SLOT_ABACUS -> ModItems.GOLDEN_ABACUS.get();
            case SLOT_WATCH -> ModItems.INSIDER_POCKET_WATCH.get();
            case SLOT_TALISMAN -> ModItems.HEDGING_TALISMAN.get();
            default -> null;
        };
    }

    public static int slotForItem(ItemStack stack) {
        if (stack.is(ModItems.GOLDEN_ABACUS.get())) return SLOT_ABACUS;
        if (stack.is(ModItems.INSIDER_POCKET_WATCH.get())) return SLOT_WATCH;
        if (stack.is(ModItems.HEDGING_TALISMAN.get())) return SLOT_TALISMAN;
        return -1;
    }

    /**
     * Checks the player's dedicated Financial Relic Bar first, then offhand and ALL 36 inventory slots!
     */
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

    public static ItemStack findInRelicBar(ServerPlayer player, int slot) {
        if (player == null || player.getServer() == null) return ItemStack.EMPTY;
        Item expected = expectedItemForSlot(slot);
        if (expected == null) return ItemStack.EMPTY;
        ItemStack st = StockMarketSavedData.get(player.getServer()).getRelicSlot(player.getUUID(), slot);
        return (!st.isEmpty() && st.is(expected)) ? st : ItemStack.EMPTY;
    }

    public static boolean hasGoldenAbacus(ServerPlayer player) {
        return !findInRelicBar(player, SLOT_ABACUS).isEmpty()
                || !findInOffhandOrInventory(player, ModItems.GOLDEN_ABACUS.get()).isEmpty();
    }

    public static boolean hasInsiderPocketWatch(ServerPlayer player) {
        return !findInRelicBar(player, SLOT_WATCH).isEmpty()
                || !findInOffhandOrInventory(player, ModItems.INSIDER_POCKET_WATCH.get()).isEmpty();
    }

    public static boolean hasHedgingTalisman(ServerPlayer player) {
        return !findInRelicBar(player, SLOT_TALISMAN).isEmpty()
                || !findInOffhandOrInventory(player, ModItems.HEDGING_TALISMAN.get()).isEmpty();
    }

    public static boolean hasAllThreeRelics(ServerPlayer player) {
        return hasGoldenAbacus(player) && hasInsiderPocketWatch(player) && hasHedgingTalisman(player);
    }

    /**
     * Equips a relic from the player's hand directly into their dedicated Financial Relic Bar (swapping if occupied).
     */
    public static boolean equipFromHand(ServerPlayer player, InteractionHand hand) {
        if (player == null || player.getServer() == null) return false;
        ItemStack held = player.getItemInHand(hand);
        int slot = slotForItem(held);
        if (slot < 0) return false;

        StockMarketSavedData data = StockMarketSavedData.get(player.getServer());
        ItemStack prev = data.getRelicSlot(player.getUUID(), slot);
        ItemStack toStore = held.copyWithCount(1);
        data.setRelicSlot(player.getUUID(), slot, toStore);

        if (!prev.isEmpty()) {
            player.setItemInHand(hand, prev.copy());
        } else {
            held.shrink(1);
        }
        player.inventoryMenu.broadcastChanges();
        player.level().playSound(null, player.blockPosition(),
                SoundEvents.ARMOR_EQUIP_GOLD.value(), SoundSource.PLAYERS, 0.7f, 1.15f);
        player.sendSystemMessage(Component.translatable("msg.mc_stock_market.relic_bar.equipped",
                toStore.getHoverName()));
        return true;
    }

    /**
     * Equips the first matching relic from the player's inventory into the specified Relic Bar slot.
     */
    public static boolean equipFromInventory(ServerPlayer player, int slot) {
        if (player == null || player.getServer() == null) return false;
        Item target = expectedItemForSlot(slot);
        if (target == null) return false;

        StockMarketSavedData data = StockMarketSavedData.get(player.getServer());
        ItemStack found = ItemStack.EMPTY;
        int invIndex = -1;
        boolean fromOffhand = false;
        if (player.getOffhandItem().is(target)) {
            found = player.getOffhandItem();
            fromOffhand = true;
        } else {
            for (int i = 0; i < player.getInventory().items.size(); i++) {
                ItemStack st = player.getInventory().items.get(i);
                if (st.is(target)) {
                    found = st;
                    invIndex = i;
                    break;
                }
            }
        }
        if (found.isEmpty()) return false;

        ItemStack prev = data.getRelicSlot(player.getUUID(), slot);
        ItemStack toStore = found.copyWithCount(1);
        data.setRelicSlot(player.getUUID(), slot, toStore);
        found.shrink(1);
        if (found.isEmpty()) {
            if (fromOffhand) {
                player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            } else if (invIndex >= 0) {
                player.getInventory().items.set(invIndex, ItemStack.EMPTY);
            }
        }
        if (!prev.isEmpty()) {
            if (!player.getInventory().add(prev.copy())) {
                player.drop(prev.copy(), false);
            }
        }
        player.inventoryMenu.broadcastChanges();
        player.level().playSound(null, player.blockPosition(),
                SoundEvents.ARMOR_EQUIP_GOLD.value(), SoundSource.PLAYERS, 0.7f, 1.15f);
        return true;
    }

    /**
     * Unequips a relic from the dedicated Relic Bar back into the player's inventory.
     */
    public static boolean unequipToInventory(ServerPlayer player, int slot) {
        if (player == null || player.getServer() == null) return false;
        StockMarketSavedData data = StockMarketSavedData.get(player.getServer());
        ItemStack stored = data.getRelicSlot(player.getUUID(), slot);
        if (stored.isEmpty()) return false;
        data.setRelicSlot(player.getUUID(), slot, ItemStack.EMPTY);
        if (!player.getInventory().add(stored.copy())) {
            player.drop(stored.copy(), false);
        }
        player.inventoryMenu.broadcastChanges();
        player.level().playSound(null, player.blockPosition(),
                SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6f, 1.0f);
        return true;
    }

    private static boolean damageRelicBarSlot(ServerPlayer player, int slot, int amount) {
        if (player == null || player.getServer() == null || amount <= 0) return false;
        StockMarketSavedData data = StockMarketSavedData.get(player.getServer());
        ItemStack stored = data.getRelicSlot(player.getUUID(), slot);
        if (stored.isEmpty()) return false;
        if (player.getAbilities().instabuild) return true;
        if (!stored.isDamageableItem()) return true;

        int newDamage = stored.getDamageValue() + amount;
        if (newDamage >= stored.getMaxDamage()) {
            data.setRelicSlot(player.getUUID(), slot, ItemStack.EMPTY);
            player.level().playSound(null, player.blockPosition(),
                    SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.8f, 1.0f);
        } else {
            stored.setDamageValue(newDamage);
            data.setRelicSlot(player.getUUID(), slot, stored);
        }
        return true;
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
        if (!findInRelicBar(player, SLOT_ABACUS).isEmpty()) {
            return damageRelicBarSlot(player, SLOT_ABACUS, 1);
        }
        ItemStack st = findInOffhandOrInventory(player, ModItems.GOLDEN_ABACUS.get());
        return !st.isEmpty() && damageRelic(player, st, 1);
    }

    public static boolean consumeInsiderPocketWatch(ServerPlayer player) {
        if (!findInRelicBar(player, SLOT_WATCH).isEmpty()) {
            return damageRelicBarSlot(player, SLOT_WATCH, 1);
        }
        ItemStack st = findInOffhandOrInventory(player, ModItems.INSIDER_POCKET_WATCH.get());
        return !st.isEmpty() && damageRelic(player, st, 1);
    }

    public static boolean consumeHedgingTalisman(ServerPlayer player, int amount) {
        if (!findInRelicBar(player, SLOT_TALISMAN).isEmpty()) {
            return damageRelicBarSlot(player, SLOT_TALISMAN, amount);
        }
        ItemStack st = findInOffhandOrInventory(player, ModItems.HEDGING_TALISMAN.get());
        return !st.isEmpty() && damageRelic(player, st, amount);
    }
}
