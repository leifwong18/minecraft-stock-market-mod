package com.leif.mcstockmarket.events;

import com.leif.mcstockmarket.core.EngineConfig;
import com.leif.mcstockmarket.core.FinanceService;
import com.leif.mcstockmarket.core.FxPair;
import com.leif.mcstockmarket.core.LoanState;
import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.PlayerAccount;
import com.leif.mcstockmarket.data.StockMarketSavedData;
import com.leif.mcstockmarket.network.ModNetwork;
import com.leif.mcstockmarket.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Enforces overdue loan asset liquidation across main inventory, hotbar, offhand, and worn armor
 * (strictly exempting mc_stock_market:stock_phone), plus hostile Exchange Debt Collector spawns.
 */
public class DebtEnforcementHandler {

    /**
     * Evaluates a single item stack's unit liquidation value in CR per Section 8.4.
     */
    public static double evaluateUnitValue(ItemStack stack, MarketEngine engine, EngineConfig cfg) {
        if (stack.isEmpty() || isExempt(stack)) {
            return 0.0;
        }
        Item item = stack.getItem();

        // 1. Physical Stock Certificates valued at live share value
        var cert = stack.get(com.leif.mcstockmarket.registry.ModDataComponents.CERTIFICATE_DATA.get());
        if (cert != null && cert.shares() > 0) {
            var stockOpt = com.leif.mcstockmarket.core.StockId.fromCode(cert.stockCode());
            if (stockOpt.isPresent()) {
                return cert.shares() * engine.getStock(stockOpt.get()).getPrice();
            }
        }

        // 2. FX precious currencies valued at live FX Bid price
        if (item == Items.EMERALD) {
            return engine.getFxPool(FxPair.EMR_CR).getCurrentBidRate(cfg);
        }
        if (item == Items.DIAMOND) {
            return engine.getFxPool(FxPair.DIA_CR).getCurrentBidRate(cfg);
        }
        if (item == Items.NETHERITE_INGOT) {
            return engine.getFxPool(FxPair.NET_CR).getCurrentBidRate(cfg);
        }

        // 2. Worn armor & tiered tools with durability ratio
        double durabilityRatio = 1.0;
        if (stack.isDamageableItem() && stack.getMaxDamage() > 0) {
            durabilityRatio = Math.max(0.1,
                    (double) (stack.getMaxDamage() - stack.getDamageValue()) / stack.getMaxDamage());
        }

        if (item instanceof ArmorItem armor) {
            double baseMat = armorMaterialValue(armor);
            return baseMat * durabilityRatio;
        }
        if (item instanceof TieredItem tool) {
            double baseMat = toolTierValue(tool);
            return baseMat * durabilityRatio;
        }

        // 3. High-value rare items & enchanted books
        if (item == Items.NETHER_STAR || item == Items.ELYTRA || item == Items.TOTEM_OF_UNDYING || item == Items.BEACON) {
            return 50.0 * durabilityRatio;
        }
        if (item == Items.ENCHANTED_GOLDEN_APPLE) return 45.0;
        if (item == Items.ANCIENT_DEBRIS || item == Items.NETHERITE_SCRAP) return 40.0;
        if (item == Items.ENCHANTED_BOOK || item == Items.TRIDENT || item == Items.MACE) return 25.0 * durabilityRatio;
        if (item == Items.DIAMOND_BLOCK) return engine.getFxPool(FxPair.DIA_CR).getCurrentBidRate(cfg) * 9.0;
        if (item == Items.EMERALD_BLOCK) return engine.getFxPool(FxPair.EMR_CR).getCurrentBidRate(cfg) * 9.0;
        if (item == Items.NETHERITE_BLOCK) return engine.getFxPool(FxPair.NET_CR).getCurrentBidRate(cfg) * 9.0;

        // 4. Ingots & mineral resources (v2.0.0 Fix: strictly below vending buyback rates to prevent debt-default money printing!)
        if (item == Items.GOLD_INGOT) return 2.2;
        if (item == Items.IRON_INGOT) return 1.2;
        if (item == Items.GOLDEN_APPLE) return 12.0;
        if (item == Items.COPPER_INGOT || item == Items.REDSTONE || item == Items.LAPIS_LAZULI
                || item == Items.QUARTZ || item == Items.AMETHYST_SHARD) return 0.4;
        if (item == Items.IRON_BLOCK) return 10.8;
        if (item == Items.GOLD_BLOCK) return 19.8;

        // 5. High-tier consumables & utility items
        if (item == Items.ENDER_PEARL || item == Items.BLAZE_ROD || item == Items.EXPERIENCE_BOTTLE
                || item == Items.GOLDEN_CARROT || item == Items.POTION) return 1.5;
        if (item == Items.COOKED_BEEF || item == Items.COOKED_PORKCHOP || item == Items.CAKE
                || item == Items.FIREWORK_ROCKET || item == Items.ARROW) return 0.2;

        // 6. Common blocks & miscellaneous items (minimal salvage value so junk cannot print CR)
        return stack.isDamageableItem() ? 1.5 * durabilityRatio : 0.05;
    }

