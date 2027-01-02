package com.leif.mcstockmarket.events;

import com.leif.mcstockmarket.MCStockMarket;
import com.leif.mcstockmarket.core.EngineConfig;
import com.leif.mcstockmarket.core.FinanceService;
import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.PlayerAccount;
import com.leif.mcstockmarket.core.StockId;
import com.leif.mcstockmarket.data.StockMarketSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.enchanting.EnchantmentLevelSetEvent;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Pillar 2 & 4 of v1.4.0 Strong Binding:
 * Live stock prices & Major Shareholder status directly reshape Minecraft survival reality!
 * - DSM (>=140 CR): Bonus ore drops (25% all / 50% major), Haste II, bonus mining XP
 * - IGS (>=140 CR): Resistance I, Iron Golem bodyguards, +5 CR mob bounty, emergency shield below 30% HP (90s CD)
 * - BKC (>=140 CR): Native 1.21.1 BLOCK_INTERACTION_RANGE +1.5/+2.5 reach, +8 CR per 32 blocks subsidy, 25% block rebate
 * - EEX (>=140 CR): Speed II + Jump II, zero Ender Pearl damage, 35% pearl/firework conservation
 * - VAG (>=140 CR): Guaranteed double crop drops, 40% twin animal breeding, saturation auto-feed
 * - RST (>=140 CR): 40% cheaper enchanting, +65% bonus XP
 * - ETF (>=135 CR): Golden Age Hero of the Village I + Luck I + global survival CR tips
 */
public class MajorShareholderHandler {
    public static final double SUPER_BULL_PRICE = 140.0;
    public static final double BEAR_CRASH_PRICE = 65.0;
    public static final double ETF_GOLDEN_AGE_PRICE = 135.0;
    public static final double ETF_DEPRESSION_PRICE = 70.0;

    private static final ResourceLocation BKC_REACH_MODIFIER_ID =
            ResourceLocation.fromNamespaceAndPath(MCStockMarket.MOD_ID, "bkc_builder_reach");

    private static final Map<UUID, Long> IGS_SHIELD_COOLDOWN_TICK = new HashMap<>();
    private static final Map<UUID, Integer> BKC_SUBSIDY_COUNTER = new HashMap<>();

    public static void resetSessionState() {
        IGS_SHIELD_COOLDOWN_TICK.clear();
        BKC_SUBSIDY_COUNTER.clear();
    }

    /**
     * Launches a real celebratory Minecraft Firework Rocket above the player on big profits (>= 300 CR) or rank-up!
     */
    public static void spawnCelebrationFirework(ServerPlayer player) {
        if (player == null || player.level().isClientSide()) return;
        ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
        FireworkRocketEntity fw = new FireworkRocketEntity(
                player.level(), player.getX(), player.getY() + 1.6, player.getZ(), rocket);
        player.level().addFreshEntity(fw);
        player.giveExperiencePoints(15);
    }

