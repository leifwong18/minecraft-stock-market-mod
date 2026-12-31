package com.leif.mcstockmarket.registry;

import com.leif.mcstockmarket.MCStockMarket;
import com.leif.mcstockmarket.loot.FinancialLootModifier;
import com.mojang.serialization.MapCodec;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public class ModLootModifiers {
    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, MCStockMarket.MOD_ID);

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<FinancialLootModifier>> FINANCIAL_LOOT =
            LOOT_MODIFIERS.register("financial_loot", () -> FinancialLootModifier.CODEC);
}
