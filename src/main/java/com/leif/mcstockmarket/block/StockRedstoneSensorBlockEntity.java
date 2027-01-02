package com.leif.mcstockmarket.block;

import com.leif.mcstockmarket.core.MacroSeason;
import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.StockId;
import com.leif.mcstockmarket.core.StockRedstoneSignalMath;
import com.leif.mcstockmarket.core.StockState;
import com.leif.mcstockmarket.data.StockMarketSavedData;
import com.leif.mcstockmarket.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * BlockEntity for the Stock Redstone Sensor (v2.0.0):
 * Recomputes redstone output every 40 ticks (2 seconds) aligned with live market updates (zero server lag!).
 */
public class StockRedstoneSensorBlockEntity extends BlockEntity {
    private String stockCode = "DSM";
    private String mode = StockRedstoneSignalMath.MODE_ABOVE;
    private double threshold = 120.0;
    private int currentPower = 0;

    public StockRedstoneSensorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STOCK_REDSTONE_SENSOR.get(), pos, state);
    }

    public String getStockCode() { return stockCode; }
    public String getMode() { return mode; }
    public double getThreshold() { return threshold; }
    public int getCurrentPower() { return currentPower; }

    public void configure(String stockCode, String mode, double threshold) {
        if (stockCode != null && StockId.fromCode(stockCode).isPresent()) {
            this.stockCode = StockId.fromCode(stockCode).get().getCode();
        }
        if (mode != null && !mode.isBlank()) {
            this.mode = mode.toUpperCase();
        }
        if (Double.isFinite(threshold) && threshold >= 1.0 && threshold <= 100_000.0) {
            this.threshold = Math.round(threshold * 100.0) / 100.0;
        }
        setChanged();
        if (level != null && !level.isClientSide()) {
            recomputePowerNow();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    public void recomputePowerNow() {
        if (level == null || level.isClientSide() || level.getServer() == null) return;
        MinecraftServer server = level.getServer();
        MarketEngine engine = StockMarketSavedData.get(server).getEngine();
        StockId sid = StockId.fromCode(stockCode).orElse(StockId.DSM);
        StockState st = engine.getStock(sid);

        int newPower = StockRedstoneSignalMath.computePower(
                st.getPrice(),
                st.getChangePercent(),
                engine.isMarketOpen(),
                engine.isCircuitBreakerActive(),
                engine.getMacroSeason() == MacroSeason.WINTER,
                mode,
                threshold);

        if (newPower != currentPower) {
            currentPower = newPower;
            setChanged();
            BlockState bs = getBlockState();
            boolean shouldPower = currentPower > 0;
            if (bs.hasProperty(StockRedstoneSensorBlock.POWERED) && bs.getValue(StockRedstoneSensorBlock.POWERED) != shouldPower) {
                level.setBlock(worldPosition, bs.setValue(StockRedstoneSensorBlock.POWERED, shouldPower), Block.UPDATE_ALL);
            }
            level.updateNeighborsAt(worldPosition, bs.getBlock());
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, StockRedstoneSensorBlockEntity be) {
        if (level.isClientSide()) return;
        if ((level.getGameTime() + pos.asLong()) % 40L == 0L) {
            be.recomputePowerNow();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("stock", stockCode);
        tag.putString("mode", mode);
        tag.putDouble("threshold", threshold);
        tag.putInt("power", currentPower);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("stock")) this.stockCode = tag.getString("stock");
        if (tag.contains("mode")) this.mode = tag.getString("mode");
        if (tag.contains("threshold")) this.threshold = tag.getDouble("threshold");
        this.currentPower = Math.max(0, Math.min(15, tag.getInt("power")));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
