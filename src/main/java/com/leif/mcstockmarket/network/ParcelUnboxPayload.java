package com.leif.mcstockmarket.network;

import com.leif.mcstockmarket.MCStockMarket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server -> Client payload opening the 60 FPS animated Express Parcel unboxing screen (v1.8.0).
 */
public record ParcelUnboxPayload(
        int handOrdinal,
        String itemId,
        int count,
        double totalPaidCr
) implements CustomPacketPayload {

    public static final Type<ParcelUnboxPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MCStockMarket.MOD_ID, "parcel_unbox"));

    public static final StreamCodec<FriendlyByteBuf, ParcelUnboxPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ParcelUnboxPayload::handOrdinal,
            ByteBufCodecs.STRING_UTF8, ParcelUnboxPayload::itemId,
            ByteBufCodecs.VAR_INT, ParcelUnboxPayload::count,
            ByteBufCodecs.DOUBLE, ParcelUnboxPayload::totalPaidCr,
            ParcelUnboxPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
