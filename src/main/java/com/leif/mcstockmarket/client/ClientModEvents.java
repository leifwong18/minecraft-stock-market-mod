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
    private static AbstractContainerScreen<?> trackedScreen;
    private static Button trackedRelicBtn;

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.STOCK_LED_BOARD.get(), StockLedBoardRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.PROFIT_CURVE_FRAME.get(), ProfitCurveFrameRenderer::new);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        NeoForge.EVENT_BUS.addListener(ClientModEvents::onScreenInitPost);
        NeoForge.EVENT_BUS.addListener(ClientModEvents::onScreenRenderPre);
    }

    /**
     * Places a compact [Relic] button inside the empty space right next to the vanilla
     * Recipe Book toggle (below the 2x2 crafting output slot) on Survival Inventory,
     * and dynamically tracks getGuiLeft() whenever the Recipe Book opens or closes.
     */
    private static void onScreenInitPost(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> container)) return;
        if (!(container instanceof InventoryScreen) && !(container instanceof CreativeModeInventoryScreen)) return;

        int bx;
        int by;
        int bw;
        int bh;
        if (container instanceof InventoryScreen) {
            bx = container.getGuiLeft() + 128;
            by = container.getGuiTop() + 61;
            bw = 42;
            bh = 18;
        } else {
            bx = container.getGuiLeft() + container.getXSize() + 4;
            by = container.getGuiTop() + 4;
            bw = 48;
            bh = 18;
            if (bx + bw > container.width - 4) {
                bx = Math.max(4, container.getGuiLeft() - bw - 4);
            }
        }
        Button relicBtn = Button.builder(
                Component.translatable("gui.mc_stock_market.btn_relic_bar_inv"),
                b -> PacketDistributor.sendToServer(new TradeActionPayload("OPEN_RELIC_BAR", "", 0, 0.0, 0))
        ).bounds(bx, by, bw, bh).build();
        event.addListener(relicBtn);
        trackedScreen = container;
        trackedRelicBtn = relicBtn;
    }

    private static void onScreenRenderPre(ScreenEvent.Render.Pre event) {
        if (trackedRelicBtn != null && event.getScreen() == trackedScreen && trackedScreen instanceof InventoryScreen inv) {
            int targetX = inv.getGuiLeft() + 128;
            int targetY = inv.getGuiTop() + 61;
            if (trackedRelicBtn.getX() != targetX || trackedRelicBtn.getY() != targetY) {
                trackedRelicBtn.setPosition(targetX, targetY);
            }
        }
    }
}
