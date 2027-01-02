package com.leif.mcstockmarket.registry;

import com.leif.mcstockmarket.MCStockMarket;
import com.leif.mcstockmarket.block.StockLedBoardBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MCStockMarket.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StockLedBoardBlockEntity>> STOCK_LED_BOARD =
            BLOCK_ENTITIES.register("stock_led_board", () ->
                    BlockEntityType.Builder.of(StockLedBoardBlockEntity::new, ModBlocks.STOCK_LED_BOARD.get())
                            .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.leif.mcstockmarket.block.StockRedstoneSensorBlockEntity>> STOCK_REDSTONE_SENSOR =
            BLOCK_ENTITIES.register("stock_redstone_sensor", () ->
                    BlockEntityType.Builder.of(com.leif.mcstockmarket.block.StockRedstoneSensorBlockEntity::new,
                                    ModBlocks.STOCK_REDSTONE_SENSOR.get())
                            .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.leif.mcstockmarket.block.ProfitCurveFrameBlockEntity>> PROFIT_CURVE_FRAME =
            BLOCK_ENTITIES.register("profit_curve_frame", () ->
                    BlockEntityType.Builder.of(com.leif.mcstockmarket.block.ProfitCurveFrameBlockEntity::new,
                                    ModBlocks.PROFIT_CURVE_FRAME.get())
                            .build(null));
}
