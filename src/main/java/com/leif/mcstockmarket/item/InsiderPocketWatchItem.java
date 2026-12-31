package com.leif.mcstockmarket.item;

import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.StockId;
import com.leif.mcstockmarket.data.StockMarketSavedData;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Insider Pocket Watch Relic (durability 12, repairable with Gold Ingots).
 * - Passive (offhand/hotbar): Boosts Securities Broker tip accuracy from 70% -> 85% (consumes 1 durability).
 * - Active (right-click, 60s cooldown): Peeks at current institutional Hot/Cold rotation & strongest bullish/bearish
 *   sentiment pressure across the market (consumes 1 durability).
 */
public class InsiderPocketWatchItem extends Item {
    public static final int PEEK_COOLDOWN_TICKS = 1200; // 60 seconds

    public InsiderPocketWatchItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }

        if (!level.isClientSide() && player instanceof ServerPlayer sp && sp.getServer() != null) {
            StockMarketSavedData data = StockMarketSavedData.get(sp.getServer());
            MarketEngine engine = data.getEngine();

            StockId hot = engine.getHotStock();
            StockId cold = engine.getColdStock();

            StockId strongestBull = StockId.DSM;
            double maxSent = Double.NEGATIVE_INFINITY;
            StockId strongestBear = StockId.VAG;
            double minSent = Double.POSITIVE_INFINITY;
            for (StockId id : StockId.individualStocks()) {
                double s = engine.getStock(id).getSentiment();
                if (s > maxSent) {
                    maxSent = s;
                    strongestBull = id;
                }
                if (s < minSent) {
                    minSent = s;
                    strongestBear = id;
                }
            }

            sp.sendSystemMessage(Component.translatable("msg.mc_stock_market.watch_peek_header"));
            sp.sendSystemMessage(Component.translatable("msg.mc_stock_market.watch_peek_rotation",
                    hot.getCode(), cold.getCode()));
            sp.sendSystemMessage(Component.translatable("msg.mc_stock_market.watch_peek_pressure",
                    strongestBull.getCode(), String.format("%+.1f", maxSent),
                    strongestBear.getCode(), String.format("%+.1f", minSent)));

            sp.getCooldowns().addCooldown(this, PEEK_COOLDOWN_TICKS);
            RelicHelper.damageRelic(sp, stack, 1);

            if (sp.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.ENCHANT, sp.getX(), sp.getY() + 1.1, sp.getZ(),
                        16, 0.35, 0.35, 0.35, 0.25);
            }
            sp.level().playSound(null, sp.blockPosition(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.85f, 1.35f);
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return repair.is(Items.GOLD_INGOT) || super.isValidRepairItem(toRepair, repair);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.mc_stock_market.pocket_watch.passive").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.mc_stock_market.pocket_watch.active").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.mc_stock_market.pocket_watch.usage").withStyle(ChatFormatting.GRAY));
    }
}
