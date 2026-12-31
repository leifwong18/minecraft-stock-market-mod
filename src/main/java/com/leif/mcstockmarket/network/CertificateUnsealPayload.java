package com.leif.mcstockmarket.network;

import com.leif.mcstockmarket.MCStockMarket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Server -> Client payload triggering the 60 FPS 3-stage unsealing / reveal cinematic
 * when opening an Ancient Bearer Certificate or redeeming a Distressed Junk Bond.
 */
public record CertificateUnsealPayload(
        boolean isBond,
        String stockCode,
        int shares,
        double valueCr,
        int rarityTier
) implements CustomPacketPayload {

    public static final Type<CertificateUnsealPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MCStockMarket.MOD_ID, "certificate_unseal"));

    public static final StreamCodec<FriendlyByteBuf, CertificateUnsealPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, CertificateUnsealPayload::isBond,
            ByteBufCodecs.STRING_UTF8, CertificateUnsealPayload::stockCode,
            ByteBufCodecs.VAR_INT, CertificateUnsealPayload::shares,
            ByteBufCodecs.DOUBLE, CertificateUnsealPayload::valueCr,
            ByteBufCodecs.VAR_INT, CertificateUnsealPayload::rarityTier,
            CertificateUnsealPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
