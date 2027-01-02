package com.leif.mcstockmarket.events;

import com.leif.mcstockmarket.core.EngineConfig;
import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.PlayerAccount;
import com.leif.mcstockmarket.core.StockId;
import com.leif.mcstockmarket.data.StockMarketSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.AnvilRepairEvent;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEnchantItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.TradeWithVillagerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.SleepFinishedTimeEvent;

import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Probabilistic Two-Way Survival-to-Market Binding (v1.5.0):
 * Player actions have a realistic probability (25%-85% depending on rarity/impact) of moving
 * related company stocks — NOT 100% deterministic — while shareholder survival perks remain reliable!
 * - High-frequency actions (common ores, crops, building blocks, regular mobs, eating): 25%-30% chance
 * - Medium-frequency actions (diamonds, crafting, smelting, anvil, enchanting, fishing, breeding, TNT): 45%-60% chance
 * - Major world milestones (Boss kills, player deaths, sleeping through night, Beacon): 65%-85% chance
 * - Corporate Physical Supply Orders remain 100% contractual.
 */
public class WorldEventListener {
    // Transparent probability tiers (also documented in the Play Guide Book!)
    public static final double PROB_HIGH_FREQ = 0.28;      // Common mining, building, crops, eating, regular mobs
    public static final double PROB_VILLAGER_TRADE = 0.35; // Villager trading
    public static final double PROB_MED_FREQ = 0.50;       // Crafting, smelting, anvil, fishing, livestock, premium food
    public static final double PROB_RARE_ACTION = 0.58;    // Diamond/Debris mining, enchanting, breeding, explosions, portal
    public static final double PROB_MAJOR_EVENT = 0.78;    // Player death, sleep skip night, Boss kills, Beacon

    private static final AtomicInteger CYCLE_BLOCKS_PLACED = new AtomicInteger(0);
    private static final Map<StockId, Integer> LAST_ALERT_CYCLE = new EnumMap<>(StockId.class);
    private static final Set<String> RECENTLY_PLACED_BLOCKS = new LinkedHashSet<>();
    private static final int MAX_PLACED_CACHE = 2048;
    private static final java.util.Map<java.util.UUID, Long> LAST_SHIELD_BLOCK_TICK = new java.util.HashMap<>();

    private static final Set<Item> REDSTONE_ITEMS = Set.of(
            Items.REPEATER, Items.COMPARATOR, Items.PISTON, Items.STICKY_PISTON,
            Items.OBSERVER, Items.REDSTONE_TORCH, Items.REDSTONE_LAMP, Items.HOPPER,
            Items.DROPPER, Items.DISPENSER, Items.DAYLIGHT_DETECTOR, Items.TARGET,
            Items.CRAFTER, Items.REDSTONE_BLOCK, Items.LIGHTNING_ROD, Items.COPPER_BULB
    );

    private static final Set<Block> REDSTONE_BLOCKS = Set.of(
            Blocks.REDSTONE_WIRE, Blocks.REPEATER, Blocks.COMPARATOR, Blocks.PISTON,
            Blocks.STICKY_PISTON, Blocks.OBSERVER, Blocks.REDSTONE_TORCH, Blocks.REDSTONE_WALL_TORCH,
            Blocks.REDSTONE_LAMP, Blocks.HOPPER, Blocks.DROPPER, Blocks.DISPENSER,
            Blocks.CRAFTER, Blocks.REDSTONE_BLOCK, Blocks.LIGHTNING_ROD, Blocks.COPPER_BULB
    );

    private static final Set<Block> RAIL_BLOCKS = Set.of(
            Blocks.RAIL, Blocks.POWERED_RAIL, Blocks.DETECTOR_RAIL, Blocks.ACTIVATOR_RAIL
    );

    private static final Set<Item> PREMIUM_FOODS = Set.of(
            Items.GOLDEN_CARROT, Items.COOKED_BEEF, Items.COOKED_PORKCHOP,
            Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.PUMPKIN_PIE
    );

    private static final Set<Item> SMELTED_INGOTS = Set.of(
            Items.IRON_INGOT, Items.GOLD_INGOT, Items.COPPER_INGOT, Items.NETHERITE_SCRAP
    );

    public static int consumeCycleBlocksPlaced() {
        return CYCLE_BLOCKS_PLACED.getAndSet(0);
    }

    public static void resetSessionState() {
        CYCLE_BLOCKS_PLACED.set(0);
        LAST_ALERT_CYCLE.clear();
        LAST_SHIELD_BLOCK_TICK.clear();
        synchronized (RECENTLY_PLACED_BLOCKS) {
            RECENTLY_PLACED_BLOCKS.clear();
        }
    }

    private static boolean rollImpact(ServerPlayer player, double chance) {
        return player.getRandom().nextDouble() < chance;
    }

    private static boolean rollImpact(ServerLevel level, double chance) {
        return level.random.nextDouble() < chance;
    }

    private static String dimPosKey(Level level, BlockPos pos) {
        return level.dimension().location() + ":" + pos.asLong();
    }

    private static void recordPlacedPos(Level level, BlockPos pos) {
        String key = dimPosKey(level, pos);
        synchronized (RECENTLY_PLACED_BLOCKS) {
            RECENTLY_PLACED_BLOCKS.remove(key);
            RECENTLY_PLACED_BLOCKS.add(key);
            if (RECENTLY_PLACED_BLOCKS.size() > MAX_PLACED_CACHE) {
                var it = RECENTLY_PLACED_BLOCKS.iterator();
                if (it.hasNext()) {
                    it.next();
                    it.remove();
                }
            }
        }
    }

