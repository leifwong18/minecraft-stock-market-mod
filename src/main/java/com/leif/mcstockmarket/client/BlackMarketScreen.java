package com.leif.mcstockmarket.client;

import com.leif.mcstockmarket.network.TradeActionPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Black Market Wandering Trader GUI (MC Stone 3D UI, zero blur).
 */
public class BlackMarketScreen extends Screen {
    private static final int W = 348;
    private static final int H = 222;

    public BlackMarketScreen() {
        super(Component.translatable("gui.mc_stock_market.bm.title"));
    }

    @Override
    protected void init() {
        super.init();
        int x0 = (this.width - W) / 2;
        int y0 = (this.height - H) / 2;

        int entityId = ClientMarketData.bmEntityId();
        List<ClientMarketData.BmOfferEntry> offers = ClientMarketData.bmOffers();
        for (int i = 0; i < Math.min(5, offers.size()); i++) {
            ClientMarketData.BmOfferEntry o = offers.get(i);
            int rowY = y0 + 36 + i * 31;
            final int slot = o.slot();
            Button buyBtn = Button.builder(
                    Component.translatable(o.remaining() > 0 ? "gui.mc_stock_market.bm.buy" : "gui.mc_stock_market.vending.sold_out_btn"),
                    b -> PacketDistributor.sendToServer(new TradeActionPayload("BM_BUY", String.valueOf(entityId), slot, 0.0, 0))
            ).bounds(x0 + W - 70, rowY + 6, 56, 17).build();
            buyBtn.active = o.remaining() > 0 && ClientMarketData.balance() + 1e-6 >= o.price();
            addRenderableWidget(buyBtn);
        }

        addRenderableWidget(Button.builder(
                Component.translatable("gui.mc_stock_market.close"),
                b -> this.onClose()
        ).bounds(x0 + W - 66, y0 + H - 23, 56, 16).build());
    }

    public void refreshFromSync() {
        this.rebuildWidgets();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.minecraft != null && this.minecraft.options.keyInventory.matches(keyCode, scanCode)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, 0xA0000000);
        int x0 = (this.width - W) / 2;
        int y0 = (this.height - H) / 2;

        StockMarketScreen.drawMcWindow(g, x0, y0, W, H);
        StockMarketScreen.drawMcRecessed(g, x0 + 6, y0 + 6, W - 12, 22, StockMarketScreen.CRT_BAR);
        StockMarketScreen.drawMcRecessed(g, x0 + 6, y0 + 32, W - 12, 162, StockMarketScreen.MC_BG_INNER);

        List<ClientMarketData.BmOfferEntry> offers = ClientMarketData.bmOffers();
        for (int i = 0; i < Math.min(5, offers.size()); i++) {
            ClientMarketData.BmOfferEntry o = offers.get(i);
            int rowY = y0 + 36 + i * 31;
            int cardBg = o.remaining() > 0 ? StockMarketScreen.CRT_BAR : 0xFF14181F;
            StockMarketScreen.drawMcRecessed(g, x0 + 10, rowY, W - 20, 29, cardBg);
            StockMarketScreen.drawMcSlot(g, x0 + 14, rowY + 5);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        int x0 = (this.width - W) / 2;
        int y0 = (this.height - H) / 2;

        g.renderItem(new ItemStack(Items.ENDER_EYE), x0 + 9, y0 + 9);
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.bm.title"),
                x0 + 28, y0 + 13, StockMarketScreen.GOLD, true);
        String bal = String.format("CR: %.2f", ClientMarketData.balance());
        g.drawString(this.font, bal, x0 + W - this.font.width(bal) - 12, y0 + 13, StockMarketScreen.TEXT_LIGHT, true);

        ItemStack hovered = ItemStack.EMPTY;
        List<ClientMarketData.BmOfferEntry> offers = ClientMarketData.bmOffers();
        for (int i = 0; i < Math.min(5, offers.size()); i++) {
            ClientMarketData.BmOfferEntry o = offers.get(i);
            int rowY = y0 + 36 + i * 31;

            ResourceLocation rl = ResourceLocation.tryParse(o.itemId());
            Item item = rl != null ? BuiltInRegistries.ITEM.get(rl) : Items.PAPER;
            ItemStack icon = new ItemStack(item);
            g.renderItem(icon, x0 + 15, rowY + 6);
            if (mouseX >= x0 + 14 && mouseX <= x0 + 32 && mouseY >= rowY + 5 && mouseY <= rowY + 23) {
                hovered = icon;
            }

            g.drawString(this.font, Component.translatable(o.nameKey()),
                    x0 + 36, rowY + 4, o.remaining() > 0 ? StockMarketScreen.TEXT_LIGHT : StockMarketScreen.TEXT_MUTED, true);
            String desc = this.font.plainSubstrByWidth(Component.translatable(o.descKey()).getString(), 155);
            g.drawString(this.font, desc, x0 + 36, rowY + 15, StockMarketScreen.TEXT_MUTED, true);

            String priceTxt = String.format("%.1f CR (%d/%d)", o.price(), o.remaining(), o.maxStock());
            g.drawString(this.font, priceTxt, x0 + W - 75 - this.font.width(priceTxt), rowY + 10,
                    o.remaining() > 0 ? StockMarketScreen.GOLD : StockMarketScreen.TEXT_MUTED, true);
        }

        StockMarketScreen.renderFeedbackBanner(g, this.font, x0, y0, W);
        if (!hovered.isEmpty()) {
            g.renderTooltip(this.font, hovered, mouseX, mouseY);
        }
    }
}