    public static final String TAG_DEBT_COLLECTOR = "mc_stock_market_debt_collector";

    public static boolean isDebtCollector(net.minecraft.world.entity.Entity entity) {
        return entity != null && entity.getPersistentData().getBoolean(TAG_DEBT_COLLECTOR);
    }

    public static boolean isExempt(ItemStack stack) {
        return stack.is(ModItems.STOCK_PHONE.get())
                || stack.is(ModItems.ONLINE_SHOP_TERMINAL.get())
                || stack.is(ModItems.STOCK_GUIDE_BOOK.get())
                || stack.is(ModItems.DAILY_NEWSPAPER.get());
    }

    private static boolean isHardAsset(ItemStack stack) {
        if (stack.is(Items.EMERALD) || stack.is(Items.DIAMOND) || stack.is(Items.NETHERITE_INGOT)
                || stack.is(Items.EMERALD_BLOCK) || stack.is(Items.DIAMOND_BLOCK) || stack.is(Items.NETHERITE_BLOCK)) {
            return true;
        }
        var cert = stack.get(com.leif.mcstockmarket.registry.ModDataComponents.CERTIFICATE_DATA.get());
        return cert != null && cert.shares() > 0;
    }

    private static double armorMaterialValue(ArmorItem armor) {
        var mat = armor.getMaterial();
        if (mat.is(ArmorMaterials.NETHERITE)) return 450.0;
        if (mat.is(ArmorMaterials.DIAMOND)) return 80.0;
        if (mat.is(ArmorMaterials.GOLD)) return 10.0;
        if (mat.is(ArmorMaterials.IRON)) return 6.0;
        if (mat.is(ArmorMaterials.CHAIN)) return 2.0;
        return 0.5;
    }

    private static double toolTierValue(TieredItem tool) {
        var tier = tool.getTier();
        if (tier == Tiers.NETHERITE) return 450.0;
        if (tier == Tiers.DIAMOND) return 80.0;
        if (tier == Tiers.GOLD) return 10.0;
        if (tier == Tiers.IRON) return 6.0;
        if (tier == Tiers.STONE) return 0.5;
        return 0.25;
    }

