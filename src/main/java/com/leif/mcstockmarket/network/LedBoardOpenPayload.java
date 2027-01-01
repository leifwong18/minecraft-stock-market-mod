package com.leif.mcstockmarket.network;

import com.leif.mcstockmarket.MCStockMarket;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server -> Client payload opening the independent Wall LED Board Configuration Screen (v1.7.1).
 */
public record LedBoardOpenPayload(
        BlockPos pos,
        int displayMode,
        String target,
        int alertMode,
        double threshold,
        double currentPrice
) implements CustomPacketPayload {

    public static final Type<LedBoardOpenPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MCStockMarket.MOD_ID, "led_board_open"));

    public static final StreamCodec<FriendlyByteBuf, LedBoardOpenPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, LedBoardOpenPayload::pos,
            ByteBufCodecs.VAR_INT, LedBoardOpenPayload::displayMode,
            ByteBufCodecs.STRING_UTF8, LedBoardOpenPayload::target,
            ByteBufCodecs.VAR_INT, LedBoardOpenPayload::alertMode,
            ByteBufCodecs.DOUBLE, LedBoardOpenPayload::threshold,
            ByteBufCodecs.DOUBLE, LedBoardOpenPayload::currentPrice,
            LedBoardOpenPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
