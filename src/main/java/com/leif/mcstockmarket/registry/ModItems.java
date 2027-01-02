package com.leif.mcstockmarket.registry;

import com.leif.mcstockmarket.MCStockMarket;
import com.leif.mcstockmarket.item.AncientStockCertificateItem;
import com.leif.mcstockmarket.item.DistressedJunkBondItem;
import com.leif.mcstockmarket.item.GoldenAbacusItem;
import com.leif.mcstockmarket.item.HedgingTalismanItem;
import com.leif.mcstockmarket.item.IgsSecurityContractItem;
import com.leif.mcstockmarket.item.InsiderPocketWatchItem;
import com.leif.mcstockmarket.item.StockCertificateItem;
import com.leif.mcstockmarket.item.StockGuideBookItem;
import com.leif.mcstockmarket.item.StockPhoneItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MCStockMarket.MOD_ID);

    public static final DeferredItem<StockPhoneItem> STOCK_PHONE = ITEMS.register("stock_phone",
            () -> new StockPhoneItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<BlockItem> STOCK_TERMINAL = ITEMS.register("stock_terminal",
            () -> new BlockItem(ModBlocks.STOCK_TERMINAL.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> STOCK_LED_BOARD = ITEMS.register("stock_led_board",
            () -> new BlockItem(ModBlocks.STOCK_LED_BOARD.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> CR_VENDING_MACHINE = ITEMS.register("cr_vending_machine",
            () -> new BlockItem(ModBlocks.CR_VENDING_MACHINE.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> STOCK_REDSTONE_SENSOR = ITEMS.register("stock_redstone_sensor",
            () -> new BlockItem(ModBlocks.STOCK_REDSTONE_SENSOR.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> PROFIT_CURVE_FRAME = ITEMS.register("profit_curve_frame",
            () -> new BlockItem(ModBlocks.PROFIT_CURVE_FRAME.get(), new Item.Properties().rarity(net.minecraft.world.item.Rarity.UNCOMMON)));

    public static final DeferredItem<StockCertificateItem> STOCK_CERTIFICATE = ITEMS.register("stock_certificate",
            () -> new StockCertificateItem(new Item.Properties().stacksTo(16)));

    public static final DeferredItem<StockGuideBookItem> STOCK_GUIDE_BOOK = ITEMS.register("stock_guide_book",
            () -> new StockGuideBookItem(new Item.Properties().stacksTo(1)));

    // v1.7.0 Dungeon Financial Treasures & Relics
    public static final DeferredItem<AncientStockCertificateItem> ANCIENT_STOCK_CERTIFICATE = ITEMS.register("ancient_stock_certificate",
            () -> new AncientStockCertificateItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));

    public static final DeferredItem<DistressedJunkBondItem> DISTRESSED_JUNK_BOND = ITEMS.register("distressed_junk_bond",
            () -> new DistressedJunkBondItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<GoldenAbacusItem> GOLDEN_ABACUS = ITEMS.register("golden_abacus",
            () -> new GoldenAbacusItem(new Item.Properties().durability(45).rarity(Rarity.RARE)));

    public static final DeferredItem<InsiderPocketWatchItem> INSIDER_POCKET_WATCH = ITEMS.register("insider_pocket_watch",
            () -> new InsiderPocketWatchItem(new Item.Properties().durability(12).rarity(Rarity.RARE)));

    public static final DeferredItem<HedgingTalismanItem> HEDGING_TALISMAN = ITEMS.register("hedging_talisman",
            () -> new HedgingTalismanItem(new Item.Properties().durability(8).rarity(Rarity.RARE)));

    public static final DeferredItem<IgsSecurityContractItem> IGS_SECURITY_CONTRACT = ITEMS.register("igs_security_contract",
            () -> new IgsSecurityContractItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));

    // v1.8.0 Handheld Online CR Vending Terminal & 1-Slot Express Parcel
    public static final DeferredItem<com.leif.mcstockmarket.item.OnlineShopItem> ONLINE_SHOP_TERMINAL = ITEMS.register("online_shop_terminal",
            () -> new com.leif.mcstockmarket.item.OnlineShopItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<com.leif.mcstockmarket.item.ExpressParcelItem> EXPRESS_PARCEL = ITEMS.register("express_parcel",
            () -> new com.leif.mcstockmarket.item.ExpressParcelItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    // v1.9.0 Backpack Daily Newspaper & 4 Black Market Consumables
    public static final DeferredItem<com.leif.mcstockmarket.item.DailyNewspaperItem> DAILY_NEWSPAPER = ITEMS.register("daily_newspaper",
            () -> new com.leif.mcstockmarket.item.DailyNewspaperItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<com.leif.mcstockmarket.item.BlackMarketConsumableItem> LEAKED_EARNINGS_DRAFT = ITEMS.register("leaked_earnings_draft",
            () -> new com.leif.mcstockmarket.item.BlackMarketConsumableItem(
                    com.leif.mcstockmarket.item.BlackMarketConsumableItem.Kind.LEAKED_EARNINGS_DRAFT,
                    new Item.Properties().stacksTo(8).rarity(Rarity.RARE)));

    public static final DeferredItem<com.leif.mcstockmarket.item.BlackMarketConsumableItem> PR_AMNESTY_LETTER = ITEMS.register("pr_amnesty_letter",
            () -> new com.leif.mcstockmarket.item.BlackMarketConsumableItem(
                    com.leif.mcstockmarket.item.BlackMarketConsumableItem.Kind.PR_AMNESTY_LETTER,
                    new Item.Properties().stacksTo(8).rarity(Rarity.RARE)));

    public static final DeferredItem<com.leif.mcstockmarket.item.BlackMarketConsumableItem> EXPRESS_AIRDROP_PASS = ITEMS.register("express_airdrop_pass",
            () -> new com.leif.mcstockmarket.item.BlackMarketConsumableItem(
                    com.leif.mcstockmarket.item.BlackMarketConsumableItem.Kind.EXPRESS_AIRDROP_PASS,
                    new Item.Properties().stacksTo(8).rarity(Rarity.RARE)));

    public static final DeferredItem<com.leif.mcstockmarket.item.BlackMarketConsumableItem> SHORT_SNIPER_ORDER = ITEMS.register("short_sniper_order",
            () -> new com.leif.mcstockmarket.item.BlackMarketConsumableItem(
                    com.leif.mcstockmarket.item.BlackMarketConsumableItem.Kind.SHORT_SNIPER_ORDER,
                    new Item.Properties().stacksTo(8).rarity(Rarity.RARE)));
}
