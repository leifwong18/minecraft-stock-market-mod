package com.leif.mcstockmarket.network;

import com.leif.mcstockmarket.MCStockMarket;
import com.leif.mcstockmarket.registry.ModDataComponents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Server -> Client payload opening the 60 FPS animated multi-item Express Parcel unboxing screen (v1.8.1).
 */
public record ParcelUnboxPayload(
        int handOrdinal,
        List<ModDataComponents.ParcelItemEntry> items,
        double totalPaidCr,
        double shippingRefundCr
) implements CustomPacketPayload {

    public static final Type<ParcelUnboxPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MCStockMarket.MOD_ID, "parcel_unbox"));

    public static final StreamCodec<FriendlyByteBuf, ParcelUnboxPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ParcelUnboxPayload::handOrdinal,
            ModDataComponents.ParcelItemEntry.STREAM_CODEC.apply(ByteBufCodecs.list()), ParcelUnboxPayload::items,
            ByteBufCodecs.DOUBLE, ParcelUnboxPayload::totalPaidCr,
            ByteBufCodecs.DOUBLE, ParcelUnboxPayload::shippingRefundCr,
            ParcelUnboxPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