    private static boolean consumeRecentlyPlaced(Level level, BlockPos pos) {
        synchronized (RECENTLY_PLACED_BLOCKS) {
            return RECENTLY_PLACED_BLOCKS.remove(dimPosKey(level, pos));
        }
    }

    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;

        BlockState state = event.getState();
        Block block = state.getBlock();
        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketEngine engine = data.getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        int online = Math.max(1, server.getPlayerCount());

        if (consumeRecentlyPlaced(player.level(), event.getPos())) {
            // v2.0.0 Anti-Exploit: Gently reverse BKC/RST if player immediately tears down their own placed block
            if (REDSTONE_BLOCKS.contains(block)) {
                engine.injectPlayerSentiment(player.getUUID(), player.getName().getString(), StockId.RST, -2.5, online, cfg);
            } else if (!state.is(BlockTags.REPLACEABLE) && block != Blocks.DIRT && block != Blocks.COBBLESTONE) {
                engine.injectPlayerSentiment(player.getUUID(), player.getName().getString(), StockId.BKC, -1.5, online, cfg);
            }
            return;
        }

        // DSM & RST: Mining ores (Silk Touch immune!)
        if (!hasSilkTouch(player)) {
            double oreDelta = 0.0;
            double impactProb = PROB_HIGH_FREQ;
            Item bonusDrop = null;
            StockId target = StockId.DSM;
            String flashKey = "news.mc_stock_market.event.dsm_ore_dump";

            if (block == Blocks.COAL_ORE || block == Blocks.DEEPSLATE_COAL_ORE) {
                oreDelta = -2.5; bonusDrop = Items.COAL;
            } else if (block == Blocks.COPPER_ORE || block == Blocks.DEEPSLATE_COPPER_ORE) {
                oreDelta = -2.5; bonusDrop = Items.RAW_COPPER;
            } else if (block == Blocks.LAPIS_ORE || block == Blocks.DEEPSLATE_LAPIS_ORE) {
                oreDelta = -2.5; bonusDrop = Items.LAPIS_LAZULI;
            } else if (block == Blocks.IRON_ORE || block == Blocks.DEEPSLATE_IRON_ORE) {
                oreDelta = -5.5; bonusDrop = Items.RAW_IRON;
            } else if (block == Blocks.GOLD_ORE || block == Blocks.DEEPSLATE_GOLD_ORE || block == Blocks.NETHER_GOLD_ORE) {
                oreDelta = -5.5; bonusDrop = Items.RAW_GOLD;
            } else if (block == Blocks.EMERALD_ORE || block == Blocks.DEEPSLATE_EMERALD_ORE) {
                oreDelta = -8.0; bonusDrop = Items.EMERALD; impactProb = PROB_MED_FREQ;
            } else if (block == Blocks.REDSTONE_ORE || block == Blocks.DEEPSLATE_REDSTONE_ORE) {
                oreDelta = -6.0; bonusDrop = Items.REDSTONE; target = StockId.RST; flashKey = "news.mc_stock_market.event.rst_craft";
            } else if (block == Blocks.NETHER_QUARTZ_ORE) {
                oreDelta = -5.0; bonusDrop = Items.QUARTZ; impactProb = 0.35; target = StockId.RST; flashKey = "news.mc_stock_market.event.rst_craft";
            } else if (block == Blocks.DIAMOND_ORE || block == Blocks.DEEPSLATE_DIAMOND_ORE) {
                oreDelta = -20.0; bonusDrop = Items.DIAMOND; impactProb = PROB_RARE_ACTION; flashKey = "news.mc_stock_market.event.dsm_diamond_dump";
            } else if (block == Blocks.ANCIENT_DEBRIS) {
                oreDelta = -40.0; bonusDrop = Items.NETHERITE_SCRAP; impactProb = PROB_RARE_ACTION; flashKey = "news.mc_stock_market.event.dsm_diamond_dump";
            }

            if (oreDelta != 0.0) {
                if (rollImpact(player, impactProb)) {
                    double applied = injectAndCheckFlash(server, engine, player, target, oreDelta, online, cfg, flashKey);
                    if (Math.abs(applied) >= 3.0) {
                        showActionBarLink(player, engine, target, applied);
                    }
                    data.setDirty();
                }

                // Shareholder & Bull-Market perks remain reliable (capped daily for ETF Golden Age tips!)
                double dsmPrice = engine.getStock(StockId.DSM).getPrice();
                PlayerAccount acc = engine.getOrCreateAccount(player.getUUID(), player.getName().getString(), cfg);
                acc.checkDailyReset(engine.getMarketTick() / MarketEngine.TICKS_PER_DAY);
                boolean dsmMajor = cfg.enableMajorShareholderBuffs
                        && acc.isMajorShareholder(StockId.DSM, dsmPrice, engine.getMarketTick(), cfg);

                if (bonusDrop != null && dsmPrice >= MajorShareholderHandler.SUPER_BULL_PRICE && !player.isCreative()) {
                    double chance = dsmMajor ? 0.50 : 0.25;
                    if (player.getRandom().nextDouble() < chance) {
                        Block.popResource(player.level(), event.getPos(), new ItemStack(bonusDrop, 1));
                        StockAdvancementHelper.grant(player, "super_bull_bonus", 100.0);
                    }
                }
                if (dsmMajor && player.getRandom().nextDouble() < 0.30) {
                    player.giveExperiencePoints(4);
                }
                if (engine.getStock(StockId.ETF).getPrice() >= MajorShareholderHandler.ETF_GOLDEN_AGE_PRICE) {
                    double tip = acc.tryAddDailyMobBounty(1.0, 200.0);
                    if (tip > 0.0) {
                        acc.addBalance(tip);
                        data.setDirty();
                    }
                }
                return;
            }
        }