    /**
     * Performs complete overdue asset seizure on an online player:
     * 1) Cash CR + force-sold stocks + force-closed leveraged/FX margin + clawed-back pending online orders
     * 2) Precious gems (Emerald/Diamond/Netherite) across main+offhand
     * 3) Offhand + main inventory items
     * 4) Worn armor slots (4 slots)
     * Strictly exempts stock_phone, online_shop_terminal, guide_book, and daily_newspaper.
     */
    public static boolean enforceSeizureOnPlayer(ServerPlayer player, StockMarketSavedData data, EngineConfig cfg) {
        MarketEngine engine = data.getEngine();
        PlayerAccount acc = engine.getOrCreateAccount(player.getUUID(), player.getName().getString(), cfg);
        LoanState loan = acc.getLoan();
        if (!loan.hasDebt()) return false;

        List<String> receiptParts = new ArrayList<>();
        double totalSurplusReturned = 0.0;

        // Step 0 (v2.0.0 Anti-Asset-Hiding): Claw back in-transit Online Shop orders before inventory seizure!
        double clawedOnline = data.getVendingMarket().forceCancelPlayerOrdersForDebt(player.getUUID());
        if (clawedOnline > 0.01) {
            double paid = loan.applyPayment(clawedOnline);
            double leftover = clawedOnline - paid;
            if (leftover > 0.01) acc.addBalance(leftover);
            receiptParts.add(String.format("Online Orders %.1f CR", clawedOnline));
        }

        // Step 1: Cash + Stock holdings + active Leveraged/FX margin positions
        FinanceService.AccountLiquidationReport acctRep =
                FinanceService.liquidateAccountCashAndStocksForDebt(engine, acc, cfg);
        if (acctRep.cashSeized() > 0.01) {
            receiptParts.add(String.format("CR %.1f", acctRep.cashSeized()));
        }
        if (acctRep.stockProceeds() > 0.01) {
            receiptParts.add(Component.translatable("msg.mc_stock_market.seizure_stocks_part",
                    acctRep.sharesSold(), String.format("%.1f", acctRep.stockProceeds())).getString());
        }

        // Step 2..4: Inventory seizure if still in debt
        Inventory inv = player.getInventory();
        if (loan.hasDebt()) {
            // Pass A: Hard currencies (Emerald / Diamond / Netherite Ingot) first
            totalSurplusReturned += seizeMatchingSlots(inv.items, true, acc, loan, engine, cfg, receiptParts);
            if (cfg.liquidateArmorAndOffhand && loan.hasDebt()) {
                totalSurplusReturned += seizeMatchingSlots(inv.offhand, true, acc, loan, engine, cfg, receiptParts);
            }
            // Pass B: Remaining offhand & main inventory
            if (cfg.liquidateArmorAndOffhand && loan.hasDebt()) {
                totalSurplusReturned += seizeMatchingSlots(inv.offhand, false, acc, loan, engine, cfg, receiptParts);
            }
            if (loan.hasDebt()) {
                totalSurplusReturned += seizeMatchingSlots(inv.items, false, acc, loan, engine, cfg, receiptParts);
            }
            // Pass C: Worn armor slots (helmet, chestplate, leggings, boots)
            if (cfg.liquidateArmorAndOffhand && loan.hasDebt()) {
                totalSurplusReturned += seizeMatchingSlots(inv.armor, false, acc, loan, engine, cfg, receiptParts);
            }
        }

        if (receiptParts.isEmpty()) {
            return false;
        }

        data.setDirty();
        player.inventoryMenu.broadcastChanges();
        player.containerMenu.broadcastChanges();

        String summary = String.join(", ", receiptParts.subList(0, Math.min(8, receiptParts.size())));
        if (receiptParts.size() > 8) {
            summary += " ... (+" + (receiptParts.size() - 8) + ")";
        }
        if (totalSurplusReturned > 0.01) {
            summary += " " + Component.translatable("msg.mc_stock_market.seizure_change_part",
                    String.format("%.1f", totalSurplusReturned)).getString();
        }

        player.sendSystemMessage(Component.translatable("news.mc_stock_market.seizure_receipt",
                summary, String.format("%.2f", loan.getTotalDebt())));
        player.level().playSound(null, player.blockPosition(),
                SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.8f, 0.65f);
        ModNetwork.sendToast(player, "toast.mc_stock_market.seizure_title",
                Component.translatable("toast.mc_stock_market.seizure_body",
                        String.format("%.1f", loan.getTotalDebt())).getString(), true);
        ModNetwork.syncToPlayer(player, false, 0);
        return true;
    }

