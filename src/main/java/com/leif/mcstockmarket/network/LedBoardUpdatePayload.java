package com.leif.mcstockmarket.network;

import com.leif.mcstockmarket.MCStockMarket;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client -> Server payload applying configuration changes across a connected Wall LED Board (v1.7.1).
 */
public record LedBoardUpdatePayload(
        BlockPos pos,
        int displayMode,
        String target,
        int alertMode,
        double threshold,
        boolean autoThreshold
) implements CustomPacketPayload {

    public static final Type<LedBoardUpdatePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MCStockMarket.MOD_ID, "led_board_update"));

    public static final StreamCodec<FriendlyByteBuf, LedBoardUpdatePayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, LedBoardUpdatePayload::pos,
            ByteBufCodecs.VAR_INT, LedBoardUpdatePayload::displayMode,
            ByteBufCodecs.STRING_UTF8, LedBoardUpdatePayload::target,
            ByteBufCodecs.VAR_INT, LedBoardUpdatePayload::alertMode,
            ByteBufCodecs.DOUBLE, LedBoardUpdatePayload::threshold,
            ByteBufCodecs.BOOL, LedBoardUpdatePayload::autoThreshold,
            LedBoardUpdatePayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
