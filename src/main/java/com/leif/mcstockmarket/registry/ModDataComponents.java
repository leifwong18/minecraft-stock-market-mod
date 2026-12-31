package com.leif.mcstockmarket.registry;

import com.leif.mcstockmarket.MCStockMarket;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModDataComponents {
    public record StockCertificateData(String stockCode, int shares) {
        public static final Codec<StockCertificateData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.STRING.fieldOf("stock_code").forGetter(StockCertificateData::stockCode),
                Codec.INT.fieldOf("shares").forGetter(StockCertificateData::shares)
        ).apply(inst, StockCertificateData::new));

        public static final StreamCodec<FriendlyByteBuf, StockCertificateData> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, StockCertificateData::stockCode,
                ByteBufCodecs.VAR_INT, StockCertificateData::shares,
                StockCertificateData::new
        );
    }

    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MCStockMarket.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<StockCertificateData>> CERTIFICATE_DATA =
            DATA_COMPONENTS.registerComponentType("certificate_data", builder -> builder
                    .persistent(StockCertificateData.CODEC)
                    .networkSynchronized(StockCertificateData.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> ANCIENT_TIER =
            DATA_COMPONENTS.registerComponentType("ancient_tier", builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));
}
