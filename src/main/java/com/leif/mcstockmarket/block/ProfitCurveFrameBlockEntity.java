package com.leif.mcstockmarket.block;

import com.leif.mcstockmarket.core.EngineConfig;
import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.PlayerAccount;
import com.leif.mcstockmarket.data.StockMarketSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * EXPERIMENTAL SHOWCASE BLOCK ENTITY: Personal Profit Curve Wall Frame.
 * Stores the placer's UUID, name, rank, net worth curve samples, realized PnL, and privacy mode.
 */
public class ProfitCurveFrameBlockEntity extends BlockEntity {
    private UUID ownerId;
    private String ownerName = "Trader";
    private String rankKey = "rank.mc_stock_market.leek";
    private double netWorth = 0.0;
    private double realizedPnl = 0.0;
    private boolean privacyMode = false;
    private final List<Double> samples = new ArrayList<>();

    public ProfitCurveFrameBlockEntity(BlockPos pos, BlockState state) {
        super(com.leif.mcstockmarket.registry.ModBlockEntities.PROFIT_CURVE_FRAME.get(), pos, state);
    }

    public String getOwnerName() { return ownerName; }
    public String getRankKey() { return rankKey; }
    public double getNetWorth() { return netWorth; }
    public double getRealizedPnl() { return realizedPnl; }
    public boolean isPrivacyMode() { return privacyMode; }
    public List<Double> getSamples() { return samples; }

    public void bindOwner(UUID id, String name) {
        this.ownerId = id;
        this.ownerName = name != null ? name : "Trader";
        refreshFromServer();
    }

    public boolean togglePrivacy() {
        this.privacyMode = !this.privacyMode;
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
        return this.privacyMode;
    }

    public void refreshFromServer() {
        if (level == null || level.isClientSide() || level.getServer() == null || ownerId == null) return;
        MarketEngine engine = StockMarketSavedData.get(level.getServer()).getEngine();
        PlayerAccount acc = engine.getOrCreateAccount(ownerId, ownerName, EngineConfig.fromModConfig());
        this.ownerName = acc.getLastKnownName();
        this.rankKey = acc.getRank().getTranslationKey();
        this.netWorth = acc.getTotalNetWorth(engine.getStocks());
        this.realizedPnl = acc.getRealizedPnl();
        this.samples.clear();
        this.samples.addAll(acc.getNetWorthHistory());
        this.samples.add(this.netWorth);
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ProfitCurveFrameBlockEntity be) {
        if (level.isClientSide()) return;
        if ((level.getGameTime() + pos.asLong()) % 100L == 0L) {
            be.refreshFromServer();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (ownerId != null) tag.putUUID("owner_id", ownerId);
        tag.putString("owner_name", ownerName);
        tag.putString("rank_key", rankKey);
        tag.putDouble("net_worth", netWorth);
        tag.putDouble("realized_pnl", realizedPnl);
        tag.putBoolean("privacy", privacyMode);
        ListTag list = new ListTag();
        for (Double d : samples) {
            CompoundTag t = new CompoundTag();
            t.putDouble("v", d);
            list.add(t);
        }
        tag.put("samples", list);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.hasUUID("owner_id")) this.ownerId = tag.getUUID("owner_id");
        if (tag.contains("owner_name")) this.ownerName = tag.getString("owner_name");
        if (tag.contains("rank_key")) this.rankKey = tag.getString("rank_key");
        this.netWorth = tag.getDouble("net_worth");
        this.realizedPnl = tag.getDouble("realized_pnl");
        this.privacyMode = tag.getBoolean("privacy");
        this.samples.clear();
        ListTag list = tag.getList("samples", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            this.samples.add(list.getCompound(i).getDouble("v"));
        }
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
