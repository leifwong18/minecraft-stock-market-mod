package com.leif.mcstockmarket.client;

import com.leif.mcstockmarket.MCStockMarket;
import com.leif.mcstockmarket.network.TradeActionPayload;
import com.leif.mcstockmarket.registry.ModBlockEntities;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = MCStockMarket.MOD_ID, value = Dist.CLIENT)
public class ClientModEvents {
    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.STOCK_LED_BOARD.get(), StockLedBoardRenderer::new);
        event.registerBlockEntityRenderer(
                com.leif.mcstockmarket.experimental.showcase.ModShowcaseExperimental.PROFIT_CURVE_FRAME_BE.get(),
                com.leif.mcstockmarket.experimental.showcase.ProfitCurveFrameRenderer::new);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        NeoForge.EVENT_BUS.addListener(ClientModEvents::onScreenInitPost);
    }

    /**
     * Adds an unmistakable [Relic Bar] button right beside the vanilla E-key Inventory Screen
     * (and Creative Inventory Screen) so players can open their 3-Slot Financial Relic Bar
     * directly from their normal backpack with 1 click!
     */
    private static void onScreenInitPost(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> container)) return;
        if (!(container instanceof InventoryScreen) && !(container instanceof CreativeModeInventoryScreen)) return;

        int bx = container.getGuiLeft() + container.getXSize() + 4;
        int by = container.getGuiTop() + 4;
        if (bx + 58 > container.width - 4) {
            bx = Math.max(4, container.getGuiLeft() - 60);
        }
        Button relicBtn = Button.builder(
                Component.translatable("gui.mc_stock_market.btn_relic_bar_inv"),
                b -> PacketDistributor.sendToServer(new TradeActionPayload("OPEN_RELIC_BAR", "", 0, 0.0, 0))
        ).bounds(bx, by, 58, 20).build();
        event.addListener(relicBtn);
    }
}
