package com.leif.mcstockmarket.item;

import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.StockId;
import com.leif.mcstockmarket.data.StockMarketSavedData;
import com.leif.mcstockmarket.events.MajorShareholderHandler;
import com.leif.mcstockmarket.network.CertificateUnsealPayload;
import com.leif.mcstockmarket.network.ModNetwork;
import com.leif.mcstockmarket.registry.ModDataComponents;
import com.leif.mcstockmarket.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Ancient Sealed Bearer Stock Certificate found in vanilla dungeon/temple/city loot chests (v1.7.0).
 * Right-click breaks the wax seal, safely grants a glowing issued StockCertificateItem on server,
 * spawns in-world particles, and triggers the 60 FPS 3-stage unsealing reveal cinematic on client!
 */
public class AncientStockCertificateItem extends Item {
    public AncientStockCertificateItem(Properties properties) {
        super(properties);
    }

    public static ItemStack create(int tier) {
        ItemStack stack = new ItemStack(ModItems.ANCIENT_STOCK_CERTIFICATE.get(), 1);
        if (tier > 0) {
            stack.set(ModDataComponents.ANCIENT_TIER.get(), tier);
        }
        return stack;
    }

    public static int getTier(ItemStack stack) {
        Integer t = stack.get(ModDataComponents.ANCIENT_TIER.get());
        return t != null ? Math.max(0, t) : 0;
    }

    public static int computeRarityTier(int shares) {
        if (shares >= 26) return 2; // Legendary Gold
        if (shares >= 13) return 1; // Rare Purple-Gold
        return 0;                   // Common Azure
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        ItemStack returnStack = stack;

        if (!level.isClientSide() && player instanceof ServerPlayer sp && sp.getServer() != null) {
            int tier = getTier(stack);
            StockMarketSavedData data = StockMarketSavedData.get(sp.getServer());
            MarketEngine engine = data.getEngine();

            StockId[] allStocks = StockId.values();
            StockId chosen = allStocks[level.random.nextInt(allStocks.length)];

            // v1.8.0 Balanced weighted share rolls (reduces instant windfalls; Legendary stays exciting & rare!)
            double roll = level.random.nextDouble();
            int shares;
            if (tier >= 1) {
                // High-tier ruins: 72% (6..16), 24% (17..25), 4% Legendary (26..38)
                if (roll < 0.04) {
                    shares = 26 + level.random.nextInt(13); // 26..38 (Legendary)
                } else if (roll < 0.28) {
                    shares = 17 + level.random.nextInt(9);  // 17..25 (Rare)
                } else {
                    shares = 6 + level.random.nextInt(11);  // 6..16 (Standard high-tier)
                }
            } else {
                // Standard ruins / villages / shipwrecks: 86% (2..8), 14% (9..14)
                if (roll < 0.14) {
                    shares = 9 + level.random.nextInt(6);   // 9..14
                } else {
                    shares = 2 + level.random.nextInt(7);   // 2..8
                }
            }
            int rarityTier = computeRarityTier(shares);
            double valueCr = engine.getStock(chosen).getPrice() * shares;

            ItemStack issued = StockCertificateItem.createCertificate(chosen, shares);
            if (!sp.getAbilities().instabuild) {
                stack.shrink(1);
                if (stack.isEmpty()) {
                    sp.setItemInHand(hand, issued);
                    returnStack = issued;
                } else if (!sp.getInventory().add(issued)) {
                    sp.drop(issued, false);
                }
            } else {
                if (!sp.getInventory().add(issued)) {
                    sp.drop(issued, false);
                }
            }
            sp.inventoryMenu.broadcastChanges();

            // In-world particles & audio visible to everyone nearby
            if (sp.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.ENCHANT, sp.getX(), sp.getY() + 1.15, sp.getZ(),
                        24, 0.55, 0.45, 0.55, 0.35);
                sl.sendParticles(rarityTier >= 2 ? ParticleTypes.TOTEM_OF_UNDYING : ParticleTypes.END_ROD,
                        sp.getX(), sp.getY() + 1.2, sp.getZ(),
                        rarityTier >= 2 ? 32 : 14, 0.45, 0.45, 0.45, 0.12);
            }
            sp.level().playSound(null, sp.blockPosition(),
                    SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.9f, 1.05f);
            sp.level().playSound(null, sp.blockPosition(),
                    rarityTier >= 2 ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS, 0.9f, rarityTier >= 2 ? 1.0f : 1.2f);
            if (rarityTier >= 2) {
                MajorShareholderHandler.spawnCelebrationFirework(sp);
            }

            // Send chat record + trigger 60 FPS 3-stage unsealing cinematic on client!
            sp.sendSystemMessage(Component.translatable("msg.mc_stock_market.ancient_cert_opened",
                    chosen.getCode(), shares, String.format("%.1f", valueCr)));
            PacketDistributor.sendToPlayer(sp, new CertificateUnsealPayload(false, chosen.getCode(), shares, valueCr, rarityTier));
            com.leif.mcstockmarket.events.StockAdvancementHelper.grant(sp, "wax_unseal", 50.0);
            if (shares >= 26) {
                com.leif.mcstockmarket.events.StockAdvancementHelper.grant(sp, "legendary_holder", 300.0);
            }
            ModNetwork.syncToPlayer(sp, false, 0);
        }

        return InteractionResultHolder.sidedSuccess(returnStack, level.isClientSide());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return getTier(stack) >= 1;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int tier = getTier(stack);
        if (tier >= 1) {
            tooltip.add(Component.translatable("tooltip.mc_stock_market.ancient_cert.high_tier").withStyle(ChatFormatting.GOLD));
        } else {
            tooltip.add(Component.translatable("tooltip.mc_stock_market.ancient_cert.standard").withStyle(ChatFormatting.AQUA));
        }
        tooltip.add(Component.translatable("tooltip.mc_stock_market.ancient_cert.hint").withStyle(ChatFormatting.GRAY));
    }
}
