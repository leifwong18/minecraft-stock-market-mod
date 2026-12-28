package com.leif.mcstockmarket.network;

import com.leif.mcstockmarket.MCStockMarket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record TradeActionPayload(
        String action,
        String symbol,
        int quantity,
        double auxValue,
        int auxInt
) implements CustomPacketPayload {
    public static final Type<TradeActionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MCStockMarket.MOD_ID, "trade_action"));

    public static final StreamCodec<FriendlyByteBuf, TradeActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, TradeActionPayload::action,
            ByteBufCodecs.STRING_UTF8, TradeActionPayload::symbol,
            ByteBufCodecs.VAR_INT, TradeActionPayload::quantity,
            ByteBufCodecs.DOUBLE, TradeActionPayload::auxValue,
            ByteBufCodecs.VAR_INT, TradeActionPayload::auxInt,
            TradeActionPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
