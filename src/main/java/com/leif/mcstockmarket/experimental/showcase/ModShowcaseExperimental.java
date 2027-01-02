package com.leif.mcstockmarket.experimental.showcase;

import com.leif.mcstockmarket.MCStockMarket;
import com.leif.mcstockmarket.ModConfig;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * EXPERIMENTAL / TRIAL MODULE (v2.0.0 — Fully Isolated for Clean One-Step Removal!):
 * - Contains ONLY the optional Wall Street Showcase blocks:
 *   1) Wall Street Bull Statue / Bear Monument (wall_street_bull_statue)
 *   2) Personal Profit Curve Wall Frame (profit_curve_frame)
 * - Controlled by ModConfig.ENABLE_EXPERIMENTAL_SHOWCASE.
 * - Zero coupling into MarketEngine or core trading persistence; deleting this package removes the feature cleanly.
 */
public final class ModShowcaseExperimental {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MCStockMarket.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MCStockMarket.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MCStockMarket.MOD_ID);

    public static final DeferredBlock<WallStreetBullStatueBlock> WALL_STREET_BULL_STATUE =
            BLOCKS.register("wall_street_bull_statue", () -> new WallStreetBullStatueBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.GOLD)
                            .strength(3.0f, 6.0f)
                            .sound(SoundType.METAL)
                            .noOcclusion()
                            .lightLevel(s -> 6)));

    public static final DeferredBlock<ProfitCurveFrameBlock> PROFIT_CURVE_FRAME =
            BLOCKS.register("profit_curve_frame", () -> new ProfitCurveFrameBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.WOOD)
                            .strength(1.5f, 3.0f)
                            .sound(SoundType.WOOD)
                            .noOcclusion()
                            .lightLevel(s -> 8)));

    public static final DeferredItem<BlockItem> WALL_STREET_BULL_STATUE_ITEM =
            ITEMS.register("wall_street_bull_statue", () -> new BlockItem(
                    WALL_STREET_BULL_STATUE.get(), new Item.Properties().rarity(Rarity.RARE)));

    public static final DeferredItem<BlockItem> PROFIT_CURVE_FRAME_ITEM =
            ITEMS.register("profit_curve_frame", () -> new BlockItem(
                    PROFIT_CURVE_FRAME.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ProfitCurveFrameBlockEntity>> PROFIT_CURVE_FRAME_BE =
            BLOCK_ENTITIES.register("profit_curve_frame", () -> BlockEntityType.Builder
                    .of(ProfitCurveFrameBlockEntity::new, PROFIT_CURVE_FRAME.get()).build(null));

    private ModShowcaseExperimental() {}

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
    }

    public static boolean isEnabled() {
        try {
            return ModConfig.ENABLE_EXPERIMENTAL_SHOWCASE.get();
        } catch (IllegalStateException ignored) {
            return true;
        }
    }
}