    private static double seizeMatchingSlots(List<ItemStack> slots, boolean hardCurrencyOnly,
                                             PlayerAccount acc, LoanState loan,
                                             MarketEngine engine, EngineConfig cfg, List<String> receiptParts) {
        double surplusTotal = 0.0;
        for (int i = 0; i < slots.size() && loan.hasDebt(); i++) {
            ItemStack stack = slots.get(i);
            if (stack.isEmpty() || isExempt(stack)) continue;

            boolean isHard = isHardAsset(stack);
            if (hardCurrencyOnly && !isHard) continue;

            double unitVal = evaluateUnitValue(stack, engine, cfg);
            if (unitVal <= 0.0) continue;

            int count = stack.getCount();
            int needed = (int) Math.ceil(loan.getTotalDebt() / unitVal);
            int take = Math.min(count, Math.max(1, needed));
            double credit = take * unitVal;
            double applied = loan.applyPayment(credit);
            double surplus = credit - applied;
            // v2.0.0 Fix: Only hard currencies/stock certificates return cash CR change (no junk liquidation mint!)
            if (isHard && surplus > 0.01) {
                acc.addBalance(surplus);
                surplusTotal += surplus;
            }

            String itemName = stack.getHoverName().getString();
            stack.shrink(take);
            if (stack.isEmpty()) {
                slots.set(i, ItemStack.EMPTY);
            }
            receiptParts.add(String.format("%s x%d (%.1f CR)", itemName, take, credit));
        }
        return surplusTotal;
    }

    /**
     * Continuous debt collection whenever an overdue debtor picks up new items.
     */
    public static void onItemPickup(ItemEntityPickupEvent.Post event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;
        StockMarketSavedData data = StockMarketSavedData.get(server);
        MarketEngine engine = data.getEngine();
        PlayerAccount acc = engine.getAccounts().get(player.getUUID());
        if (acc == null || !acc.getLoan().isOverdue(engine.getMarketTick())) return;

        enforceSeizureOnPlayer(player, data, EngineConfig.fromModConfig());
    }

    /**
     * Spawns 2 hostile "Exchange Debt Collector" Pillagers near an online overdue player in the Overworld.
     */
    public static void spawnDebtCollectors(ServerPlayer player, MarketEngine engine) {
        if (!(player.level() instanceof ServerLevel level)) return;
        if (level.dimension() != Level.OVERWORLD) return;

        BlockPos origin = player.blockPosition();
        for (int i = 0; i < 2; i++) {
            Pillager collector = EntityType.PILLAGER.create(level);
            if (collector == null) continue;
            double angle = level.random.nextDouble() * Math.PI * 2.0;
            double dx = Math.cos(angle) * (4.5 + level.random.nextDouble() * 3.0);
            double dz = Math.sin(angle) * (4.5 + level.random.nextDouble() * 3.0);
            double x = origin.getX() + dx;
            double z = origin.getZ() + dz;
            double y = origin.getY() + 0.5;

            collector.moveTo(x, y, z, level.random.nextFloat() * 360.0f, 0.0f);
            collector.setCustomName(Component.translatable("entity.mc_stock_market.debt_collector"));
            collector.setCustomNameVisible(true);
            collector.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.CROSSBOW));
            collector.getPersistentData().putBoolean(TAG_DEBT_COLLECTOR, true);
            collector.setTarget(player);
            level.addFreshEntity(collector);
        }

        Component alert = Component.translatable("news.mc_stock_market.collector_warning", player.getName().getString());
        engine.setLatestHeadline(alert.getString());
        MinecraftServer server = player.getServer();
        if (server != null) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                p.sendSystemMessage(alert);
            }
        }
        player.level().playSound(null, player.blockPosition(),
                SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 0.9f, 0.85f);
    }
}