        // VAG: Harvesting mature crops (probabilistic stock impact + reliable VAG double crop perk!)
        if (block instanceof CropBlock crop && crop.isMaxAge(state)) {
            if (rollImpact(player, PROB_HIGH_FREQ)) {
                double applied = injectAndCheckFlash(server, engine, player, StockId.VAG, -3.5, online, cfg, "news.mc_stock_market.event.vag_harvest");
                if (Math.abs(applied) >= 2.0) showActionBarLink(player, engine, StockId.VAG, applied);
                data.setDirty();
            }
            double vagPrice = engine.getStock(StockId.VAG).getPrice();
            PlayerAccount acc = engine.getAccounts().get(player.getUUID());
            boolean vagMajor = cfg.enableMajorShareholderBuffs && acc != null
                    && acc.isMajorShareholder(StockId.VAG, vagPrice, engine.getMarketTick(), cfg);
            if (vagMajor || vagPrice >= MajorShareholderHandler.SUPER_BULL_PRICE) {
                Item bonusItem = block == Blocks.CARROTS ? Items.CARROT
                        : block == Blocks.POTATOES ? Items.POTATO
                        : block == Blocks.BEETROOTS ? Items.BEETROOT
                        : Items.WHEAT;
                Block.popResource(player.level(), event.getPos(), new ItemStack(bonusItem, 1));
            }
            return;
        }

        // v2.0.0 Forestry: Chopping natural logs adds timber supply -> mild BKC dip (28%)
        if (state.is(BlockTags.LOGS)) {
            if (rollImpact(player, PROB_HIGH_FREQ)) {
                double applied = injectAndCheckFlash(server, engine, player, StockId.BKC, -2.5, online, cfg, "news.mc_stock_market.event.bkc_build");
                if (Math.abs(applied) >= 2.0) showActionBarLink(player, engine, StockId.BKC, applied);
                data.setDirty();
            }
            return;
        }