    /**
     * Periodic tick (every 40 ticks / 2 seconds) applying live passive survival perks & native 1.21.1 reach attributes.
     */
    public static void tickPeriodicBuffs(MinecraftServer server, MarketEngine engine, EngineConfig cfg) {
        if (!cfg.enableMajorShareholderBuffs) return;
        long now = engine.getMarketTick();

        double dsmPrice = engine.getStock(StockId.DSM).getPrice();
        double igsPrice = engine.getStock(StockId.IGS).getPrice();
        double bkcPrice = engine.getStock(StockId.BKC).getPrice();
        double eexPrice = engine.getStock(StockId.EEX).getPrice();
        double vagPrice = engine.getStock(StockId.VAG).getPrice();
        double etfPrice = engine.getStock(StockId.ETF).getPrice();

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PlayerAccount acc = engine.getAccounts().get(player.getUUID());
            if (acc == null) continue;

            // DSM: Haste I for Major Shareholder (upgrades to Haste II below Y<0 or Board Director during Super Bull!)
            boolean dsmMajor = acc.isMajorShareholder(StockId.DSM, dsmPrice, now, cfg);
            boolean dsmDirector = acc.isBoardDirector(StockId.DSM, dsmPrice, now, cfg);
            if (dsmMajor) {
                int amp = (player.getY() < 0.0 || (dsmDirector && dsmPrice >= SUPER_BULL_PRICE)) ? 1 : 0;
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 80, amp, true, false, true));
            } else if (dsmPrice <= BEAR_CRASH_PRICE && player.getY() < 0.0 && player.getRandom().nextDouble() < 0.05) {
                // Mining crisis subtle world pressure on non-shareholders deep underground
                player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 60, 0, true, false, true));
            }

            // IGS: Resistance I + Iron Golem defense + Absorption for Board Director during IGS Super Bull
            if (acc.isMajorShareholder(StockId.IGS, igsPrice, now, cfg)) {
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 0, true, false, true));
                if (acc.isBoardDirector(StockId.IGS, igsPrice, now, cfg)
                        && igsPrice >= SUPER_BULL_PRICE && !player.hasEffect(MobEffects.ABSORPTION)) {
                    player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 0, true, false, true));
                }
                AABB box = player.getBoundingBox().inflate(18.0);
                List<IronGolem> golems = player.level().getEntitiesOfClass(IronGolem.class, box);
                if (!golems.isEmpty()) {
                    List<Monster> threats = player.level().getEntitiesOfClass(Monster.class, player.getBoundingBox().inflate(14.0));
                    Monster nearestThreat = threats.isEmpty() ? null : threats.get(0);
                    for (IronGolem golem : golems) {
                        if (golem.getTarget() == player) {
                            golem.setTarget(null);
                            golem.stopBeingAngry();
                        }
                        if (nearestThreat != null && golem.getTarget() == null) {
                            golem.setTarget(nearestThreat);
                        }
                    }
                }
            }

            // BKC: Real Minecraft 1.21.1 BLOCK_INTERACTION_RANGE reach boost (+1.5 Major / +2.5 Board Director Super Bull!)
            boolean bkcMajor = acc.isMajorShareholder(StockId.BKC, bkcPrice, now, cfg);
            boolean bkcDirector = acc.isBoardDirector(StockId.BKC, bkcPrice, now, cfg);
            AttributeInstance reachAttr = player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE);
            if (reachAttr != null) {
                double desiredBonus = bkcMajor ? ((bkcDirector && bkcPrice >= SUPER_BULL_PRICE) ? 2.5 : 1.5) : 0.0;
                AttributeModifier existing = reachAttr.getModifier(BKC_REACH_MODIFIER_ID);
                if (desiredBonus <= 0.0) {
                    if (existing != null) reachAttr.removeModifier(BKC_REACH_MODIFIER_ID);
                } else if (existing == null || Math.abs(existing.amount() - desiredBonus) > 0.01) {
                    reachAttr.removeModifier(BKC_REACH_MODIFIER_ID);
                    reachAttr.addTransientModifier(new AttributeModifier(
                            BKC_REACH_MODIFIER_ID, desiredBonus, AttributeModifier.Operation.ADD_VALUE));
                }
            }

            // EEX: Speed I (Speed II + Jump II for Board Director during EEX Super Bull!)
            if (acc.isMajorShareholder(StockId.EEX, eexPrice, now, cfg)) {
                boolean bull = acc.isBoardDirector(StockId.EEX, eexPrice, now, cfg) && eexPrice >= SUPER_BULL_PRICE;
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, bull ? 1 : 0, true, false, true));
                if (bull) {
                    player.addEffect(new MobEffectInstance(MobEffects.JUMP, 80, 1, true, false, true));
                }
            }

            // VAG: Hunger savings + Board Director Super Bull auto-feed
            if (acc.isMajorShareholder(StockId.VAG, vagPrice, now, cfg)) {
                if (player.getFoodData().getExhaustionLevel() > 0.3f) {
                    player.getFoodData().setExhaustion(player.getFoodData().getExhaustionLevel() * 0.65f);
                }
                if (acc.isBoardDirector(StockId.VAG, vagPrice, now, cfg)
                        && vagPrice >= SUPER_BULL_PRICE && player.getFoodData().getFoodLevel() < 20) {
                    player.getFoodData().eat(1, 0.8f);
                }
            }

            // ETF: Hero of the Village I + Luck I (for ETF Major Shareholders OR everyone during Golden Age >= 135 CR!)
            if (acc.isMajorShareholder(StockId.ETF, etfPrice, now, cfg) || etfPrice >= ETF_GOLDEN_AGE_PRICE) {
                player.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 80, 0, true, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.LUCK, 80, 0, true, false, true));
            }
        }
    }

    /**
     * IGS Emergency Life-Saving Shield: when an IGS Major Shareholder takes damage and drops below 30% HP,
     * activates Absorption III + Resistance II (90-second cooldown).
     */
    public static void onPlayerDamaged(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;
        EngineConfig cfg = EngineConfig.fromModConfig();
        if (!cfg.enableMajorShareholderBuffs) return;

        if (player.getHealth() > player.getMaxHealth() * 0.30f || player.isDeadOrDying()) return;

        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketEngine engine = data.getEngine();
        long now = engine.getMarketTick();
        PlayerAccount acc = engine.getAccounts().get(player.getUUID());
        double igsPrice = engine.getStock(StockId.IGS).getPrice();
        if (acc == null || !acc.isMajorShareholder(StockId.IGS, igsPrice, now, cfg)) return;

        long last = IGS_SHIELD_COOLDOWN_TICK.getOrDefault(player.getUUID(), -9999L);
        if (now - last < 1800L) return; // 90s cooldown

        IGS_SHIELD_COOLDOWN_TICK.put(player.getUUID(), now);
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 240, 2, false, true, true));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 1, false, true, true));
        player.level().playSound(null, player.blockPosition(),
                SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.6f, 1.3f);
        player.displayClientMessage(Component.translatable("msg.mc_stock_market.igs_emergency_shield"), true);
    }

    private static boolean isSafeRebateBuildingBlock(net.minecraft.world.level.block.state.BlockState state) {
        if (state.hasBlockEntity()) return false;
        net.minecraft.resources.ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (id == null || !"minecraft".equals(id.getNamespace())) return false;
        String p = id.getPath();
        return p.endsWith("_planks") || p.endsWith("_bricks") || p.endsWith("_concrete")
                || p.endsWith("_terracotta") || p.endsWith("_glass") || p.endsWith("_wool")
                || p.endsWith("_stairs") || p.endsWith("_slab") || p.endsWith("_wall")
                || p.equals("stone_bricks") || p.equals("bricks") || p.equals("smooth_stone")
                || p.equals("stone") || p.equals("deepslate") || p.equals("glass")
                || p.equals("quartz_block") || p.equals("sandstone") || p.equals("red_sandstone")
                || p.equals("prismarine") || p.equals("calcite") || p.equals("tuff");
    }

    /**
     * BKC: Builder Haste, high-altitude Slow Falling, 14%/25% safe-whitelist building block rebate,
     * AND +8 CR Government Infrastructure Subsidy every 32 valid building blocks (capped at 120 CR/day)!
     */
    public static void onBlockPlaceBuff(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;
        EngineConfig cfg = EngineConfig.fromModConfig();
        if (!cfg.enableMajorShareholderBuffs) return;

        net.minecraft.world.level.block.state.BlockState placed = event.getPlacedBlock();
        boolean validBuilding = isSafeRebateBuildingBlock(placed);
        if (!validBuilding) return;

        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketEngine engine = data.getEngine();
        PlayerAccount acc = engine.getOrCreateAccount(player.getUUID(), player.getName().getString(), cfg);
        acc.checkDailyReset(engine.getMarketTick() / MarketEngine.TICKS_PER_DAY);
        double bkcPrice = engine.getStock(StockId.BKC).getPrice();
        boolean bull = bkcPrice >= SUPER_BULL_PRICE;

        // Global Infrastructure Subsidy during BKC Super Bull (>= 140 CR): +8 CR every 32 valid blocks (max 120 CR/day!)
        if (bull && !player.isCreative()) {
            int count = BKC_SUBSIDY_COUNTER.getOrDefault(player.getUUID(), 0) + 1;
            if (count >= 32) {
                BKC_SUBSIDY_COUNTER.put(player.getUUID(), 0);
                double grant = acc.tryAddDailyBkcSubsidy(8.0, 120.0);
                if (grant > 0.01) {
                    acc.addBalance(grant);
                    data.setDirty();
                    player.displayClientMessage(Component.translatable("msg.mc_stock_market.bkc_subsidy",
                            String.format("%.0f", grant)), true);
                }
            } else {
                BKC_SUBSIDY_COUNTER.put(player.getUUID(), count);
            }
        }

        if (!acc.isMajorShareholder(StockId.BKC, bkcPrice, engine.getMarketTick(), cfg)) {
            return;
        }

        player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 60, 0, true, false, true));

        boolean isDirector = acc.isBoardDirector(StockId.BKC, bkcPrice, engine.getMarketTick(), cfg);
        double rebateChance = (bull && isDirector) ? 0.25 : 0.14;
        if (!player.isCreative() && player.getRandom().nextDouble() < rebateChance) {
            ItemStack main = player.getMainHandItem();
            if (!main.isEmpty() && main.is(placed.getBlock().asItem())) {
                player.getInventory().add(new ItemStack(main.getItem(), 1));
            }
        }

        BlockPos below = player.blockPosition();
        boolean highUp = true;
        for (int dy = 1; dy <= 4; dy++) {
            if (!player.level().getBlockState(below.below(dy)).isAir()) {
                highUp = false;
                break;
            }
        }
        if (highUp) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0, true, false, true));
        }
    }

    /**
     * EEX: Cross-dimension travel grants Fire Resistance & Absorption.
     */
    public static void onDimensionChangeBuff(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;
        EngineConfig cfg = EngineConfig.fromModConfig();
        if (!cfg.enableMajorShareholderBuffs) return;

        MarketEngine engine = StockMarketSavedData.get(server).getEngine();
        PlayerAccount acc = engine.getAccounts().get(player.getUUID());
        if (acc != null && acc.isMajorShareholder(StockId.EEX, engine.getStock(StockId.EEX).getPrice(), engine.getMarketTick(), cfg)) {
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400, 0, false, true, true));
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 0, false, true, true));
        }
    }

    /**
     * EEX: Probabilistic Ender Pearl market linkage (45%) + reliable zero pearl damage & 35% refund for Major/Director!
     */
    public static void onEnderPearlTeleport(EntityTeleportEvent.EnderPearl event) {
        ServerPlayer player = event.getPlayer();
        MinecraftServer server = player.getServer();
        if (server == null) return;

        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketEngine engine = data.getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        int online = Math.max(1, server.getPlayerCount());
        if (player.getRandom().nextDouble() < 0.45) {
            double applied = engine.injectPlayerSentiment(player.getUUID(), player.getName().getString(), StockId.EEX, +10.0, online, cfg);
            WorldEventListener.checkSystemFlash(server, engine, StockId.EEX, "news.mc_stock_market.event.eex_travel");
            WorldEventListener.showActionBarLink(player, engine, StockId.EEX, applied);
            data.setDirty();
        }

        if (!cfg.enableMajorShareholderBuffs) return;
        PlayerAccount acc = engine.getAccounts().get(player.getUUID());
        double eexPrice = engine.getStock(StockId.EEX).getPrice();
        if (acc != null && acc.isMajorShareholder(StockId.EEX, eexPrice, engine.getMarketTick(), cfg)) {
            event.setAttackDamage(0.0f);
            if (eexPrice >= SUPER_BULL_PRICE && !player.isCreative() && player.getRandom().nextDouble() < 0.35) {
                player.getInventory().add(new ItemStack(Items.ENDER_PEARL, 1));
            }
        }
    }

    /**
     * EEX: Probabilistic Elytra Firework (50%) & 1.21 Wind Charge (35%) mobility linkage + 35% refund during EEX Super Bull!
     */
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ServerPlayer player)) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;

        ItemStack used = event.getItemStack();
        boolean isElytraRocket = player.isFallFlying() && used.is(Items.FIREWORK_ROCKET);
        boolean isWindCharge = used.is(Items.WIND_CHARGE);
        if (!isElytraRocket && !isWindCharge) return;

        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketEngine engine = data.getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        int online = Math.max(1, server.getPlayerCount());

        if (isWindCharge) {
            if (player.getRandom().nextDouble() < 0.35) {
                double applied = engine.injectPlayerSentiment(player.getUUID(), player.getName().getString(), StockId.EEX, +6.0, online, cfg);
                WorldEventListener.showActionBarLink(player, engine, StockId.EEX, applied);
                data.setDirty();
            }
            return;
        }

        if (player.getRandom().nextDouble() < 0.50) {
            double applied = engine.injectPlayerSentiment(player.getUUID(), player.getName().getString(), StockId.EEX, +14.0, online, cfg);
            WorldEventListener.showActionBarLink(player, engine, StockId.EEX, applied);
            data.setDirty();
        }

        if (cfg.enableMajorShareholderBuffs) {
            PlayerAccount acc = engine.getAccounts().get(player.getUUID());
            double eexPrice = engine.getStock(StockId.EEX).getPrice();
            if (acc != null && acc.isMajorShareholder(StockId.EEX, eexPrice, engine.getMarketTick(), cfg)
                    && eexPrice >= SUPER_BULL_PRICE && !player.isCreative() && player.getRandom().nextDouble() < 0.35) {
                player.getInventory().add(new ItemStack(Items.FIREWORK_ROCKET, 1));
            }
        }
    }

    /**
     * RST: 25% (or 40% during RST Super Bull >= 140 CR!) enchanting table level discount.
     */
    public static void onEnchantLevelSet(EnchantmentLevelSetEvent event) {
        if (event.getLevel().isClientSide()) return;
        MinecraftServer server = event.getLevel().getServer();
        if (server == null) return;
        EngineConfig cfg = EngineConfig.fromModConfig();
        if (!cfg.enableMajorShareholderBuffs) return;

        int cost = event.getEnchantLevel();
        if (cost <= 1) return;

        BlockPos pos = event.getPos();
        MarketEngine engine = StockMarketSavedData.get(server).getEngine();
        double rstPrice = engine.getStock(StockId.RST).getPrice();
        double mult = rstPrice >= SUPER_BULL_PRICE ? 0.60 : 0.75;

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.level() == event.getLevel() && player.blockPosition().distSqr(pos) <= 64.0) {
                PlayerAccount acc = engine.getAccounts().get(player.getUUID());
                if (acc != null && acc.isMajorShareholder(StockId.RST, rstPrice, engine.getMarketTick())) {
                    event.setEnchantLevel(Math.max(1, (int) Math.floor(cost * mult)));
                    return;
                }
            }
        }
    }

    /**
     * RST: +30% (or +65% during RST Super Bull >= 140 CR!) bonus XP gain from all sources.
     */
    public static void onPlayerXpChange(PlayerXpEvent.XpChange event) {
        if (event.getAmount() <= 0 || !(event.getEntity() instanceof ServerPlayer player)) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;
        EngineConfig cfg = EngineConfig.fromModConfig();
        if (!cfg.enableMajorShareholderBuffs) return;

        MarketEngine engine = StockMarketSavedData.get(server).getEngine();
        double rstPrice = engine.getStock(StockId.RST).getPrice();
        PlayerAccount acc = engine.getAccounts().get(player.getUUID());
        if (acc != null && acc.isMajorShareholder(StockId.RST, rstPrice, engine.getMarketTick())) {
            double pct = rstPrice >= SUPER_BULL_PRICE ? 0.65 : 0.30;
            int bonus = Math.max(1, (int) Math.round(event.getAmount() * pct));
            event.setAmount(event.getAmount() + bonus);
        }
    }

    /**
     * Delivers weekly cash + physical industry dividend care packages to online shareholders.
     */
    public static void deliverWeeklyDividends(MinecraftServer server, List<FinanceService.DividendPayout> payouts) {
        for (FinanceService.DividendPayout payout : payouts) {
            ServerPlayer player = server.getPlayerList().getPlayer(payout.playerId());
            if (player == null) continue;

            player.sendSystemMessage(Component.translatable("news.mc_stock_market.dividend_payout",
                    String.format("%.2f", payout.cashDividend()), payout.majorStocks().size()));

            for (StockId id : payout.majorStocks()) {
                for (ItemStack gift : buildPhysicalPackage(id)) {
                    if (!player.getInventory().add(gift)) {
                        player.drop(gift, false);
                    }
                }
            }
        }
    }

    private static List<ItemStack> buildPhysicalPackage(StockId id) {
        return switch (id) {
            case DSM -> List.of(new ItemStack(Items.IRON_INGOT, 8), new ItemStack(Items.GOLD_INGOT, 4), new ItemStack(Items.DIAMOND, 1));
            case IGS -> List.of(new ItemStack(Items.ARROW, 16), new ItemStack(Items.GOLDEN_APPLE, 1), new ItemStack(Items.IRON_BLOCK, 1));
            case BKC -> List.of(new ItemStack(Items.STONE_BRICKS, 32), new ItemStack(Items.SCAFFOLDING, 16), new ItemStack(Items.GLASS, 16));
            case EEX -> List.of(new ItemStack(Items.ENDER_PEARL, 4), new ItemStack(Items.FIREWORK_ROCKET, 16));
            case VAG -> List.of(new ItemStack(Items.GOLDEN_CARROT, 16), new ItemStack(Items.COOKED_BEEF, 8), new ItemStack(Items.CAKE, 1));
            case RST -> List.of(new ItemStack(Items.REDSTONE_BLOCK, 4), new ItemStack(Items.SLIME_BALL, 8), new ItemStack(Items.EXPERIENCE_BOTTLE, 8));
            case ETF -> List.of(new ItemStack(Items.EMERALD, 4));
        };
    }
}
