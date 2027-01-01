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
 * v1.9.0 Dedicated 3-Slot Financial Relic Bar Screen:
 * Allows players to equip/unequip Golden Abacus, Insider Pocket Watch, and Hedging Talisman
 * into dedicated persistent slots (never occupying mainhand, offhand, or normal backpack slots!).
 * Also displays passive backpack activation status when a relic is kept anywhere in normal inventory.
 */
public class RelicBarScreen extends Screen {
    private static final int W = 310;
    private static final int H = 204;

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
            int rowY = y0 + 44 + s * 46;
            boolean equipped = ClientMarketData.relicSlotEquipped(slot);
            boolean inInv = ClientMarketData.relicSlotInInventory(slot);

            if (equipped) {
                addRenderableWidget(Button.builder(
                        Component.translatable("gui.mc_stock_market.relic_bar.unequip"),
                        b -> PacketDistributor.sendToServer(new TradeActionPayload("RELIC_UNEQUIP", String.valueOf(slot), 0, 0.0, 0))
                ).bounds(x0 + W - 76, rowY + 11, 64, 18).build());
            } else {
                Button eqBtn = Button.builder(
                        Component.translatable("gui.mc_stock_market.relic_bar.equip"),
                        b -> PacketDistributor.sendToServer(new TradeActionPayload("RELIC_EQUIP", String.valueOf(slot), 0, 0.0, 0))
                ).bounds(x0 + W - 76, rowY + 11, 64, 18).build();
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
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);
        int x0 = (this.width - W) / 2;
        int y0 = (this.height - H) / 2;

        // Crisp Minecraft stone-slab window frame
        g.fill(x0 - 2, y0 - 2, x0 + W + 2, y0 + H + 2, 0xFF1F2430);
        g.fill(x0, y0, x0 + W, y0 + H, 0xFF2B3140);
        g.fill(x0, y0, x0 + W, y0 + 24, 0xFF1A1F2B);
        g.fill(x0, y0 + 24, x0 + W, y0 + 25, 0xFFD4AF37);

        g.drawString(this.font, Component.translatable("gui.mc_stock_market.relic_bar.title"),
                x0 + 12, y0 + 8, 0xFFFDE047, true);
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.relic_bar.subtitle"),
                x0 + 12, y0 + 29, 0xFFCBD5E1, false);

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
            int rowY = y0 + 44 + s * 46;
            boolean equipped = ClientMarketData.relicSlotEquipped(s);
            boolean inInv = ClientMarketData.relicSlotInInventory(s);
            int curDur = ClientMarketData.relicSlotDurability(s);
            int maxDur = ClientMarketData.relicSlotMaxDurability(s);

            int bg = equipped ? 0xFF1E322A : (inInv ? 0xFF232C3D : 0xFF202531);
            int border = equipped ? 0xFF34D399 : (inInv ? 0xFF60A5FA : 0xFF475569);
            g.fill(x0 + 10, rowY, x0 + W - 10, rowY + 40, bg);
            g.renderOutline(x0 + 10, rowY, W - 20, 40, border);

            // Recessed MC item slot square
            g.fill(x0 + 16, rowY + 8, x0 + 40, rowY + 32, 0xFF121620);
            g.renderOutline(x0 + 16, rowY + 8, 24, 24, equipped ? 0xFFFACC15 : 0xFF64748B);
            g.renderItem(icons[s], x0 + 20, rowY + 12);

            g.drawString(this.font, Component.translatable(nameKeys[s]),
                    x0 + 46, rowY + 6, equipped ? 0xFFFDE047 : 0xFFE2E8F0, true);
            g.drawString(this.font, Component.translatable(descKeys[s]),
                    x0 + 46, rowY + 17, 0xFF94A3B8, false);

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
                        x0 + 46, rowY + 28, 0xFF64748B, false);
            }
        }

        super.render(g, mouseX, mouseY, partialTick);
    }
}
