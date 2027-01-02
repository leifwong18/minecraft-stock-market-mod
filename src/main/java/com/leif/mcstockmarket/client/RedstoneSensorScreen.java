package com.leif.mcstockmarket.client;

import com.leif.mcstockmarket.core.StockId;
import com.leif.mcstockmarket.core.StockRedstoneSignalMath;
import com.leif.mcstockmarket.network.TradeActionPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Crisp zero-blur configuration screen for StockRedstoneSensorBlock (v2.0.0).
 * Supports binding any of the 7 stocks, choosing 4 redstone output modes, and setting target price threshold.
 */
public class RedstoneSensorScreen extends Screen {
    private static final int W = 280;
    private static final int H = 186;

    private final long packedPos;
    private String stockCode;
    private String mode;
    private double threshold;
    private EditBox thresholdBox;

    public RedstoneSensorScreen() {
        super(Component.translatable("gui.mc_stock_market.sensor.title"));
        this.packedPos = ClientMarketData.sensorPackedPos();
        this.stockCode = ClientMarketData.sensorStockCode();
        this.mode = ClientMarketData.sensorMode();
        this.threshold = ClientMarketData.sensorThreshold();
    }

    @Override
    protected void init() {
        super.init();
        int x0 = (this.width - W) / 2;
        int y0 = (this.height - H) / 2;

        // Stock selector
        addRenderableWidget(Button.builder(
                Component.translatable("gui.mc_stock_market.sensor.stock_btn", stockCode),
                b -> {
                    StockId[] all = StockId.values();
                    int idx = 0;
                    for (int i = 0; i < all.length; i++) {
                        if (all[i].getCode().equalsIgnoreCase(stockCode)) { idx = i; break; }
                    }
                    stockCode = all[(idx + 1) % all.length].getCode();
                    rebuildWidgets();
                }
        ).bounds(x0 + 14, y0 + 36, W - 28, 20).build());

        // Mode selector (4 modes)
        addRenderableWidget(Button.builder(
                Component.translatable("gui.mc_stock_market.sensor.mode." + mode.toLowerCase()),
                b -> {
                    mode = StockRedstoneSignalMath.nextMode(mode);
                    rebuildWidgets();
                }
        ).bounds(x0 + 14, y0 + 62, W - 28, 20).build());

        // Threshold input + Use Current Price shortcut
        thresholdBox = new EditBox(this.font, x0 + 14, y0 + 100, 140, 18,
                Component.translatable("gui.mc_stock_market.sensor.threshold"));
        thresholdBox.setValue(String.format("%.2f", threshold));
        addRenderableWidget(thresholdBox);

        addRenderableWidget(Button.builder(
                Component.translatable("gui.mc_stock_market.sensor.use_live"),
                b -> {
                    for (var s : ClientMarketData.stocks()) {
                        if (s.code().equalsIgnoreCase(stockCode)) {
                            threshold = s.price();
                            thresholdBox.setValue(String.format("%.2f", threshold));
                            break;
                        }
                    }
                }
        ).bounds(x0 + 160, y0 + 100, 106, 18).build());

        // Save & Close buttons
        addRenderableWidget(Button.builder(
                Component.translatable("gui.mc_stock_market.sensor.save"),
                b -> {
                    double parsed = threshold;
                    try {
                        parsed = Double.parseDouble(thresholdBox.getValue().trim());
                    } catch (NumberFormatException ignored) {}
                    threshold = Math.max(1.0, Math.min(100_000.0, parsed));
                    String payloadStr = packedPos + "|" + stockCode + "|" + mode;
                    PacketDistributor.sendToServer(new TradeActionPayload("SENSOR_CONFIG", payloadStr, 0, threshold, 0));
                    this.onClose();
                }
        ).bounds(x0 + 14, y0 + H - 28, 120, 20).build());

        addRenderableWidget(Button.builder(
                Component.translatable("gui.mc_stock_market.close"),
                b -> this.onClose()
        ).bounds(x0 + W - 94, y0 + H - 28, 80, 20).build());
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.minecraft != null && !thresholdBox.isFocused()
                && this.minecraft.options.keyInventory.matches(keyCode, scanCode)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Zero Gaussian blur: crisp MC redstone-tech panel!
        g.fill(0, 0, this.width, this.height, 0xA80B0D12);
        int x0 = (this.width - W) / 2;
        int y0 = (this.height - H) / 2;
        g.fill(x0 - 2, y0 - 2, x0 + W + 2, y0 + H + 2, 0xFF1F2430);
        g.fill(x0, y0, x0 + W, y0 + H, 0xFF282E3B);
        g.fill(x0, y0, x0 + W, y0 + 24, 0xFF1B1F29);
        g.fill(x0, y0 + 24, x0 + W, y0 + 25, 0xFFDC2626);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int x0 = (this.width - W) / 2;
        int y0 = (this.height - H) / 2;

        g.drawString(this.font, Component.translatable("gui.mc_stock_market.sensor.title"),
                x0 + 12, y0 + 8, 0xFFFCA5A5, true);
        String pwr = Component.translatable("gui.mc_stock_market.sensor.power", ClientMarketData.sensorPower()).getString();
        g.drawString(this.font, pwr, x0 + W - this.font.width(pwr) - 12, y0 + 8, 0xFFFACC15, true);

        g.drawString(this.font, Component.translatable("gui.mc_stock_market.sensor.threshold_label"),
                x0 + 14, y0 + 88, 0xFFCBD5E1, false);
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.sensor.hint"),
                x0 + 14, y0 + 126, 0xFF94A3B8, false);
    }
}
