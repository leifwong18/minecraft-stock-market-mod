package com.leif.mcstockmarket.client;

import com.leif.mcstockmarket.network.TradeActionPayload;
import com.leif.mcstockmarket.registry.ModItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 3-Slot Financial Relic Bar Screen (MC Stone 3D UI, zero blur).
 * Accessible from the Inventory [Relics] button, /stock relics, or Shift+Right-Click on any relic.
 */
public class RelicBarScreen extends Screen {
    private static final int W = 324;
    private static final int H = 198;

    public RelicBarScreen() {
        super(Component.translatable("gui.mc_stock_market.relic_bar.title"));
    }

    @Override
    protected void init() {
        super.init();
        int x0 = (this.width - W) / 2;
        int y0 = (this.height - H) / 2;

        for (int s = 0; s < 3; s++) {
            final int slot = s;
            int rowY = y0 + 36 + s * 44;
            boolean equipped = ClientMarketData.relicSlotEquipped(slot);
            boolean inInv = ClientMarketData.relicSlotInInventory(slot);

            if (equipped) {
                addRenderableWidget(Button.builder(
                        Component.translatable("gui.mc_stock_market.relic_bar.unequip"),
                        b -> PacketDistributor.sendToServer(new TradeActionPayload("RELIC_UNEQUIP", String.valueOf(slot), 0, 0.0, 0))
                ).bounds(x0 + W - 78, rowY + 11, 64, 18).build());
            } else {
                Button eqBtn = Button.builder(
                        Component.translatable("gui.mc_stock_market.relic_bar.equip"),
                        b -> PacketDistributor.sendToServer(new TradeActionPayload("RELIC_EQUIP", String.valueOf(slot), 0, 0.0, 0))
                ).bounds(x0 + W - 78, rowY + 11, 64, 18).build();
                eqBtn.active = inInv;
                addRenderableWidget(eqBtn);
            }
        }

        addRenderableWidget(Button.builder(
                Component.translatable("gui.mc_stock_market.close"),
                b -> this.onClose()
        ).bounds(x0 + W - 66, y0 + H - 24, 56, 16).build());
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
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x0 = (this.width - W) / 2;
        int y0 = (this.height - H) / 2;
        for (int s = 0; s < 3; s++) {
            int rowY = y0 + 36 + s * 44;
            int slotX = x0 + 16;
            int slotY = rowY + 11;
            if (mouseX >= slotX && mouseX <= slotX + 18 && mouseY >= slotY && mouseY <= slotY + 18) {
                boolean equipped = ClientMarketData.relicSlotEquipped(s);
                boolean inInv = ClientMarketData.relicSlotInInventory(s);
                if (equipped) {
                    StockMarketScreen.playClickSound();
                    PacketDistributor.sendToServer(new TradeActionPayload("RELIC_UNEQUIP", String.valueOf(s), 0, 0.0, 0));
                    return true;
                } else if (inInv) {
                    StockMarketScreen.playClickSound();
                    PacketDistributor.sendToServer(new TradeActionPayload("RELIC_EQUIP", String.valueOf(s), 0, 0.0, 0));
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, 0xA0000000);
        int x0 = (this.width - W) / 2;
        int y0 = (this.height - H) / 2;

        StockMarketScreen.drawMcWindow(g, x0, y0, W, H);
        StockMarketScreen.drawMcRecessed(g, x0 + 6, y0 + 6, W - 12, 22, StockMarketScreen.CRT_BAR);
        StockMarketScreen.drawMcRecessed(g, x0 + 6, y0 + 32, W - 12, 138, StockMarketScreen.MC_BG_INNER);

        for (int s = 0; s < 3; s++) {
            int rowY = y0 + 36 + s * 44;
            boolean equipped = ClientMarketData.relicSlotEquipped(s);
            int cardBg = equipped ? 0xFF1D3326 : StockMarketScreen.CRT_BAR;
            StockMarketScreen.drawMcRecessed(g, x0 + 10, rowY, W - 20, 40, cardBg);
            StockMarketScreen.drawMcSlot(g, x0 + 16, rowY + 11);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        int x0 = (this.width - W) / 2;
        int y0 = (this.height - H) / 2;

        g.renderItem(new ItemStack(ModItems.GOLDEN_ABACUS.get()), x0 + 9, y0 + 9);
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.relic_bar.title"),
                x0 + 28, y0 + 13, StockMarketScreen.GOLD, true);

        ItemStack[] icons = new ItemStack[]{
                new ItemStack(ModItems.GOLDEN_ABACUS.get()),
                new ItemStack(ModItems.INSIDER_POCKET_WATCH.get()),
                new ItemStack(ModItems.HEDGING_TALISMAN.get())
        };
        String[] nameKeys = new String[]{
                "item.mc_stock_market.golden_abacus",
                "item.mc_stock_market.insider_pocket_watch",
                "item.mc_stock_market.hedging_talisman"
        };
        String[] descKeys = new String[]{
                "tooltip.mc_stock_market.golden_abacus.effect",
                "tooltip.mc_stock_market.insider_watch.effect",
                "tooltip.mc_stock_market.hedging_talisman.effect"
        };

        for (int s = 0; s < 3; s++) {
            int rowY = y0 + 36 + s * 44;
            boolean equipped = ClientMarketData.relicSlotEquipped(s);
            boolean inInv = ClientMarketData.relicSlotInInventory(s);
            int curDur = ClientMarketData.relicSlotDurability(s);
            int maxDur = ClientMarketData.relicSlotMaxDurability(s);

            g.renderItem(icons[s], x0 + 17, rowY + 12);

            g.drawString(this.font, Component.translatable(nameKeys[s]),
                    x0 + 40, rowY + 5, equipped ? StockMarketScreen.GOLD : StockMarketScreen.TEXT_LIGHT, true);
            String desc = this.font.plainSubstrByWidth(Component.translatable(descKeys[s]).getString(), W - 126);
            g.drawString(this.font, desc, x0 + 40, rowY + 16, StockMarketScreen.TEXT_MUTED, true);

            if (equipped && maxDur > 0) {
                g.drawString(this.font,
                        Component.translatable("gui.mc_stock_market.relic_bar.status_equipped", curDur, maxDur),
                        x0 + 40, rowY + 27, StockMarketScreen.LIVE_GREEN_BRIGHT, true);
            } else if (inInv) {
                g.drawString(this.font,
                        Component.translatable("gui.mc_stock_market.relic_bar.status_backpack"),
                        x0 + 40, rowY + 27, 0xFF7DD3FC, true);
            } else {
                g.drawString(this.font,
                        Component.translatable("gui.mc_stock_market.relic_bar.status_empty"),
                        x0 + 40, rowY + 27, StockMarketScreen.TEXT_MUTED, true);
            }
        }

        StockMarketScreen.renderFeedbackBanner(g, this.font, x0, y0, W);
    }
}
