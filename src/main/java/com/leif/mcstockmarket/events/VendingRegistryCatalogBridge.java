package com.leif.mcstockmarket.events;

import com.leif.mcstockmarket.core.VendingMarketService;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

import java.util.ArrayList;
import java.util.List;

/**
 * Scans Minecraft 1.21.1 BuiltInRegistries.ITEM once on server startup and populates
 * VendingMarketService with ALL safe survival-obtainable vanilla items (~900+ items!),
 * excluding command blocks, bedrock, barriers, spawn eggs, and operator/technical items.
 */
public final class VendingRegistryCatalogBridge {
    private static boolean initialized = false;

    private VendingRegistryCatalogBridge() {}

    public static void ensurePopulated() {
        if (initialized) return;
        List<VendingMarketService.CatalogItem> dynSell = new ArrayList<>();
        List<VendingMarketService.CatalogItem> dynBuy = new ArrayList<>();

        for (Item item : BuiltInRegistries.ITEM) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            if (id == null || !"minecraft".equals(id.getNamespace())) continue;
            if (VendingMarketService.isBlacklistedVanillaPath(id.getPath())) continue;

            ItemStack sample = new ItemStack(item);
            int maxStack = Math.max(1, sample.getMaxStackSize());
            Rarity rarity = sample.getRarity();
            int rarityOrd = rarity != null ? rarity.ordinal() : 0;
            boolean isBlock = item instanceof BlockItem;
            boolean isFood = sample.has(DataComponents.FOOD);

            VendingMarketService.CatalogItem entry = VendingMarketService.classifyVanillaItem(
                    id.toString(), maxStack, rarityOrd, isBlock, isFood);
            dynSell.add(entry);

            if (VendingMarketService.isEligibleForDynamicBuyback(entry)) {
                dynBuy.add(new VendingMarketService.CatalogItem(
                        "buy_dyn_" + id.getPath(),
                        entry.itemId(),
                        entry.bundleQty(),
                        entry.linkedStock(),
                        entry.category(),
                        entry.baseCr(),
                        Math.max(6, entry.dailyMaxStock() - 2)
                ));
            }
        }

        VendingMarketService.registerDynamicRegistryCatalog(dynSell, dynBuy);
        initialized = true;
    }
}
