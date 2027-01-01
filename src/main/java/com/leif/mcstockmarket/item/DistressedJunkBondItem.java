package com.leif.mcstockmarket.item;

import com.leif.mcstockmarket.core.EngineConfig;
import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.PlayerAccount;
import com.leif.mcstockmarket.core.TradeRecord;
import com.leif.mcstockmarket.data.StockMarketSavedData;
import com.leif.mcstockmarket.events.MajorShareholderHandler;
import com.leif.mcstockmarket.network.CertificateUnsealPayload;
import com.leif.mcstockmarket.network.ModNetwork;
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
 * Distressed Junk Bond found in dungeon/ruin chests (v1.7.0).
 * Right-click clears the bond for random CR:
 * - 75% small residual recovery (25..75 CR, rarity 0)
 * - 20% restructuring payout (150..320 CR, rarity 1)
 * -  5% 10x miracle asset turnaround (900..2200 CR, rarity 2 + fireworks + broadcast!)
 */
public class DistressedJunkBondItem extends Item {
    public DistressedJunkBondItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide() && player instanceof ServerPlayer sp && sp.getServer() != null) {
            StockMarketSavedData data = StockMarketSavedData.get(sp.getServer());
            MarketEngine engine = data.getEngine();
            EngineConfig cfg = EngineConfig.fromModConfig();
            PlayerAccount acc = engine.getOrCreateAccount(sp.getUUID(), sp.getName().getString(), cfg);

            double roll = level.random.nextDouble();
            double payout;
            int rarity;
            if (roll < 0.02) {
                payout = 500.0 + level.random.nextInt(601); // 500..1100 CR RARE JACKPOT (2%)
                rarity = 2;
            } else if (roll < 0.16) {
                payout = 90.0 + level.random.nextInt(121);  // 90..210 CR restructuring (14%)
                rarity = 1;
            } else {
                payout = 15.0 + level.random.nextInt(41);   // 15..55 CR residual recovery (84%)
                rarity = 0;
            }

            acc.addBalance(payout);
            acc.addTradeRecord(new TradeRecord(engine.getMarketTick(), "BOND", "JUNK", 1, payout, payout, 0.0));
            if (!sp.getAbilities().instabuild) {
                stack.shrink(1);
            }
            sp.inventoryMenu.broadcastChanges();
            data.setDirty();

            if (sp.level() instanceof ServerLevel sl) {
                sl.sendParticles(rarity >= 2 ? ParticleTypes.TOTEM_OF_UNDYING : ParticleTypes.HAPPY_VILLAGER,
                        sp.getX(), sp.getY() + 1.15, sp.getZ(),
                        rarity >= 2 ? 40 : 12, 0.5, 0.45, 0.5, 0.15);
            }
            sp.level().playSound(null, sp.blockPosition(),
                    rarity >= 2 ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.EXPERIENCE_ORB_PICKUP,
                    SoundSource.PLAYERS, 0.9f, rarity >= 2 ? 1.05f : 1.2f);

            if (rarity >= 2) {
                MajorShareholderHandler.spawnCelebrationFirework(sp);
                Component broadcast = Component.translatable("news.mc_stock_market.junk_bond_jackpot",
                        sp.getName().getString(), String.format("%.0f", payout));
                engine.setLatestHeadline(broadcast.getString());
                for (ServerPlayer p : sp.getServer().getPlayerList().getPlayers()) {
                    p.sendSystemMessage(broadcast);
                }
            } else {
                sp.sendSystemMessage(Component.translatable("msg.mc_stock_market.junk_bond_redeemed",
                        String.format("%.1f", payout)));
            }

            PacketDistributor.sendToPlayer(sp, new CertificateUnsealPayload(true, "BOND", 1, payout, rarity));
            ModNetwork.syncToPlayer(sp, false, 0);
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.mc_stock_market.junk_bond.desc").withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable("tooltip.mc_stock_market.junk_bond.odds").withStyle(ChatFormatting.GRAY));
    }
}