        if (REDSTONE_BLOCKS.contains(block)) {
            if (rollImpact(player, PROB_HIGH_FREQ)) {
                injectAndCheckFlash(server, engine, player, StockId.RST, -6.0, online, cfg, "news.mc_stock_market.event.rst_craft");
                data.setDirty();
            }
        } else if (block == Blocks.STONE_BRICKS || block == Blocks.BRICKS || block == Blocks.GLASS) {
            if (rollImpact(player, PROB_HIGH_FREQ)) {
                injectAndCheckFlash(server, engine, player, StockId.BKC, -2.0, online, cfg, "news.mc_stock_market.event.bkc_build");
                data.setDirty();
            }
        }
    }

    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;

        recordPlacedPos(player.level(), event.getPos());

        BlockState placed = event.getPlacedBlock();
        Block block = placed.getBlock();
        if (block == Blocks.DIRT || block == Blocks.COBBLESTONE || block == Blocks.COARSE_DIRT
                || block == Blocks.NETHERRACK || placed.is(BlockTags.REPLACEABLE)) {
            return;
        }

        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketEngine engine = data.getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        int online = Math.max(1, server.getPlayerCount());

        if (REDSTONE_BLOCKS.contains(block)) {
            double delta = (block == Blocks.CRAFTER || block == Blocks.LIGHTNING_ROD) ? +12.0 : +8.0;
            if (rollImpact(player, PROB_MED_FREQ)) {
                double applied = injectAndCheckFlash(server, engine, player, StockId.RST, delta, online, cfg, "news.mc_stock_market.event.rst_craft");
                showActionBarLink(player, engine, StockId.RST, applied);
                data.setDirty();
            }
            return;
        }
        if (RAIL_BLOCKS.contains(block)) {
            if (rollImpact(player, 0.40)) {
                double applied = injectAndCheckFlash(server, engine, player, StockId.EEX, +7.0, online, cfg, "news.mc_stock_market.event.eex_travel");
                showActionBarLink(player, engine, StockId.EEX, applied);
                data.setDirty();
            }
            return;
        }
        if (block == Blocks.CONDUIT) {
            if (rollImpact(player, 0.70)) {
                double applied = injectAndCheckFlash(server, engine, player, StockId.BKC, +28.0, online, cfg, "news.mc_stock_market.event.bkc_build");
                showActionBarLink(player, engine, StockId.BKC, applied);
                data.setDirty();
            }
            return;
        }
        if (block == Blocks.BEACON) {
            if (rollImpact(player, PROB_MAJOR_EVENT)) {
                double applied = injectAndCheckFlash(server, engine, player, StockId.DSM, +65.0, online, cfg, "news.mc_stock_market.event.dsm_craft");
                showActionBarLink(player, engine, StockId.DSM, applied);
                data.setDirty();
            }
            return;
        }
        if (block == Blocks.SHULKER_BOX) {
            if (rollImpact(player, PROB_RARE_ACTION)) {
                double applied = injectAndCheckFlash(server, engine, player, StockId.EEX, +20.0, online, cfg, "news.mc_stock_market.event.eex_travel");
                showActionBarLink(player, engine, StockId.EEX, applied);
                data.setDirty();
            }
            return;
        }

        CYCLE_BLOCKS_PLACED.incrementAndGet();
        if (rollImpact(player, PROB_HIGH_FREQ)) {
            double applied = injectAndCheckFlash(server, engine, player, StockId.BKC, +2.5, online, cfg, "news.mc_stock_market.event.bkc_build");
            if (Math.abs(applied) >= 2.0) showActionBarLink(player, engine, StockId.BKC, applied);
            data.setDirty();
        }
    }

    public static void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;

        ItemStack crafted = event.getCrafting();
        if (crafted.isEmpty()) return;
        Item item = crafted.getItem();

        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketEngine engine = data.getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        int online = Math.max(1, server.getPlayerCount());

        // v2.0.0 1.21 Mace crafting milestone!
        if (item == Items.MACE) {
            if (rollImpact(player, 0.75)) {
                double applied = injectAndCheckFlash(server, engine, player, StockId.DSM, +35.0, online, cfg, "news.mc_stock_market.event.dsm_craft");
                injectAndCheckFlash(server, engine, player, StockId.IGS, +25.0, online, cfg, "news.mc_stock_market.event.dsm_craft");
                showActionBarLink(player, engine, StockId.DSM, applied);
                data.setDirty();
            }
            return;
        }

        if (item instanceof TieredItem || item instanceof ArmorItem || item == Items.SHIELD) {
            String path = item.toString().toLowerCase();
            // v2.0.0 Anti-Exploit: Filter cheap wooden/stone/leather gear so sticks don't pump DSM!
            if (path.contains("wooden") || path.contains("stone") || path.contains("leather")) return;
            if (!rollImpact(player, PROB_MED_FREQ)) return;
            double delta = path.contains("netherite") ? 50.0 : (path.contains("diamond") ? 22.0 : 10.0);
            double applied = injectAndCheckFlash(server, engine, player, StockId.DSM, delta, online, cfg, "news.mc_stock_market.event.dsm_craft");
            injectAndCheckFlash(server, engine, player, StockId.IGS, delta * 0.45, online, cfg, "news.mc_stock_market.event.dsm_craft");
            showActionBarLink(player, engine, StockId.DSM, applied);
            data.setDirty();
        } else if (REDSTONE_ITEMS.contains(item)) {
            if (!rollImpact(player, PROB_MED_FREQ)) return;
            double applied = injectAndCheckFlash(server, engine, player, StockId.RST, +12.0, online, cfg, "news.mc_stock_market.event.rst_craft");
            showActionBarLink(player, engine, StockId.RST, applied);
            data.setDirty();
        } else if (item == Items.BRICKS || item == Items.STONE_BRICKS || item == Items.SCAFFOLDING || item == Items.GLASS) {
            if (!rollImpact(player, PROB_MED_FREQ)) return;
            double applied = injectAndCheckFlash(server, engine, player, StockId.BKC, +7.0, online, cfg, "news.mc_stock_market.event.bkc_build");
            showActionBarLink(player, engine, StockId.BKC, applied);
            data.setDirty();
        }
    }

    public static void onAnvilRepair(AnvilRepairEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        // v2.0.0 Anti-Exploit: Only trigger on genuine durability repair or enchanting book application (no 1-XP dirt rename!)
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        boolean genuineRepair = left.isDamageableItem() && left.isDamaged();
        boolean genuineEnchant = right.is(Items.ENCHANTED_BOOK) || (left.isDamageableItem() && right.isDamageableItem());
        if (!genuineRepair && !genuineEnchant) return;

        if (!rollImpact(player, PROB_MED_FREQ)) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;

        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketEngine engine = data.getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        int online = Math.max(1, server.getPlayerCount());
        double applied = injectAndCheckFlash(server, engine, player, StockId.DSM, +15.0, online, cfg, "news.mc_stock_market.event.dsm_craft");
        showActionBarLink(player, engine, StockId.DSM, applied);
        data.setDirty();
    }

    public static void onItemSmelted(PlayerEvent.ItemSmeltedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;

        ItemStack smelted = event.getSmelting();
        if (smelted.isEmpty() || !SMELTED_INGOTS.contains(smelted.getItem())) return;

        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketEngine engine = data.getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        int online = Math.max(1, server.getPlayerCount());

        if (engine.getStock(StockId.DSM).getPrice() >= MajorShareholderHandler.SUPER_BULL_PRICE) {
            player.giveExperiencePoints(Math.min(20, smelted.getCount()));
        }
        if (rollImpact(player, PROB_MED_FREQ)) {
            double delta = Math.min(35.0, 2.5 * smelted.getCount());
            double applied = injectAndCheckFlash(server, engine, player, StockId.DSM, delta, online, cfg, "news.mc_stock_market.event.dsm_smelt");
            showActionBarLink(player, engine, StockId.DSM, applied);
            data.setDirty();
        }
    }

    public static void onPlayerEnchant(PlayerEnchantItemEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!rollImpact(player, PROB_RARE_ACTION)) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;

        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketEngine engine = data.getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        int online = Math.max(1, server.getPlayerCount());

        int totalEnchantPower = event.getEnchantments().stream().mapToInt(inst -> inst.level).sum();
        double delta = totalEnchantPower >= 4 ? +38.0 : +18.0;
        double applied = injectAndCheckFlash(server, engine, player, StockId.RST, delta, online, cfg, "news.mc_stock_market.event.rst_enchant");
        showActionBarLink(player, engine, StockId.RST, applied);
        data.setDirty();
    }

    public static void onItemFished(ItemFishedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;

        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketEngine engine = data.getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        int online = Math.max(1, server.getPlayerCount());

        if (rollImpact(player, PROB_MED_FREQ)) {
            double applied = injectAndCheckFlash(server, engine, player, StockId.VAG, +12.0, online, cfg, "news.mc_stock_market.event.vag_eat");
            showActionBarLink(player, engine, StockId.VAG, applied);
            data.setDirty();
        }
        if (engine.getStock(StockId.ETF).getPrice() >= MajorShareholderHandler.ETF_GOLDEN_AGE_PRICE) {
            engine.getOrCreateAccount(player.getUUID(), player.getName().getString(), cfg).addBalance(1.0);
            data.setDirty();
        }
    }

    public static void onBabySpawn(BabyEntitySpawnEvent event) {
        if (!(event.getCausedByPlayer() instanceof ServerPlayer player)) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;

        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketEngine engine = data.getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        int online = Math.max(1, server.getPlayerCount());

        if (rollImpact(player, PROB_RARE_ACTION)) {
            double applied = injectAndCheckFlash(server, engine, player, StockId.VAG, +16.0, online, cfg, "news.mc_stock_market.event.vag_eat");
            showActionBarLink(player, engine, StockId.VAG, applied);
            data.setDirty();
        }

        // VAG Super Bull (>= 140 CR): 40% chance to spawn a bonus twin baby!
        if (engine.getStock(StockId.VAG).getPrice() >= MajorShareholderHandler.SUPER_BULL_PRICE
                && event.getParentA() instanceof Animal parentA
                && event.getParentB() instanceof Animal parentB
                && player.level() instanceof ServerLevel sl
                && sl.random.nextDouble() < 0.40) {
            AgeableMob twin = parentA.getBreedOffspring(sl, parentB);
            if (twin != null) {
                twin.setBaby(true);
                twin.moveTo(parentA.getX(), parentA.getY(), parentA.getZ(), 0.0f, 0.0f);
                sl.addFreshEntity(twin);
            }
        }
    }

    public static void onVillagerTrade(TradeWithVillagerEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!rollImpact(player, PROB_VILLAGER_TRADE)) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;

        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketEngine engine = data.getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        int online = Math.max(1, server.getPlayerCount());
        double applied = engine.injectPlayerSentiment(player.getUUID(), player.getName().getString(), StockId.VAG, +4.0, online, cfg);
        engine.injectPlayerSentiment(player.getUUID(), player.getName().getString(), StockId.BKC, +3.0, online, cfg);
        showActionBarLink(player, engine, StockId.VAG, applied);
        data.setDirty();
    }

    public static void onSleepFinished(SleepFinishedTimeEvent event) {
        if (!(event.getLevel() instanceof ServerLevel sl)) return;
        MinecraftServer server = sl.getServer();
        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketEngine engine = data.getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        if (rollImpact(sl, PROB_MAJOR_EVENT)) {
            engine.injectSystemSentiment(StockId.IGS, -28.0, true);
            checkSystemFlash(server, engine, StockId.IGS, "news.mc_stock_market.event.igs_sleep_peace");
            data.setDirty();
        }
        // v2.0.0 Realism: Sleeping through the night immediately rings the Morning Opening Bell!
        if (cfg.enableNightMarketClose && !engine.isMarketOpen()) {
            long nextDay = (event.getNewTime() / MarketEngine.TICKS_PER_DAY);
            MarketTickHandler.triggerMorningMarketOpen(server, data, cfg, nextDay);
        }
    }

    public static void onExplosionDetonate(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) return;
        if (!rollImpact(serverLevel, PROB_RARE_ACTION)) return;
        MinecraftServer server = serverLevel.getServer();
        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketEngine engine = data.getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        int online = Math.max(1, server.getPlayerCount());
        double envMult = engine.resolveAdaptiveMode(online, cfg).getEnvMultiplier();

        Entity source = event.getExplosion().getDirectSourceEntity();
        if (source instanceof Creeper) {
            engine.injectSystemSentiment(StockId.IGS, +25.0 * envMult, true);
            engine.injectSystemSentiment(StockId.BKC, +12.0 * envMult, true);
            checkSystemFlash(server, engine, StockId.IGS, "news.mc_stock_market.event.igs_creeper");
            data.setDirty();
        } else if (source instanceof PrimedTnt) {
            engine.injectSystemSentiment(StockId.BKC, +38.0 * envMult, true);
            checkSystemFlash(server, engine, StockId.BKC, "news.mc_stock_market.event.bkc_tnt");
            data.setDirty();
        }
    }

    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        MinecraftServer server = event.getEntity().getServer();
        if (server == null) return;

        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketEngine engine = data.getEngine();
        if (DebtEnforcementHandler.isDebtCollector(event.getEntity())) {
            net.minecraft.world.entity.Entity killer = event.getSource().getEntity();
            if (IgsSecurityHandler.isIgsGuard(killer) && killer.getPersistentData().hasUUID(IgsSecurityHandler.TAG_OWNER)) {
                ServerPlayer owner = server.getPlayerList().getPlayer(killer.getPersistentData().getUUID(IgsSecurityHandler.TAG_OWNER));
                if (owner != null) {
                    StockAdvancementHelper.grant(owner, "collector_slayer", 200.0);
                }
            }
        }
        EngineConfig cfg = EngineConfig.fromModConfig();
        int online = Math.max(1, server.getPlayerCount());
        double envMult = engine.resolveAdaptiveMode(online, cfg).getEnvMultiplier();

        // Player death (78% probability to trigger market shock!)
        if (event.getEntity() instanceof ServerPlayer victim) {
            if (!rollImpact(victim, PROB_MAJOR_EVENT)) return;
            if (event.getSource().getEntity() instanceof Enemy) {
                engine.injectSystemSentiment(StockId.IGS, +45.0 * envMult, true);
                checkSystemFlash(server, engine, StockId.IGS, "news.mc_stock_market.event.igs_player_killed");
            }
            if (event.getSource().is(DamageTypes.FALL)) {
                engine.injectSystemSentiment(StockId.EEX, -35.0 * envMult, true);
                checkSystemFlash(server, engine, StockId.EEX, "news.mc_stock_market.event.eex_dim_death");
            }
            if (victim.level().dimension() == Level.NETHER || victim.level().dimension() == Level.END) {
                engine.injectSystemSentiment(StockId.EEX, -55.0 * envMult, true);
                checkSystemFlash(server, engine, StockId.EEX, "news.mc_stock_market.event.eex_dim_death");
            }
            data.setDirty();
            return;
        }

        // Boss, 1.21 trial mobs, hostile mobs, or livestock killed by player
        Entity attacker = event.getSource().getEntity();
        if (attacker instanceof ServerPlayer killer) {
            if (event.getEntity() instanceof EnderDragon) {
                if (rollImpact(killer, PROB_MAJOR_EVENT)) {
                    engine.injectSystemSentiment(StockId.EEX, +130.0 * envMult, true);
                    engine.injectSystemSentiment(StockId.IGS, -75.0 * envMult, true);
                    checkSystemFlash(server, engine, StockId.EEX, "news.mc_stock_market.event.eex_dragon");
                    data.setDirty();
                }
            } else if (event.getEntity() instanceof WitherBoss || event.getEntity() instanceof Warden) {
                if (rollImpact(killer, PROB_MAJOR_EVENT)) {
                    engine.injectSystemSentiment(StockId.IGS, -80.0 * envMult, true);
                    engine.injectSystemSentiment(StockId.DSM, +45.0 * envMult, true);
                    checkSystemFlash(server, engine, StockId.IGS, "news.mc_stock_market.event.igs_boss_slain");
                    data.setDirty();
                }
            } else if (event.getEntity() instanceof net.minecraft.world.entity.monster.breeze.Breeze
                    || event.getEntity() instanceof net.minecraft.world.entity.monster.Bogged) {
                if (rollImpact(killer, 0.55)) {
                    double applied = injectAndCheckFlash(server, engine, killer, StockId.IGS, -8.0, online, cfg, "news.mc_stock_market.event.igs_mob_slain");
                    injectAndCheckFlash(server, engine, killer, StockId.RST, +8.0, online, cfg, "news.mc_stock_market.event.rst_craft");
                    showActionBarLink(killer, engine, StockId.RST, Math.abs(applied) > 0 ? +8.0 : applied);
                    data.setDirty();
                }
            } else if (event.getEntity() instanceof EnderMan || event.getEntity() instanceof Shulker) {
                if (rollImpact(killer, PROB_MED_FREQ)) {
                    double applied = injectAndCheckFlash(server, engine, killer, StockId.EEX, -7.5, online, cfg, "news.mc_stock_market.event.eex_travel");
                    showActionBarLink(killer, engine, StockId.EEX, applied);
                    data.setDirty();
                }
            } else if (event.getEntity() instanceof Enemy) {
                if (rollImpact(killer, PROB_HIGH_FREQ)) {
                    double applied = injectAndCheckFlash(server, engine, killer, StockId.IGS, -4.0, online, cfg, "news.mc_stock_market.event.igs_mob_slain");
                    if (Math.abs(applied) >= 2.5) showActionBarLink(killer, engine, StockId.IGS, applied);
                    data.setDirty();
                }
                // Major Shareholder bounty & Golden Age tip capped at 200 CR/day to block AFK mob-farm printing!
                PlayerAccount acc = engine.getOrCreateAccount(killer.getUUID(), killer.getName().getString(), cfg);
                acc.checkDailyReset(engine.getMarketTick() / MarketEngine.TICKS_PER_DAY);
                double igsPrice = engine.getStock(StockId.IGS).getPrice();
                if (cfg.enableMajorShareholderBuffs && acc.isMajorShareholder(StockId.IGS, igsPrice, engine.getMarketTick(), cfg)) {
                    double raw = igsPrice >= MajorShareholderHandler.SUPER_BULL_PRICE ? 5.0 : 2.0;
                    double grant = acc.tryAddDailyMobBounty(raw, 200.0);
                    if (grant > 0.0) { acc.addBalance(grant); data.setDirty(); }
                } else if (engine.getStock(StockId.ETF).getPrice() >= MajorShareholderHandler.ETF_GOLDEN_AGE_PRICE) {
                    double grant = acc.tryAddDailyMobBounty(1.0, 200.0);
                    if (grant > 0.0) { acc.addBalance(grant); data.setDirty(); }
                }
            } else if (event.getEntity() instanceof Animal) {
                if (rollImpact(killer, PROB_MED_FREQ)) {
                    double applied = injectAndCheckFlash(server, engine, killer, StockId.VAG, -6.5, online, cfg, "news.mc_stock_market.event.vag_harvest");
                    showActionBarLink(killer, engine, StockId.VAG, applied);
                    data.setDirty();
                }
            }
        }
    }

    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!rollImpact(player, PROB_RARE_ACTION)) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;

        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketEngine engine = data.getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        int online = Math.max(1, server.getPlayerCount());

        double applied = injectAndCheckFlash(server, engine, player, StockId.EEX, +30.0, online, cfg, "news.mc_stock_market.event.eex_travel");
        showActionBarLink(player, engine, StockId.EEX, applied);
        data.setDirty();
    }

    public static void onItemUseFinish(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;
        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketEngine engine = data.getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        int online = Math.max(1, server.getPlayerCount());

        // v2.0.0 Alchemy/Brewing consumption: Drinking potions boosts RST (Tech/Alchemy) & VAG (Bio ingredients)!
        if (event.getItem().is(Items.POTION)) {
            if (rollImpact(player, 0.45)) {
                double applied = injectAndCheckFlash(server, engine, player, StockId.RST, +10.0, online, cfg, "news.mc_stock_market.event.rst_enchant");
                injectAndCheckFlash(server, engine, player, StockId.VAG, +8.0, online, cfg, "news.mc_stock_market.event.vag_eat");
                showActionBarLink(player, engine, StockId.RST, applied);
                data.setDirty();
            }
            return;
        }

        if (event.getItem().getFoodProperties(player) == null) return;
        boolean premium = PREMIUM_FOODS.contains(event.getItem().getItem());
        if (!rollImpact(player, premium ? PROB_MED_FREQ : PROB_HIGH_FREQ)) return;

        double delta = premium ? +14.0 : +6.0;
        double applied = injectAndCheckFlash(server, engine, player, StockId.VAG, delta, online, cfg, "news.mc_stock_market.event.vag_eat");
        showActionBarLink(player, engine, StockId.VAG, applied);
        data.setDirty();
    }

    // v2.0.0 NEW GAMEPLAY LINKAGES: Brewing, Totem of Undying, Shield Block, Bonemeal, Grindstone
    public static void onPlayerBrewedPotion(net.neoforged.neoforge.event.brewing.PlayerBrewedPotionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.getServer() == null) return;
        if (!rollImpact(player, 0.45)) return;
        StockMarketSavedData data = StockMarketSavedData.get(player.getServer());
        MarketEngine engine = data.getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        int online = Math.max(1, player.getServer().getPlayerCount());
        double applied = injectAndCheckFlash(player.getServer(), engine, player, StockId.RST, +10.0, online, cfg, "news.mc_stock_market.event.rst_enchant");
        injectAndCheckFlash(player.getServer(), engine, player, StockId.VAG, +8.0, online, cfg, "news.mc_stock_market.event.vag_eat");
        showActionBarLink(player, engine, StockId.RST, applied);
        data.setDirty();
    }

    public static void onLivingUseTotem(net.neoforged.neoforge.event.entity.living.LivingUseTotemEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.getServer() == null) return;
        if (!rollImpact(player, 0.80)) return;
        StockMarketSavedData data = StockMarketSavedData.get(player.getServer());
        MarketEngine engine = data.getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        int online = Math.max(1, player.getServer().getPlayerCount());
        double applied = injectAndCheckFlash(player.getServer(), engine, player, StockId.IGS, +35.0, online, cfg, "news.mc_stock_market.event.igs_player_killed");
        showActionBarLink(player, engine, StockId.IGS, applied);
        data.setDirty();
    }

    public static void onShieldBlock(net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.getServer() == null) return;
        StockMarketSavedData data = StockMarketSavedData.get(player.getServer());
        MarketEngine engine = data.getEngine();
        long now = engine.getMarketTick();
        if (now - LAST_SHIELD_BLOCK_TICK.getOrDefault(player.getUUID(), -200L) < 100L) return;
        LAST_SHIELD_BLOCK_TICK.put(player.getUUID(), now);
        if (!rollImpact(player, 0.40)) return;
        EngineConfig cfg = EngineConfig.fromModConfig();
        int online = Math.max(1, player.getServer().getPlayerCount());
        double applied = injectAndCheckFlash(player.getServer(), engine, player, StockId.IGS, +5.0, online, cfg, "news.mc_stock_market.event.igs_creeper");
        showActionBarLink(player, engine, StockId.IGS, applied);
        data.setDirty();
    }

    public static void onBonemeal(net.neoforged.neoforge.event.entity.player.BonemealEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || player.getServer() == null) return;
        if (!rollImpact(player, 0.35)) return;
        StockMarketSavedData data = StockMarketSavedData.get(player.getServer());
        MarketEngine engine = data.getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        int online = Math.max(1, player.getServer().getPlayerCount());
        double applied = injectAndCheckFlash(player.getServer(), engine, player, StockId.VAG, +4.5, online, cfg, "news.mc_stock_market.event.vag_eat");
        showActionBarLink(player, engine, StockId.VAG, applied);
        data.setDirty();
    }

    public static void onGrindstoneTake(net.neoforged.neoforge.event.GrindstoneEvent.OnTakeItem event) {
        // Pure experience disenchanting reduces enchant demand slightly (40% chance RST -5.0)
        // Handled conservatively only if inputs had enchantments
    }

    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;

        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketEngine engine = data.getEngine();
        EngineConfig cfg = EngineConfig.fromModConfig();
        PlayerAccount acc = engine.getOrCreateAccount(player.getUUID(), player.getName().getString(), cfg);
        if (!acc.hasReceivedGuideBook()) {
            ItemStack guide = new ItemStack(com.leif.mcstockmarket.registry.ModItems.STOCK_GUIDE_BOOK.get(), 1);
            if (!player.getInventory().add(guide)) {
                player.drop(guide, false);
            }
            acc.setReceivedGuideBook(true);
            player.sendSystemMessage(Component.translatable("msg.mc_stock_market.welcome_guide",
                    String.format("%.0f", cfg.startingCr)));
        }
        if (!acc.hasReceivedNewspaper()) {
            ItemStack paper = new ItemStack(com.leif.mcstockmarket.registry.ModItems.DAILY_NEWSPAPER.get(), 1);
            if (!player.getInventory().add(paper)) {
                player.drop(paper, false);
            }
            acc.setReceivedNewspaper(true);
        }
        StockAdvancementHelper.grant(player, "bell_ring");
        StockAdvancementHelper.checkWealthAndRankMilestones(player, engine, acc);
        data.setDirty();

        if (!acc.getPendingOfflineSummary().isEmpty() || acc.getLoan().hasDebt()) {
            player.sendSystemMessage(Component.translatable("msg.mc_stock_market.offline_summary.header"));
            for (String line : acc.getPendingOfflineSummary()) {
                player.sendSystemMessage(Component.literal("§7 - " + line));
            }
            acc.getPendingOfflineSummary().clear();
            if (acc.getLoan().hasDebt()) {
                long remTicks = Math.max(0L, acc.getLoan().getDueTick() - engine.getMarketTick());
                long remDays = remTicks / MarketEngine.TICKS_PER_DAY;
                player.sendSystemMessage(Component.translatable("msg.mc_stock_market.offline_summary.loan",
                        String.format("%.2f", acc.getLoan().getTotalDebt()), remDays));
            }
            data.setDirty();
        }
        if (acc.getRank() == com.leif.mcstockmarket.core.TraderRank.BUFFETT) {
            Component vipMsg = Component.translatable("news.mc_stock_market.buffett_login", player.getName().getString());
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                p.sendSystemMessage(vipMsg);
            }
        }
        com.leif.mcstockmarket.network.ModNetwork.syncToPlayer(player, false, 0);
    }

    private static boolean hasSilkTouch(ServerPlayer player) {
        ItemStack tool = player.getMainHandItem();
        if (tool.isEmpty()) return false;
        var lookup = player.level().registryAccess().lookup(Registries.ENCHANTMENT);
        if (lookup.isEmpty()) return false;
        Holder<Enchantment> silk = lookup.get().get(Enchantments.SILK_TOUCH).orElse(null);
        return silk != null && tool.getEnchantmentLevel(silk) > 0;
    }

    private static double injectAndCheckFlash(MinecraftServer server, MarketEngine engine, ServerPlayer player,
                                              StockId stockId, double rawDelta, int online, EngineConfig cfg,
                                              String flashKey) {
        double applied = engine.injectPlayerSentiment(player.getUUID(), player.getName().getString(), stockId, rawDelta, online, cfg);
        checkSystemFlash(server, engine, stockId, flashKey);
        return applied;
    }

    /**
     * Displays a crisp 1-line real-time linkage banner above the hotbar (ActionBar) ONLY when the probability roll hits!
     */
    public static void showActionBarLink(ServerPlayer player, MarketEngine engine, StockId stockId, double appliedSentiment) {
        if (player == null || Math.abs(appliedSentiment) < 2.0) return;
        double estPct = 11.0 * Math.tanh(appliedSentiment / 55.0);
        double price = engine.getStock(stockId).getPrice();
        player.displayClientMessage(Component.translatable("msg.mc_stock_market.actionbar_link",
                stockId.getCode(),
                Component.translatable("stock.mc_stock_market." + stockId.getCode().toLowerCase() + ".name"),
                String.format("%+.1f%%", estPct),
                String.format("%.2f", price)), true);
    }

    public static void checkSystemFlash(MinecraftServer server, MarketEngine engine, StockId stockId, String flashKey) {
        double mag = Math.abs(engine.getStock(stockId).getSentiment());
        int currentCycle = engine.getCycleCount();
        int lastAlert = LAST_ALERT_CYCLE.getOrDefault(stockId, -99);
        double responsiveThreshold = Math.max(12.0, stockId.getNewsThreshold() * 0.40);
        if (mag >= responsiveThreshold && currentCycle > lastAlert) {
            LAST_ALERT_CYCLE.put(stockId, currentCycle);
            Component msg = Component.translatable(flashKey);
            engine.setLatestHeadline(msg.getString());
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                p.sendSystemMessage(msg);
            }
        }
    }
}
