package com.leif.mcstockmarket.registry;

import com.leif.mcstockmarket.MCStockMarket;
import com.leif.mcstockmarket.item.StockCertificateItem;
import com.leif.mcstockmarket.item.StockPhoneItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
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

    public static final DeferredItem<StockCertificateItem> STOCK_CERTIFICATE = ITEMS.register("stock_certificate",
            () -> new StockCertificateItem(new Item.Properties().stacksTo(16)));

    public static final DeferredItem<com.leif.mcstockmarket.item.StockGuideBookItem> STOCK_GUIDE_BOOK = ITEMS.register("stock_guide_book",
            () -> new com.leif.mcstockmarket.item.StockGuideBookItem(new Item.Properties().stacksTo(1)));
}
