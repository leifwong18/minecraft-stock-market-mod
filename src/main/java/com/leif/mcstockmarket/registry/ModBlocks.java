package com.leif.mcstockmarket.registry;

import com.leif.mcstockmarket.MCStockMarket;
import com.leif.mcstockmarket.block.CrVendingMachineBlock;
import com.leif.mcstockmarket.block.StockLedBoardBlock;
import com.leif.mcstockmarket.block.StockTerminalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MCStockMarket.MOD_ID);

    public static final DeferredBlock<StockTerminalBlock> STOCK_TERMINAL = BLOCKS.register("stock_terminal",
            () -> new StockTerminalBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5f, 6.0f)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> 4)));

    public static final DeferredBlock<StockLedBoardBlock> STOCK_LED_BOARD = BLOCKS.register("stock_led_board",
            () -> new StockLedBoardBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(2.0f, 4.0f)
                    .sound(SoundType.GLASS)
                    .noOcclusion()
                    .lightLevel(state -> 12)));

    public static final DeferredBlock<CrVendingMachineBlock> CR_VENDING_MACHINE = BLOCKS.register("cr_vending_machine",
            () -> new CrVendingMachineBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.EMERALD)
                    .strength(3.5f, 6.0f)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> 7)));

    public static final DeferredBlock<com.leif.mcstockmarket.block.StockRedstoneSensorBlock> STOCK_REDSTONE_SENSOR = BLOCKS.register("stock_redstone_sensor",
            () -> new com.leif.mcstockmarket.block.StockRedstoneSensorBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .strength(2.5f, 5.0f)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> state.getValue(com.leif.mcstockmarket.block.StockRedstoneSensorBlock.POWERED) ? 7 : 0)));

    public static final DeferredBlock<com.leif.mcstockmarket.block.ProfitCurveFrameBlock> PROFIT_CURVE_FRAME = BLOCKS.register("profit_curve_frame",
            () -> new com.leif.mcstockmarket.block.ProfitCurveFrameBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(1.5f, 3.0f)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .lightLevel(s -> 8)));
}
