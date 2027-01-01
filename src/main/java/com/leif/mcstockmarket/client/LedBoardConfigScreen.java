package com.leif.mcstockmarket.client;

import com.leif.mcstockmarket.block.StockLedBoardBlockEntity;
import com.leif.mcstockmarket.network.LedBoardUpdatePayload;
import com.leif.mcstockmarket.registry.ModItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Independent Wall LED Board Control Screen (v1.7.1).
 * Opened directly via plain Right-Click on any Wall LED Board — no more Shift-cycling!
 * Lets players visually pick Display Mode, Target Stock/FX/Breaker, Redstone Alert Mode,
 * and Custom Price Threshold, syncing seamlessly across the entire connected 2D LED wall.
 */
public class LedBoardConfigScreen extends Screen {
    private static final int MC_INK = StockMarketScreen.MC_INK;
    private static final int CRT_BAR = StockMarketScreen.CRT_BAR;
    private static final int TEXT_LIGHT = StockMarketScreen.TEXT_LIGHT;
    private static final int TEXT_MUTED = StockMarketScreen.TEXT_MUTED;
    private static final int GOLD = StockMarketScreen.GOLD;
    private static final int LIVE_GREEN = StockMarketScreen.LIVE_GREEN_BRIGHT;
    private static final int ACCENT_CYAN = 0xFF38BDF8;

    private final BlockPos boardPos;
    private int selectedMode;
    private String selectedTarget;
    private int selectedAlert;
    private double thresholdValue;
    private final double currentPrice;
    private boolean autoThreshold = false;

    private int winX, winY, winW, winH;
    private EditBox thresholdBox;

    public LedBoardConfigScreen(BlockPos boardPos, int displayMode, String target,
                                int alertMode, double threshold, double currentPrice) {
        super(Component.translatable("gui.mc_stock_market.led.title"));
        this.boardPos = boardPos;
        this.selectedMode = Math.floorMod(displayMode, 3);
        this.selectedTarget = StockLedBoardBlockEntity.MONITOR_TARGETS.contains(target) ? target : "DSM";
        this.selectedAlert = Math.floorMod(alertMode, 4);
        this.thresholdValue = threshold > 0.0 ? threshold : Math.max(5.0, currentPrice);
        this.currentPrice = currentPrice > 0.0 ? currentPrice : 100.0;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        super.init();
        winW = Math.min(this.width - 16, 392);
        winH = Math.min(this.height - 16, 250);
        winX = (this.width - winW) / 2;
        winY = (this.height - winH) / 2;

        rebuildControls();
    }

