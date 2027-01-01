package com.leif.mcstockmarket.loot;

import com.leif.mcstockmarket.item.AncientStockCertificateItem;
import com.leif.mcstockmarket.registry.ModItems;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import org.jetbrains.annotations.NotNull;

/**
 * NeoForge Global Loot Modifier injecting Blank Stock Certificates, Ancient Bearer Certificates,
 * Distressed Junk Bonds, and rare Financial Relics into villages, shipwrecks, ruins, dungeons,
 * temples, trial chambers, bastions, ancient cities, and end cities (v1.8.0).
 */
public class FinancialLootModifier extends LootModifier {
    public static final MapCodec<FinancialLootModifier> CODEC = RecordCodecBuilder.mapCodec(inst ->
            codecStart(inst).and(inst.group(
                    Codec.INT.fieldOf("tier").forGetter(m -> m.tier),
                    Codec.DOUBLE.fieldOf("cert_chance").forGetter(m -> m.certChance),
                    Codec.DOUBLE.fieldOf("bond_chance").forGetter(m -> m.bondChance),
                    Codec.DOUBLE.fieldOf("relic_chance").forGetter(m -> m.relicChance),
                    Codec.DOUBLE.optionalFieldOf("blank_cert_chance", 0.25).forGetter(m -> m.blankCertChance)
            )).apply(inst, FinancialLootModifier::new));

    private final int tier;
    private final double certChance;
    private final double bondChance;
    private final double relicChance;
    private final double blankCertChance;

    public FinancialLootModifier(LootItemCondition[] conditionsIn, int tier,
                                 double certChance, double bondChance, double relicChance, double blankCertChance) {
        super(conditionsIn);
        this.tier = tier;
        this.certChance = certChance;
        this.bondChance = bondChance;
        this.relicChance = relicChance;
        this.blankCertChance = blankCertChance;
    }

    @Override
    protected @NotNull ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        RandomSource rng = context.getRandom();
        if (rng.nextDouble() < blankCertChance) {
            int qty = (tier >= 1 && rng.nextDouble() < 0.45) ? 2 : 1;
            generatedLoot.add(new ItemStack(ModItems.STOCK_CERTIFICATE.get(), qty));
        }
        if (rng.nextDouble() < certChance) {
            generatedLoot.add(AncientStockCertificateItem.create(tier));
        }
        if (rng.nextDouble() < bondChance) {
            generatedLoot.add(new ItemStack(ModItems.DISTRESSED_JUNK_BOND.get(), 1));
        }
        if (rng.nextDouble() < relicChance) {
            int pick = rng.nextInt(3);
            ItemStack relic = switch (pick) {
                case 0 -> new ItemStack(ModItems.GOLDEN_ABACUS.get());
                case 1 -> new ItemStack(ModItems.INSIDER_POCKET_WATCH.get());
                default -> new ItemStack(ModItems.HEDGING_TALISMAN.get());
            };
            generatedLoot.add(relic);
        }
        return generatedLoot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
