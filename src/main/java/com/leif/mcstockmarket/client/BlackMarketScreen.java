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
 * v1.9.1 Black Market Wandering Trader independent GUI (100% razor-sharp, ZERO Gaussian blur!):
 * Dark obsidian-purple underground Wall Street UI paying directly in CR!
 */
public class BlackMarketScreen extends Screen {
    private static final int W = 342;
    private static final int H = 228;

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
            int rowY = y0 + 44 + i * 32;
            final int slot = o.slot();
            Button buyBtn = Button.builder(
                    Component.translatable(o.remaining() > 0 ? "gui.mc_stock_market.bm.buy" : "gui.mc_stock_market.vending.sold_out_btn"),
                    b -> PacketDistributor.sendToServer(new TradeActionPayload("BM_BUY", String.valueOf(entityId), slot, 0.0, 0))
            ).bounds(x0 + W - 70, rowY + 6, 58, 18).build();
            buyBtn.active = o.remaining() > 0 && ClientMarketData.balance() + 1e-6 >= o.price();
            addRenderableWidget(buyBtn);
        }

        addRenderableWidget(Button.builder(
                Component.translatable("gui.mc_stock_market.close"),
                b -> this.onClose()
        ).bounds(x0 + W - 64, y0 + H - 22, 52, 16).build());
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
        // Zero Gaussian blur: crisp dark obsidian-purple panel!
        g.fill(0, 0, this.width, this.height, 0xB0090610);
        int x0 = (this.width - W) / 2;
        int y0 = (this.height - H) / 2;

        g.fill(x0 - 2, y0 - 2, x0 + W + 2, y0 + H + 2, 0xFF140D22);
        g.fill(x0, y0, x0 + W, y0 + H, 0xFF1C132D);
        g.fill(x0, y0, x0 + W, y0 + 24, 0xFF120B1F);
        g.fill(x0, y0 + 24, x0 + W, y0 + 25, 0xFFA855F7);

        List<ClientMarketData.BmOfferEntry> offers = ClientMarketData.bmOffers();
        for (int i = 0; i < Math.min(5, offers.size()); i++) {
            ClientMarketData.BmOfferEntry o = offers.get(i);
            int rowY = y0 + 44 + i * 32;
            g.fill(x0 + 10, rowY, x0 + W - 10, rowY + 29, o.remaining() > 0 ? 0xFF281C3E : 0xFF1A1525);
            g.renderOutline(x0 + 10, rowY, W - 20, 29, o.remaining() > 0 ? 0xFF7E22CE : 0xFF3B2D54);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        int x0 = (this.width - W) / 2;
        int y0 = (this.height - H) / 2;

        g.drawString(this.font, Component.translatable("gui.mc_stock_market.bm.title"),
                x0 + 12, y0 + 8, 0xFFE9D5FF, true);
        String bal = String.format("CR: %.2f", ClientMarketData.balance());
        g.drawString(this.font, bal, x0 + W - this.font.width(bal) - 12, y0 + 8, 0xFFFACC15, true);

        g.drawString(this.font, Component.translatable("gui.mc_stock_market.bm.subtitle"),
                x0 + 12, y0 + 29, 0xFFC084FC, false);

        List<ClientMarketData.BmOfferEntry> offers = ClientMarketData.bmOffers();
        for (int i = 0; i < Math.min(5, offers.size()); i++) {
            ClientMarketData.BmOfferEntry o = offers.get(i);
            int rowY = y0 + 44 + i * 32;

            ResourceLocation rl = ResourceLocation.tryParse(o.itemId());
            Item item = rl != null ? BuiltInRegistries.ITEM.get(rl) : Items.PAPER;
            g.renderItem(new ItemStack(item), x0 + 15, rowY + 6);

            g.drawString(this.font, Component.translatable(o.nameKey()),
                    x0 + 36, rowY + 4, o.remaining() > 0 ? 0xFFF5D0FE : 0xFF6B7280, true);
            String desc = this.font.plainSubstrByWidth(Component.translatable(o.descKey()).getString(), 170);
            g.drawString(this.font, desc, x0 + 36, rowY + 16, 0xFFA78BFA, false);

            String priceTxt = String.format("%.1f CR (%d/%d)", o.price(), o.remaining(), o.maxStock());
            g.drawString(this.font, priceTxt, x0 + W - 74 - this.font.width(priceTxt), rowY + 10,
                    o.remaining() > 0 ? 0xFFFACC15 : 0xFF6B7280, false);
        }

        ClientMarketData.GuiFeedback fb = ClientMarketData.activeFeedback();
        if (fb != null) {
            g.drawString(this.font, fb.message(), x0 + 12, y0 + H - 18,
                    fb.success() ? 0xFF4ADE80 : 0xFFF87171, false);
        }
    }
}
