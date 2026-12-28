package com.leif.mcstockmarket.network;

import com.leif.mcstockmarket.MCStockMarket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record MarketSyncPayload(CompoundTag snapshot, boolean openScreen, int initialTab) implements CustomPacketPayload {
    public static final Type<MarketSyncPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MCStockMarket.MOD_ID, "market_sync"));

    public static final StreamCodec<FriendlyByteBuf, MarketSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.COMPOUND_TAG, MarketSyncPayload::snapshot,
            ByteBufCodecs.BOOL, MarketSyncPayload::openScreen,
            ByteBufCodecs.VAR_INT, MarketSyncPayload::initialTab,
            MarketSyncPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