    private void rebuildControls() {
        String existingInput = thresholdBox != null ? thresholdBox.getValue() : String.format("%.2f", thresholdValue);
        this.clearWidgets();

        int innerX = winX + 10;
        int innerW = winW - 20;

        // 1. Display Mode selector (3 buttons)
        int modeY = winY + 42;
        int modeBtnW = (innerW - 8) / 3;
        for (int m = 0; m < 3; m++) {
            final int modeIdx = m;
            String baseLabel = Component.translatable("led.mc_stock_market.mode." + m).getString();
            Component btnTxt = (selectedMode == m)
                    ? Component.literal("▶ " + baseLabel)
                    : Component.literal(baseLabel);
            addRenderableWidget(Button.builder(btnTxt, b -> {
                this.selectedMode = modeIdx;
                rebuildControls();
            }).bounds(innerX + m * (modeBtnW + 4), modeY, modeBtnW, 18).build());
        }

        // 2. Target selector (Row 1: 7 stocks, Row 2: 3 FX pairs + BREAKER)
        List<String> targets = StockLedBoardBlockEntity.MONITOR_TARGETS;
        int row1Y = winY + 80;
        int stockCount = 7;
        int stockBtnW = (innerW - (stockCount - 1) * 3) / stockCount;
        for (int i = 0; i < stockCount; i++) {
            final String code = targets.get(i);
            boolean active = code.equals(selectedTarget);
            Component lbl = active ? Component.literal("★" + code) : Component.literal(code);
            addRenderableWidget(Button.builder(lbl, b -> {
                this.selectedTarget = code;
                this.autoThreshold = true;
                rebuildControls();
            }).bounds(innerX + i * (stockBtnW + 3), row1Y, stockBtnW, 18).build());
        }

        int row2Y = row1Y + 21;
        int fxCount = targets.size() - stockCount;
        int fxBtnW = (innerW - (fxCount - 1) * 4) / fxCount;
        for (int i = 0; i < fxCount; i++) {
            final String code = targets.get(stockCount + i);
            boolean active = code.equals(selectedTarget);
            String labelStr = "BREAKER".equals(code)
                    ? Component.translatable("gui.mc_stock_market.led.target_breaker").getString()
                    : code;
            Component lbl = active ? Component.literal("★ " + labelStr) : Component.literal(labelStr);
            addRenderableWidget(Button.builder(lbl, b -> {
                this.selectedTarget = code;
                this.autoThreshold = true;
                rebuildControls();
            }).bounds(innerX + i * (fxBtnW + 4), row2Y, fxBtnW, 18).build());
        }

        // 3. Redstone Alert Mode (4 buttons)
        int alertY = winY + 139;
        int alertBtnW = (innerW - 12) / 4;
        for (int a = 0; a < 4; a++) {
            final int alertIdx = a;
            String baseLabel = Component.translatable("gui.mc_stock_market.led.alert." + a).getString();
            Component lbl = (selectedAlert == a)
                    ? Component.literal("▶ " + baseLabel)
                    : Component.literal(baseLabel);
            addRenderableWidget(Button.builder(lbl, b -> {
                this.selectedAlert = alertIdx;
                this.autoThreshold = true;
                rebuildControls();
            }).bounds(innerX + a * (alertBtnW + 4), alertY, alertBtnW, 18).build());
        }

        // 4. Threshold EditBox + Auto button
        int threshY = winY + 178;
        int boxX = innerX + 96;
        int boxW = 112;
        thresholdBox = new EditBox(this.font, boxX, threshY, boxW, 18,
                Component.translatable("gui.mc_stock_market.led.threshold_label"));
        thresholdBox.setMaxLength(12);
        thresholdBox.setValue(existingInput);
        thresholdBox.setResponder(s -> this.autoThreshold = false);
        thresholdBox.setEditable(selectedAlert == 1 || selectedAlert == 2);
        addRenderableWidget(thresholdBox);

        Button autoBtn = Button.builder(Component.translatable("gui.mc_stock_market.led.auto_btn"), b -> {
            this.autoThreshold = true;
            double suggested = selectedAlert == 1 ? currentPrice * 0.90
                    : (selectedAlert == 2 ? currentPrice * 1.10 : currentPrice);
            thresholdBox.setValue(String.format("%.2f", suggested));
            this.autoThreshold = true;
        }).bounds(boxX + boxW + 6, threshY, 82, 18).build();
        autoBtn.active = (selectedAlert == 1 || selectedAlert == 2);
        addRenderableWidget(autoBtn);

        // 5. Bottom Apply / Cancel buttons
        int bottomY = winY + winH - 27;
        int applyW = 176;
        int cancelW = 84;
        addRenderableWidget(Button.builder(Component.translatable("gui.mc_stock_market.led.apply"), b -> applyAndClose())
                .bounds(winX + winW - applyW - cancelW - 16, bottomY, applyW, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.mc_stock_market.led.cancel"), b -> onClose())
                .bounds(winX + winW - cancelW - 10, bottomY, cancelW, 20).build());
    }

    private void applyAndClose() {
        double parsed = this.thresholdValue;
        boolean useAuto = this.autoThreshold;
        if (!useAuto && thresholdBox != null) {
            try {
                double v = Double.parseDouble(thresholdBox.getValue().trim());
                if (Double.isFinite(v) && v > 0.0) {
                    parsed = v;
                } else {
                    useAuto = true;
                }
            } catch (NumberFormatException e) {
                useAuto = true;
            }
        }
        PacketDistributor.sendToServer(new LedBoardUpdatePayload(
                boardPos, selectedMode, selectedTarget, selectedAlert, parsed, useAuto));
        onClose();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (thresholdBox != null && thresholdBox.isFocused()) {
            if (keyCode == 257 || keyCode == 335) { // Enter
                applyAndClose();
                return true;
            }
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        if (this.minecraft != null && this.minecraft.options.keyInventory.matches(keyCode, scanCode)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Crisp dark scrim without MC 1.21.1 Gaussian blur
        g.fill(0, 0, this.width, this.height, 0x99000000);
        StockMarketScreen.drawMcWindow(g, winX, winY, winW, winH);
        StockMarketScreen.drawMcRecessed(g, winX + 6, winY + 5, winW - 12, 22, CRT_BAR);

        // Section backplates
        StockMarketScreen.drawMcRecessed(g, winX + 6, winY + 31, winW - 12, 34, 0xFF2B2F36);
        StockMarketScreen.drawMcRecessed(g, winX + 6, winY + 69, winW - 12, 54, 0xFF2B2F36);
        StockMarketScreen.drawMcRecessed(g, winX + 6, winY + 127, winW - 12, 76, 0xFF2B2F36);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        // Header
        g.renderItem(new ItemStack(ModItems.STOCK_LED_BOARD.get()), winX + 9, winY + 8);
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.led.title"),
                winX + 28, winY + 12, GOLD, true);
        Component wallNote = Component.translatable("gui.mc_stock_market.led.wall_sync");
        g.drawString(this.font, wallNote, winX + winW - this.font.width(wallNote) - 10, winY + 12, ACCENT_CYAN, true);

        // Section titles
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.led.sec_mode"),
                winX + 12, winY + 33, TEXT_LIGHT, true);
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.led.sec_target", selectedTarget),
                winX + 12, winY + 71, TEXT_LIGHT, true);
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.led.sec_alert"),
                winX + 12, winY + 129, TEXT_LIGHT, true);

        // Threshold label & status hint
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.led.threshold_label"),
                winX + 12, winY + 183, (selectedAlert == 1 || selectedAlert == 2) ? TEXT_LIGHT : TEXT_MUTED, true);

        if (autoThreshold && (selectedAlert == 1 || selectedAlert == 2)) {
            g.drawString(this.font, Component.translatable("gui.mc_stock_market.led.auto_hint"),
                    winX + 306, winY + 183, LIVE_GREEN, true);
        } else if (selectedAlert == 0 || selectedAlert == 3) {
            String hintKey = selectedAlert == 0
                    ? "gui.mc_stock_market.led.alert_hint_off"
                    : "gui.mc_stock_market.led.alert_hint_limit";
            g.drawString(this.font, this.font.plainSubstrByWidth(
                    Component.translatable(hintKey).getString(), winW - 24),
                    winX + 12, winY + 206, MC_INK, false);
        }

        // Bottom hint
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.led.footer_hint"),
                winX + 12, winY + winH - 21, MC_INK, false);
    }
}
