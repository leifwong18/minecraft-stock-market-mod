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
 * v1.9.1 Dedicated 3-Slot Financial Relic Bar Screen (100% razor-sharp, ZERO Gaussian blur!):
 * Accessible right from the vanilla E-key Inventory Screen ([Relics] button), top mode tab [Relics],
 * /stock relics, or Shift+Right-Click on any Financial Relic!
 * Players can click either the recessed gold slot OR the [Equip]/[Unequip] button.
 */
public class RelicBarScreen extends Screen {
    private static final int W = 324;
    private static final int H = 212;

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
            int rowY = y0 + 46 + s * 46;
            boolean equipped = ClientMarketData.relicSlotEquipped(slot);
            boolean inInv = ClientMarketData.relicSlotInInventory(slot);

            if (equipped) {
                addRenderableWidget(Button.builder(
                        Component.translatable("gui.mc_stock_market.relic_bar.unequip"),
                        b -> PacketDistributor.sendToServer(new TradeActionPayload("RELIC_UNEQUIP", String.valueOf(slot), 0, 0.0, 0))
                ).bounds(x0 + W - 78, rowY + 11, 66, 18).build());
            } else {
                Button eqBtn = Button.builder(
                        Component.translatable("gui.mc_stock_market.relic_bar.equip"),
                        b -> PacketDistributor.sendToServer(new TradeActionPayload("RELIC_EQUIP", String.valueOf(slot), 0, 0.0, 0))
                ).bounds(x0 + W - 78, rowY + 11, 66, 18).build();
                eqBtn.active = inInv;
                addRenderableWidget(eqBtn);
            }
        }

        addRenderableWidget(Button.builder(
                Component.translatable("gui.mc_stock_market.back_exchange"),
                b -> {
                    if (this.minecraft != null) this.minecraft.setScreen(new StockMarketScreen(0));
                }
        ).bounds(x0 + 12, y0 + H - 24, 96, 16).build());

        addRenderableWidget(Button.builder(
                Component.translatable("gui.mc_stock_market.close"),
                b -> this.onClose()
        ).bounds(x0 + W - 64, y0 + H - 24, 52, 16).build());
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
        // Clicking directly on any of the 3 recessed relic slot squares equips/unequips immediately!
        for (int s = 0; s < 3; s++) {
            int rowY = y0 + 46 + s * 46;
            if (mouseX >= x0 + 14 && mouseX <= x0 + 42 && mouseY >= rowY + 6 && mouseY <= rowY + 34) {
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
        // Zero Gaussian blur: crisp dark backdrop + classic MC-styled stone panel!
        g.fill(0, 0, this.width, this.height, 0xB0090D14);
        int x0 = (this.width - W) / 2;
        int y0 = (this.height - H) / 2;

        StockMarketScreen.drawMcWindow(g, x0, y0, W, H);
        StockMarketScreen.drawMcRecessed(g, x0 + 6, y0 + 6, W - 12, 22, 0xFF1A1F2B);

        for (int s = 0; s < 3; s++) {
            int rowY = y0 + 46 + s * 46;
            boolean equipped = ClientMarketData.relicSlotEquipped(s);
            boolean inInv = ClientMarketData.relicSlotInInventory(s);
            int bg = equipped ? 0xFF1E322A : (inInv ? 0xFF232C3D : 0xFF262B36);
            int border = equipped ? 0xFF34D399 : (inInv ? 0xFF60A5FA : 0xFF555E70);
            g.fill(x0 + 10, rowY, x0 + W - 10, rowY + 40, bg);
            g.renderOutline(x0 + 10, rowY, W - 20, 40, border);

            // Clickable recessed MC item slot square
            boolean slotHover = mouseX >= x0 + 14 && mouseX <= x0 + 42 && mouseY >= rowY + 6 && mouseY <= rowY + 34;
            g.fill(x0 + 16, rowY + 8, x0 + 40, rowY + 32, slotHover ? 0xFF242D40 : 0xFF121620);
            g.renderOutline(x0 + 16, rowY + 8, 24, 24, equipped ? 0xFFFACC15 : (slotHover ? 0xFF93C5FD : 0xFF64748B));
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Call super.render FIRST so zero-blur background & buttons render underneath crisp foreground text/items!
        super.render(g, mouseX, mouseY, partialTick);

        int x0 = (this.width - W) / 2;
        int y0 = (this.height - H) / 2;

        g.drawString(this.font, Component.translatable("gui.mc_stock_market.relic_bar.title"),
                x0 + 12, y0 + 13, 0xFFFDE047, true);
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.relic_bar.subtitle"),
                x0 + 12, y0 + 33, 0xFF333333, false);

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
            int rowY = y0 + 46 + s * 46;
            boolean equipped = ClientMarketData.relicSlotEquipped(s);
            boolean inInv = ClientMarketData.relicSlotInInventory(s);
            int curDur = ClientMarketData.relicSlotDurability(s);
            int maxDur = ClientMarketData.relicSlotMaxDurability(s);

            g.renderItem(icons[s], x0 + 20, rowY + 12);

            g.drawString(this.font, Component.translatable(nameKeys[s]),
                    x0 + 46, rowY + 6, equipped ? 0xFFFDE047 : 0xFFE2E8F0, true);
            String desc = this.font.plainSubstrByWidth(Component.translatable(descKeys[s]).getString(), W - 132);
            g.drawString(this.font, desc, x0 + 46, rowY + 17, 0xFFCBD5E1, false);

            if (equipped && maxDur > 0) {
                g.drawString(this.font,
                        Component.translatable("gui.mc_stock_market.relic_bar.status_equipped", curDur, maxDur),
                        x0 + 46, rowY + 28, 0xFF4ADE80, false);
            } else if (inInv) {
                g.drawString(this.font,
                        Component.translatable("gui.mc_stock_market.relic_bar.status_backpack"),
                        x0 + 46, rowY + 28, 0xFF60A5FA, false);
            } else {
                g.drawString(this.font,
                        Component.translatable("gui.mc_stock_market.relic_bar.status_empty"),
                        x0 + 46, rowY + 28, 0xFF94A3B8, false);
            }
        }
    }
}
