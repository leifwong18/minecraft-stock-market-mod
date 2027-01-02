package com.leif.mcstockmarket.client;

import com.leif.mcstockmarket.core.StockId;
import com.leif.mcstockmarket.core.StockRedstoneSignalMath;
import com.leif.mcstockmarket.network.TradeActionPayload;
import com.leif.mcstockmarket.registry.ModItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Stock Redstone Sensor Configuration Screen (MC Stone 3D UI, zero blur).
 */
public class RedstoneSensorScreen extends Screen {
    private static final int W = 286;
    private static final int H = 166;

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
        ).bounds(x0 + 14, y0 + 38, W - 28, 20).build());

        addRenderableWidget(Button.builder(
                Component.translatable("gui.mc_stock_market.sensor.mode." + mode.toLowerCase()),
                b -> {
                    mode = StockRedstoneSignalMath.nextMode(mode);
                    rebuildWidgets();
                }
        ).bounds(x0 + 14, y0 + 64, W - 28, 20).build());

        thresholdBox = new EditBox(this.font, x0 + 14, y0 + 102, 144, 18,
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
        ).bounds(x0 + 164, y0 + 102, 108, 18).build());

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
        ).bounds(x0 + 14, y0 + H - 27, 120, 18).build());

        addRenderableWidget(Button.builder(
                Component.translatable("gui.mc_stock_market.close"),
                b -> this.onClose()
        ).bounds(x0 + W - 94, y0 + H - 27, 80, 18).build());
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
        g.fill(0, 0, this.width, this.height, 0xA0000000);
        int x0 = (this.width - W) / 2;
        int y0 = (this.height - H) / 2;
        StockMarketScreen.drawMcWindow(g, x0, y0, W, H);
        StockMarketScreen.drawMcRecessed(g, x0 + 6, y0 + 6, W - 12, 22, StockMarketScreen.CRT_BAR);
        StockMarketScreen.drawMcRecessed(g, x0 + 6, y0 + 32, W - 12, 96, StockMarketScreen.MC_BG_INNER);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int x0 = (this.width - W) / 2;
        int y0 = (this.height - H) / 2;

        g.renderItem(new ItemStack(ModItems.STOCK_REDSTONE_SENSOR.get()), x0 + 9, y0 + 9);
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.sensor.title"),
                x0 + 28, y0 + 13, StockMarketScreen.GOLD, true);
        String pwr = Component.translatable("gui.mc_stock_market.sensor.power", ClientMarketData.sensorPower()).getString();
        g.drawString(this.font, pwr, x0 + W - this.font.width(pwr) - 12, y0 + 13, StockMarketScreen.TEXT_LIGHT, true);

        g.drawString(this.font, Component.translatable("gui.mc_stock_market.sensor.threshold_label"),
                x0 + 14, y0 + 90, StockMarketScreen.MC_INK, false);
    }
}
