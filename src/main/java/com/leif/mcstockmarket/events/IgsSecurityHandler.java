package com.leif.mcstockmarket.events;

import com.leif.mcstockmarket.core.EngineConfig;
import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.PlayerAccount;
import com.leif.mcstockmarket.core.StockId;
import com.leif.mcstockmarket.core.TradeRecord;
import com.leif.mcstockmarket.data.StockMarketSavedData;
import com.leif.mcstockmarket.network.ModNetwork;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * IGS Private Security Iron Golem hiring, AI bodyguard escort, friendly-fire protection,
 * and timed shift completion (v1.7.0).
 * - Standard Guard: 250 CR (187.5 CR for IGS Major Shareholder), 150 HP, 10 min (12,000 ticks), +6.0 IGS sentiment
 * - Elite Heavy Guard: 600 CR (450 CR for IGS Major Shareholder), 250 HP + Strength I + Resistance I, 15 min (18,000 ticks), +14.0 IGS sentiment
 * - Max 2 active guards per player.
 */
public final class IgsSecurityHandler {
    public static final double STANDARD_COST = 250.0;
    public static final double ELITE_COST = 600.0;
    public static final double MAJOR_SHAREHOLDER_DISCOUNT = 0.75;
    public static final long STANDARD_DURATION_TICKS = 12_000L; // 10 min
    public static final long ELITE_DURATION_TICKS = 18_000L;    // 15 min
    public static final int MAX_GUARDS_PER_PLAYER = 2;

    private static final String TAG_IS_IGS = "mc_stock_market_igs_guard";
    public static final String TAG_OWNER = "mc_stock_market_igs_owner";
    private static final String TAG_ELITE = "mc_stock_market_igs_elite";
    private static final String TAG_EXPIRE = "mc_stock_market_igs_expire";

    private IgsSecurityHandler() {}

    public static double computeHireCost(boolean elite, boolean isIgsMajor) {
        return com.leif.mcstockmarket.core.FinanceService.computeIgsGuardCost(elite, isIgsMajor);
    }

    public static boolean isIgsGuard(Entity entity) {
        return entity instanceof IronGolem && entity.getPersistentData().getBoolean(TAG_IS_IGS);
    }

