package com.leif.mcstockmarket.network;

import com.leif.mcstockmarket.MCStockMarket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record MarketToastPayload(String titleKey, String bodyText, boolean warning) implements CustomPacketPayload {
    public static final Type<MarketToastPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MCStockMarket.MOD_ID, "market_toast"));

    public static final StreamCodec<FriendlyByteBuf, MarketToastPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, MarketToastPayload::titleKey,
            ByteBufCodecs.STRING_UTF8, MarketToastPayload::bodyText,
            ByteBufCodecs.BOOL, MarketToastPayload::warning,
            MarketToastPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
