package com.leif.mcstockmarket.network;

import com.leif.mcstockmarket.MCStockMarket;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * In-GUI instant success/failure feedback banner payload rendered prominently inside open trading screens.
 */
public record GuiFeedbackPayload(Component message, boolean success) implements CustomPacketPayload {
    public static final Type<GuiFeedbackPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MCStockMarket.MOD_ID, "gui_feedback"));

    public static final StreamCodec<RegistryFriendlyByteBuf, GuiFeedbackPayload> STREAM_CODEC = StreamCodec.composite(
            ComponentSerialization.TRUSTED_STREAM_CODEC, GuiFeedbackPayload::message,
            ByteBufCodecs.BOOL, GuiFeedbackPayload::success,
            GuiFeedbackPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
