package com.leif.mcstockmarket.network;

import com.leif.mcstockmarket.MCStockMarket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client -> Server payload claiming the unboxed Express Parcel contents into the player's inventory (v1.8.0).
 */
public record ParcelClaimPayload(int handOrdinal) implements CustomPacketPayload {

    public static final Type<ParcelClaimPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MCStockMarket.MOD_ID, "parcel_claim"));

    public static final StreamCodec<FriendlyByteBuf, ParcelClaimPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ParcelClaimPayload::handOrdinal,
            ParcelClaimPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