    public static int countActiveGuards(MinecraftServer server, UUID ownerId) {
        if (server == null || ownerId == null) return 0;
        int count = 0;
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity e : level.getAllEntities()) {
                if (e instanceof IronGolem g && g.isAlive() && isIgsGuard(g)) {
                    CompoundTag pd = g.getPersistentData();
                    if (pd.hasUUID(TAG_OWNER) && ownerId.equals(pd.getUUID(TAG_OWNER))) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    /**
     * Hires an IGS Private Security Iron Golem using CR from the player's securities account.
     */
    public static boolean hireWithCr(ServerPlayer player, boolean elite) {
        MinecraftServer server = player.getServer();
        if (server == null) return false;
        int active = countActiveGuards(server, player.getUUID());
        if (active >= MAX_GUARDS_PER_PLAYER) {
            ModNetwork.sendFeedback(player, Component.translatable("msg.mc_stock_market.igs_max_guards", MAX_GUARDS_PER_PLAYER), false);
            return false;
        }

        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketEngine engine = data.getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        PlayerAccount acc = engine.getOrCreateAccount(player.getUUID(), player.getName().getString(), cfg);
        boolean isMajor = acc.isMajorShareholder(StockId.IGS, engine.getStock(StockId.IGS).getPrice(), engine.getMarketTick());
        double cost = computeHireCost(elite, isMajor);

        if (acc.getBalance() + 1e-6 < cost) {
            ModNetwork.sendFeedback(player, Component.translatable("msg.mc_stock_market.insufficient_balance",
                    String.format("%.2f", cost), String.format("%.2f", acc.getBalance())), false);
            return false;
        }

        if (!spawnGuardForPlayer(player, elite)) {
            return false;
        }

        acc.addBalance(-cost);
        acc.addTradeRecord(new TradeRecord(engine.getMarketTick(), elite ? "IGS_EL" : "IGS_GD", "IGS",
                1, cost, cost, 0.0));
        engine.injectSystemSentiment(StockId.IGS, elite ? 14.0 : 6.0, false);
        data.setDirty();

        ModNetwork.sendFeedback(player, Component.translatable(
                elite ? "msg.mc_stock_market.igs_hire_elite_ok" : "msg.mc_stock_market.igs_hire_std_ok",
                String.format("%.1f", cost)), true);
        ModNetwork.syncToPlayer(player, false, 0);
        return true;
    }

    /**
     * Deploys 1 Standard IGS Guard from a physical IGS Security Contract item (no CR deducted).
     */
    public static boolean deployFromContract(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return false;
        int active = countActiveGuards(server, player.getUUID());
        if (active >= MAX_GUARDS_PER_PLAYER) {
            ModNetwork.sendFeedback(player, Component.translatable("msg.mc_stock_market.igs_max_guards", MAX_GUARDS_PER_PLAYER), false);
            return false;
        }
        if (!spawnGuardForPlayer(player, false)) {
            return false;
        }
        StockMarketSavedData data = StockMarketSavedData.get(server);
        data.getEngine().injectSystemSentiment(StockId.IGS, 6.0, false);
        data.setDirty();
        ModNetwork.sendFeedback(player, Component.translatable("msg.mc_stock_market.igs_contract_deployed"), true);
        ModNetwork.syncToPlayer(player, false, 0);
        return true;
    }

    private static boolean spawnGuardForPlayer(ServerPlayer player, boolean elite) {
        if (!(player.level() instanceof ServerLevel level)) return false;
        IronGolem golem = EntityType.IRON_GOLEM.create(level);
        if (golem == null) return false;

        double angle = level.random.nextDouble() * Math.PI * 2.0;
        double sx = player.getX() + Math.cos(angle) * 2.2;
        double sz = player.getZ() + Math.sin(angle) * 2.2;
        golem.moveTo(sx, player.getY() + 0.1, sz, player.getYRot(), 0.0f);
        golem.setPlayerCreated(true);

        double maxHp = elite ? 250.0 : 150.0;
        var hpAttr = golem.getAttribute(Attributes.MAX_HEALTH);
        if (hpAttr != null) hpAttr.setBaseValue(maxHp);
        golem.setHealth((float) maxHp);

        var followAttr = golem.getAttribute(Attributes.FOLLOW_RANGE);
        if (followAttr != null) followAttr.setBaseValue(36.0);
        var speedAttr = golem.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttr != null) speedAttr.setBaseValue(elite ? 0.34 : 0.31);

        if (elite) {
            var atkAttr = golem.getAttribute(Attributes.ATTACK_DAMAGE);
            if (atkAttr != null) atkAttr.setBaseValue(21.0);
            golem.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, (int) ELITE_DURATION_TICKS, 0, false, false));
            golem.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, (int) ELITE_DURATION_TICKS, 0, false, false));
        }

        Component tag = Component.translatable(
                elite ? "entity.mc_stock_market.igs_guard_elite" : "entity.mc_stock_market.igs_guard_std",
                player.getName().getString());
        golem.setCustomName(tag);
        golem.setCustomNameVisible(true);

        CompoundTag pd = golem.getPersistentData();
        pd.putBoolean(TAG_IS_IGS, true);
        pd.putUUID(TAG_OWNER, player.getUUID());
        pd.putBoolean(TAG_ELITE, elite);
        long duration = elite ? ELITE_DURATION_TICKS : STANDARD_DURATION_TICKS;
        pd.putLong(TAG_EXPIRE, level.getGameTime() + duration);

        level.addFreshEntity(golem);
        StockAdvancementHelper.grant(player, "armed_guard", 50.0);
        level.sendParticles(elite ? ParticleTypes.TOTEM_OF_UNDYING : ParticleTypes.HAPPY_VILLAGER,
                sx, player.getY() + 1.2, sz, 20, 0.5, 0.6, 0.5, 0.12);
        level.playSound(null, golem.blockPosition(),
                SoundEvents.IRON_GOLEM_REPAIR, SoundSource.PLAYERS, 1.0f, elite ? 0.9f : 1.15f);
        return true;
    }

    /**
     * Periodic bodyguard escort, aggressive Debt Collector pursuit, and shift expiration tick (every 10 ticks).
     */
    public static void tickActiveGuards(MinecraftServer server) {
        if (server == null) return;
        for (ServerLevel level : server.getAllLevels()) {
            long now = level.getGameTime();
            List<IronGolem> guards = new ArrayList<>();
            for (Entity e : level.getAllEntities()) {
                if (e instanceof IronGolem g && g.isAlive() && isIgsGuard(g)) {
                    guards.add(g);
                }
            }
            for (IronGolem golem : guards) {
                CompoundTag pd = golem.getPersistentData();
                long expireAt = pd.getLong(TAG_EXPIRE);
                UUID ownerId = pd.hasUUID(TAG_OWNER) ? pd.getUUID(TAG_OWNER) : null;
                ServerPlayer owner = ownerId != null ? server.getPlayerList().getPlayer(ownerId) : null;

                if (expireAt > 0L && now >= expireAt) {
                    level.sendParticles(ParticleTypes.POOF, golem.getX(), golem.getY() + 1.2, golem.getZ(),
                            14, 0.4, 0.6, 0.4, 0.06);
                    level.playSound(null, golem.blockPosition(),
                            SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL, 0.7f, 0.85f);
                    if (owner != null) {
                        owner.sendSystemMessage(Component.translatable("msg.mc_stock_market.igs_shift_ended"));
                    }
                    golem.discard();
                    continue;
                }

                // Elite periodic gentle self-regen
                if (pd.getBoolean(TAG_ELITE) && now % 80L == 0L && golem.getHealth() < golem.getMaxHealth()) {
                    golem.heal(2.0f);
                }

                // Clear illegal targets (never attack players or villagers)
                LivingEntity curTarget = golem.getTarget();
                if (curTarget instanceof Player || curTarget instanceof AbstractVillager || isIgsGuard(curTarget)) {
                    golem.setTarget(null);
                    curTarget = null;
                }

                // Scan around BOTH golem and owner (28-block radius); strictly prioritize Debt Collectors first!
                AABB scan = owner != null && owner.isAlive() && owner.level() == level
                        ? owner.getBoundingBox().minmax(golem.getBoundingBox()).inflate(28.0)
                        : golem.getBoundingBox().inflate(24.0);
                List<LivingEntity> hostiles = level.getEntitiesOfClass(LivingEntity.class, scan,
                        m -> (m instanceof Enemy || DebtEnforcementHandler.isDebtCollector(m))
                                && m.isAlive() && !(m instanceof Player) && !isIgsGuard(m));

                LivingEntity best = null;
                double bestScore = Double.MAX_VALUE;
                for (LivingEntity h : hostiles) {
                    double d = owner != null && owner.level() == level ? h.distanceToSqr(owner) : h.distanceToSqr(golem);
                    // Strongly prioritize Debt Collectors (weighted 10x closer) so IGS guards always intercept them first!
                    double score = DebtEnforcementHandler.isDebtCollector(h) ? d * 0.1 : d;
                    if (score < bestScore) {
                        bestScore = score;
                        best = h;
                    }
                }
                if (best != null) {
                    if (curTarget != best) {
                        golem.setTarget(best);
                    }
                    // Actively drive melee pathfinding so the guard charges Debt Collectors & raiders immediately
                    if (golem.distanceToSqr(best) > 4.0) {
                        golem.getNavigation().moveTo(best, 1.25);
                    }
                    continue;
                }

                if (owner == null || !owner.isAlive() || owner.level() != level) {
                    continue;
                }

                // Escort follow & catch-up teleport when no threats are present
                double distSq = golem.distanceToSqr(owner);
                if (distSq > 676.0) { // > 26 blocks -> teleport safely beside owner
                    golem.teleportTo(owner.getX() + (level.random.nextDouble() - 0.5) * 2.0,
                            owner.getY() + 0.1,
                            owner.getZ() + (level.random.nextDouble() - 0.5) * 2.0);
                    golem.getNavigation().stop();
                } else if (distSq > 49.0 && golem.getTarget() == null) { // > 7 blocks -> walk to owner
                    golem.getNavigation().moveTo(owner, 1.15);
                }
            }
        }
    }

    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (!isIgsGuard(event.getEntity())) return;
        LivingEntity next = event.getNewAboutToBeSetTarget();
        if (next instanceof Player || next instanceof AbstractVillager || isIgsGuard(next)) {
            event.setCanceled(true);
        }
    }

    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        Entity attacker = event.getSource().getEntity();
        // Prevent friendly fire FROM IGS Guard TO players, villagers, or other guards
        // (Players hitting their own guard deal normal damage as expected, and the guard will never retaliate!)
        if (isIgsGuard(attacker)) {
            if (event.getEntity() instanceof Player || event.getEntity() instanceof AbstractVillager || isIgsGuard(event.getEntity())) {
                event.setCanceled(true);
            }
        }
    }
}
