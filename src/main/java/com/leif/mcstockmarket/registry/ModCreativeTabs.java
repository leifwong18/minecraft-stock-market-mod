package com.leif.mcstockmarket.registry;

import com.leif.mcstockmarket.MCStockMarket;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MCStockMarket.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> STOCK_MARKET_TAB =
            TABS.register("stock_market", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.mc_stock_market"))
                    .icon(() -> new ItemStack(ModItems.STOCK_PHONE.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.STOCK_PHONE.get());
                        output.accept(ModItems.STOCK_TERMINAL.get());
                        output.accept(ModItems.STOCK_LED_BOARD.get());
                        output.accept(ModItems.STOCK_CERTIFICATE.get());
                        output.accept(ModItems.STOCK_GUIDE_BOOK.get());
                    })
                    .build());
}
