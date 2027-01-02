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
                        output.accept(ModItems.STOCK_REDSTONE_SENSOR.get());
                        output.accept(ModItems.CR_VENDING_MACHINE.get());
                        output.accept(ModItems.ONLINE_SHOP_TERMINAL.get());
                        output.accept(ModItems.STOCK_CERTIFICATE.get());
                        output.accept(ModItems.STOCK_GUIDE_BOOK.get());
                        output.accept(ModItems.ANCIENT_STOCK_CERTIFICATE.get());
                        output.accept(com.leif.mcstockmarket.item.AncientStockCertificateItem.create(1));
                        output.accept(ModItems.DISTRESSED_JUNK_BOND.get());
                        output.accept(ModItems.GOLDEN_ABACUS.get());
                        output.accept(ModItems.INSIDER_POCKET_WATCH.get());
                        output.accept(ModItems.HEDGING_TALISMAN.get());
                        output.accept(ModItems.IGS_SECURITY_CONTRACT.get());
                        output.accept(ModItems.DAILY_NEWSPAPER.get());
                        output.accept(ModItems.LEAKED_EARNINGS_DRAFT.get());
                        output.accept(ModItems.PR_AMNESTY_LETTER.get());
                        output.accept(ModItems.EXPRESS_AIRDROP_PASS.get());
                        output.accept(ModItems.SHORT_SNIPER_ORDER.get());
                        if (com.leif.mcstockmarket.experimental.showcase.ModShowcaseExperimental.isEnabled()) {
                            output.accept(com.leif.mcstockmarket.experimental.showcase.ModShowcaseExperimental.WALL_STREET_BULL_STATUE_ITEM.get());
                            output.accept(com.leif.mcstockmarket.experimental.showcase.ModShowcaseExperimental.PROFIT_CURVE_FRAME_ITEM.get());
                        }
                    })
                    .build());
}
