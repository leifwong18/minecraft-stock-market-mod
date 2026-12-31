package com.leif.mcstockmarket.events;

import com.leif.mcstockmarket.item.RelicHelper;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Handles Hedging Talisman defensive triggers against Exchange Debt Collectors and hostile Raiders (v1.7.0).
 */
public final class RelicEventHandler {
    private static final long SHIELD_COOLDOWN_TICKS = 300L; // 15 seconds
    private static final Map<UUID, Long> LAST_SHIELD_TICK = new ConcurrentHashMap<>();

    private RelicEventHandler() {}

    public static void resetSessionState() {
        LAST_SHIELD_TICK.clear();
    }

    public static void onPlayerDamaged(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getNewDamage() <= 0.0f) return;

        Entity attacker = event.getSource().getEntity();
        if (!(attacker instanceof Raider) && !(attacker instanceof AbstractIllager)) {
            return;
        }
        if (!RelicHelper.hasHedgingTalisman(player)) {
            return;
        }

        long now = player.level().getGameTime();
        long last = LAST_SHIELD_TICK.getOrDefault(player.getUUID(), -SHIELD_COOLDOWN_TICKS);
        if (now - last < SHIELD_COOLDOWN_TICKS) {
            return;
        }

        if (!RelicHelper.consumeHedgingTalisman(player, 1)) {
            return;
        }
        LAST_SHIELD_TICK.put(player.getUUID(), now);

        // Grant Resistance II + Absorption II (6 seconds) and push back nearby collectors/raiders!
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 120, 1, false, true, true));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 120, 1, false, true, true));

        AABB area = player.getBoundingBox().inflate(6.0);
        List<LivingEntity> threats = player.level().getEntitiesOfClass(LivingEntity.class, area,
                e -> (e instanceof Raider || e instanceof AbstractIllager) && e.isAlive());
        for (LivingEntity mob : threats) {
            Vec3 push = mob.position().subtract(player.position());
            double len = Math.max(0.1, push.horizontalDistance());
            mob.push((push.x / len) * 1.15, 0.42, (push.z / len) * 1.15);
            mob.hurtMarked = true;
        }

        if (player.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1.0, player.getZ(),
                    22, 0.55, 0.45, 0.55, 0.16);
        }
        player.level().playSound(null, player.blockPosition(),
                SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.0f, 1.1f);
        player.level().playSound(null, player.blockPosition(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.3f);
        player.displayClientMessage(Component.translatable("msg.mc_stock_market.hedging_shield_triggered"), true);
    }
}
