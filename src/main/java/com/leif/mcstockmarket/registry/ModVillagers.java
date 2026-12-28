package com.leif.mcstockmarket.registry;

import com.google.common.collect.ImmutableSet;
import com.leif.mcstockmarket.MCStockMarket;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModVillagers {
    public static final DeferredRegister<PoiType> POI_TYPES =
            DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, MCStockMarket.MOD_ID);

    public static final DeferredRegister<VillagerProfession> VILLAGER_PROFESSIONS =
            DeferredRegister.create(Registries.VILLAGER_PROFESSION, MCStockMarket.MOD_ID);

    public static final DeferredHolder<PoiType, PoiType> STOCK_TERMINAL_POI =
            POI_TYPES.register("stock_terminal_poi", () -> new PoiType(
                    ImmutableSet.copyOf(ModBlocks.STOCK_TERMINAL.get().getStateDefinition().getPossibleStates()),
                    1, 1));

    public static final DeferredHolder<VillagerProfession, VillagerProfession> SECURITIES_BROKER =
            VILLAGER_PROFESSIONS.register("securities_broker", () -> new VillagerProfession(
                    "securities_broker",
                    holder -> holder.value() == STOCK_TERMINAL_POI.get(),
                    holder -> holder.value() == STOCK_TERMINAL_POI.get(),
                    ImmutableSet.of(),
                    ImmutableSet.of(),
                    SoundEvents.EXPERIENCE_ORB_PICKUP));
}
