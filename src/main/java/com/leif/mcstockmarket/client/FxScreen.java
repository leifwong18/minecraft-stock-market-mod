package com.leif.mcstockmarket.client;

import com.leif.mcstockmarket.core.TraderRank;
import com.leif.mcstockmarket.network.TradeActionPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Locale;

/**
 * Dedicated Central Bank FX Exchange & FX Margin/Short Trading Hall (v1.5.1):
 * - Top 4 Mode Tabs: [Stock Exchange] | [Central Bank FX] | [Commercial Loans] | [Positions]
 * - 2 Ultra-Clean Sub-Tabs:
 *   0 = Physical Swap: [Qty EditBox] + [MAX] + 2 clean buttons [Deposit Gems -> CR] | [Withdraw CR -> Gems]
 *   1 = FX Long/Short: [Long/Short] + [1x/2x/3x/5x] + [Qty EditBox] + [MAX] + [Open FX Contract]
 * - All open FX contracts are managed cleanly in the top [Positions] hall!
 */
public class FxScreen extends Screen {
    private static final int MC_OUTLINE = StockMarketScreen.MC_OUTLINE;
    private static final int MC_HI = StockMarketScreen.MC_HI;
    private static final int MC_BG = StockMarketScreen.MC_BG;
    private static final int MC_BG_INNER = StockMarketScreen.MC_BG_INNER;
    private static final int MC_SH = StockMarketScreen.MC_SH;
    private static final int MC_SLOT_BG = StockMarketScreen.MC_SLOT_BG;
    private static final int MC_INK = StockMarketScreen.MC_INK;
    private static final int MC_INK_DIM = StockMarketScreen.MC_INK_DIM;
    private static final int CRT_BG = StockMarketScreen.CRT_BG;
    private static final int CRT_BAR = StockMarketScreen.CRT_BAR;
    private static final int TEXT_LIGHT = StockMarketScreen.TEXT_LIGHT;
    private static final int TEXT_MUTED = StockMarketScreen.TEXT_MUTED;
    private static final int GOLD = StockMarketScreen.GOLD;

    private static final int SUB_SWAP = 0;
    private static final int SUB_TRADE = 1;

    private int activeSubTab = SUB_SWAP;
    private int selectedFxIdx = 0;
    private boolean candlestickMode = true;
    private boolean fxShort = false;
    private int fxLeverage = 1;
    private String fxQtyText = "1";
    private EditBox qtyBox;

    private int winX, winY, winW, winH;
    private int leftW, rightX, rightW;
    private int topBarH = 26;
    private int chartY, chartH;
    private int deskY, deskH;
    private int plotX, plotY, plotW, plotH;

    public FxScreen() {
        super(Component.translatable("gui.mc_stock_market.fx_title"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    public void onDataUpdated() {
        rebuildDynamicWidgets();
    }

    @Override
    protected void init() {
        super.init();
        winW = Math.min(this.width - 12, 468);
        winH = Math.min(this.height - 32, 296);
        winX = (this.width - winW) / 2;
        winY = (this.height - winH) / 2 + 8;

        leftW = Math.max(128, (int) (winW * 0.30));
        rightX = winX + leftW + 5;
        rightW = winW - leftW - 11;

        int contentTop = winY + topBarH + 4;
        int contentH = winH - topBarH - 10;
        deskH = Math.max(106, Math.min(128, (int) (contentH * 0.52)));
        chartH = Math.max(60, contentH - deskH - 4);
        chartY = contentTop;
        deskY = chartY + chartH + 4;

        plotX = rightX + 38;
        plotY = chartY + 20;
        plotW = rightW - 44;
        plotH = Math.max(34, chartH - 24);

        rebuildDynamicWidgets();
    }

    private int bodyTop() {
        return deskY + 20;
    }

    private void rebuildDynamicWidgets() {
        boolean qtyWasFocused = qtyBox != null && qtyBox.isFocused();
        if (qtyBox != null) {
            fxQtyText = qtyBox.getValue();
        }
        qtyBox = null;
        this.clearWidgets();

        // Chart style toggle
        addRenderableWidget(Button.builder(
                Component.translatable(candlestickMode ? "gui.mc_stock_market.chart.kline" : "gui.mc_stock_market.chart.line"),
                b -> {
                    candlestickMode = !candlestickMode;
                    rebuildDynamicWidgets();
                }).bounds(rightX + rightW - 50, chartY + 3, 46, 14).build());

        // 2 Clean Sub-Tabs: Physical Swap | FX Long/Short (FX positions live in top [Positions] hall!)
        Component[] subLabels = {
                Component.translatable("gui.mc_stock_market.fx.tab_swap"),
                Component.translatable("gui.mc_stock_market.fx.tab_trade")
        };
        int tabW = (rightW - 6) / 2;
        for (int i = 0; i < 2; i++) {
            final int idx = i;
            Button tb = Button.builder(subLabels[i], b -> {
                activeSubTab = idx;
                rebuildDynamicWidgets();
            }).bounds(rightX + 3 + i * tabW, deskY + 3, tabW - 1, 14).build();
            tb.active = (idx != activeSubTab);
            addRenderableWidget(tb);
        }

        List<ClientMarketData.FxEntry> pools = ClientMarketData.fxPools();
        if (pools.isEmpty()) return;
        if (selectedFxIdx >= pools.size()) selectedFxIdx = 0;
        ClientMarketData.FxEntry cur = pools.get(selectedFxIdx);

        int bodyY = bodyTop();
        if (activeSubTab == SUB_SWAP) {
            buildSwapWidgets(cur, bodyY, qtyWasFocused);
        } else {
            buildFxTradeWidgets(cur, bodyY, qtyWasFocused);
        }
    }

    private void buildSwapWidgets(ClientMarketData.FxEntry cur, int bodyY, boolean restoreFocus) {
        // Minimalist [EditBox] + single [MAX] button!
        int row1Y = bodyY + 30;
        int maxBtnW = 56;
        int boxX = rightX + 44;
        int boxW = Math.max(80, rightX + rightW - 5 - maxBtnW - 4 - boxX);
        qtyBox = new EditBox(this.font, boxX, row1Y, boxW, 15, Component.translatable("gui.mc_stock_market.fx.qty_lbl"));
        qtyBox.setMaxLength(5);
        qtyBox.setFilter(s -> s.isEmpty() || s.matches("\\d{1,5}"));
        qtyBox.setValue(fxQtyText);
        qtyBox.setResponder(s -> fxQtyText = s);
        addRenderableWidget(qtyBox);
        if (restoreFocus) {
            this.setFocused(qtyBox);
            qtyBox.setFocused(true);
        }

        addRenderableWidget(Button.builder(Component.translatable("gui.mc_stock_market.trade.max"), b -> {
            int bag = bagCount(cur.alias());
            int target = bag > 0
                    ? bag
                    : Math.max(1, (int) Math.floor(ClientMarketData.balance() / Math.max(0.01, cur.ask())));
            fxQtyText = String.valueOf(target);
            if (qtyBox != null) qtyBox.setValue(fxQtyText);
        }).bounds(rightX + rightW - 5 - maxBtnW, row1Y, maxBtnW, 15).build());

        // ONLY TWO clean primary buttons — zero clutter!
        int row3Y = bodyY + 62;
        int halfW = (rightW - 14) / 2;

        addRenderableWidget(Button.builder(
                Component.translatable("gui.mc_stock_market.fx.exec_deposit"),
                b -> sendAction("FX_DEPOSIT", cur.alias(), parseFxQty(), 0)
        ).bounds(rightX + 5, row3Y, halfW, 17).build());

        addRenderableWidget(Button.builder(
                Component.translatable("gui.mc_stock_market.fx.exec_withdraw"),
                b -> sendAction("FX_WITHDRAW", cur.alias(), parseFxQty(), 0)
        ).bounds(rightX + 9 + halfW, row3Y, rightW - halfW - 14, 17).build());
    }

    private void buildFxTradeWidgets(ClientMarketData.FxEntry cur, int bodyY, boolean restoreFocus) {
        int row1Y = bodyY + 18;
        int dirW = 44;
        Button longBtn = Button.builder(Component.translatable("gui.mc_stock_market.trade.dir_long"), b -> {
            fxShort = false;
            rebuildDynamicWidgets();
        }).bounds(rightX + 5, row1Y, dirW, 14).build();
        longBtn.active = fxShort;
        addRenderableWidget(longBtn);

        Button shortBtn = Button.builder(Component.translatable("gui.mc_stock_market.trade.dir_short"), b -> {
            fxShort = true;
            rebuildDynamicWidgets();
        }).bounds(rightX + 5 + dirW + 2, row1Y, dirW, 14).build();
        shortBtn.active = !fxShort;
        addRenderableWidget(shortBtn);

        int levStartX = rightX + 5 + dirW * 2 + 8;
        int levAvail = Math.max(100, rightX + rightW - 5 - levStartX);
        int lw = (levAvail - 6) / 4;
        int[] levs = {1, 2, 3, 5};
        for (int i = 0; i < levs.length; i++) {
            final int lv = levs[i];
            Button lb = Button.builder(Component.literal(lv + "x"), b -> {
                fxLeverage = lv;
                rebuildDynamicWidgets();
            }).bounds(levStartX + i * (lw + 2), row1Y, lw, 14).build();
            lb.active = (lv != fxLeverage);
            addRenderableWidget(lb);
        }

        int row2Y = bodyY + 36;
        int maxBtnW = 56;
        int boxX = rightX + 44;
        int boxW = Math.max(80, rightX + rightW - 5 - maxBtnW - 4 - boxX);
        qtyBox = new EditBox(this.font, boxX, row2Y, boxW, 14, Component.translatable("gui.mc_stock_market.fx.qty_lbl"));
        qtyBox.setMaxLength(5);
        qtyBox.setFilter(s -> s.isEmpty() || s.matches("\\d{1,5}"));
        qtyBox.setValue(fxQtyText);
        qtyBox.setResponder(s -> fxQtyText = s);
        addRenderableWidget(qtyBox);
        if (restoreFocus) {
            this.setFocused(qtyBox);
            qtyBox.setFocused(true);
        }

        addRenderableWidget(Button.builder(Component.translatable("gui.mc_stock_market.trade.max"), b -> {
            double unitReq = (cur.spot() / Math.max(1, fxLeverage)) + (cur.spot() * 0.002);
            int maxU = Math.max(1, (int) Math.floor(ClientMarketData.balance() / Math.max(0.01, unitReq)));
            fxQtyText = String.valueOf(maxU);
            if (qtyBox != null) qtyBox.setValue(fxQtyText);
        }).bounds(rightX + rightW - 5 - maxBtnW, row2Y, maxBtnW, 14).build());

        int row4Y = bodyY + 66;
        String action = fxShort ? "OPEN_FX_SHORT" : "OPEN_FX_LONG";
        Component btnLbl = Component.translatable(
                fxShort ? "gui.mc_stock_market.fx.exec_open_short" : "gui.mc_stock_market.fx.exec_open_long",
                cur.code(), fxLeverage);
        addRenderableWidget(Button.builder(btnLbl,
                b -> sendAction(action, cur.alias(), parseFxQty(), fxLeverage)
        ).bounds(rightX + 5, row4Y, rightW - 10, 16).build());
    }

    private int parseFxQty() {
        if (fxQtyText == null || fxQtyText.isBlank()) return 1;
        try {
            return Math.max(1, Math.min(100_000, Integer.parseInt(fxQtyText.trim())));
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    private void sendAction(String action, String symbol, int qty, int auxInt) {
        PacketDistributor.sendToServer(new TradeActionPayload(action, symbol, qty, 0.0, auxInt));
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
        int modeClicked = StockMarketScreen.hitTestTopModeTabs(winX, winY, winW, mouseX, mouseY);
        if (modeClicked == 0) {
            StockMarketScreen.playClickSound();
            Minecraft.getInstance().setScreen(new StockMarketScreen(0));
            return true;
        } else if (modeClicked == 2) {
            StockMarketScreen.playClickSound();
            Minecraft.getInstance().setScreen(new LoanScreen());
            return true;
        } else if (modeClicked == 3) {
            StockMarketScreen.playClickSound();
            Minecraft.getInstance().setScreen(new PositionsScreen());
            return true;
        }

        List<ClientMarketData.FxEntry> pools = ClientMarketData.fxPools();
        int listTop = winY + topBarH + 6;
        int listH = winH - topBarH - 14;
        int cardH = Math.min(72, Math.max(46, listH / Math.max(1, pools.size())));
        if (mouseX >= winX + 7 && mouseX <= winX + leftW - 1) {
            for (int i = 0; i < pools.size(); i++) {
                int cy = listTop + i * cardH;
                if (mouseY >= cy && mouseY < cy + cardH - 3) {
                    selectedFxIdx = i;
                    StockMarketScreen.playClickSound();
                    rebuildDynamicWidgets();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);

        StockMarketScreen.renderTopModeTabs(g, this.font, winX, winY, winW, 1, mouseX, mouseY);
        StockMarketScreen.drawMcWindow(g, winX, winY, winW, winH);
        StockMarketScreen.drawMcRecessed(g, winX + 5, winY + 5, winW - 10, topBarH - 4, CRT_BAR);

        int listTop = winY + topBarH + 4;
        int listH = winH - topBarH - 10;
        StockMarketScreen.drawMcRecessed(g, winX + 5, listTop, leftW - 4, listH, MC_SLOT_BG);

        StockMarketScreen.drawMcRecessed(g, rightX, chartY, rightW, chartH, MC_BG_INNER);
        StockMarketScreen.drawMcRecessed(g, plotX - 1, plotY - 1, plotW + 2, plotH + 2, CRT_BG);

        StockMarketScreen.drawMcRecessed(g, rightX, deskY, rightW, deskH, MC_BG_INNER);
        g.fill(rightX + 3, deskY + 18, rightX + rightW - 3, deskY + 19, MC_SH);
        g.fill(rightX + 3, deskY + 19, rightX + rightW - 3, deskY + 20, MC_HI);

        int bodyY = bodyTop();
        if (activeSubTab == SUB_SWAP) {
            StockMarketScreen.drawMcRecessed(g, rightX + 4, bodyY, rightW - 8, 25, CRT_BAR);
        } else {
            StockMarketScreen.drawMcRecessed(g, rightX + 4, bodyY, rightW - 8, 15, CRT_BAR);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        renderHeader(g);
        renderFxCards(g, mouseX, mouseY);
        List<Component> tip = renderFxChart(g, mouseX, mouseY);
        renderFxDesk(g);

        StockMarketScreen.renderFeedbackBanner(g, this.font, winX, winY, winW);

        if (tip != null && !tip.isEmpty()) {
            g.renderComponentTooltip(this.font, tip, mouseX, mouseY);
        }
    }

    private void renderHeader(GuiGraphics g) {
        g.renderItem(new ItemStack(Items.EMERALD_BLOCK), winX + 8, winY + 8);
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.fx_title"),
                winX + 27, winY + 11, GOLD, true);

        boolean pulse = ((System.currentTimeMillis() / 900L) % 2L) == 0L;
        String liveText = Component.translatable("gui.mc_stock_market.hud.live_badge").getString();
        Component balStr = Component.translatable("gui.mc_stock_market.hud.cash_only",
                String.format("%.2f", ClientMarketData.balance()));
        int bw = this.font.width(balStr);
        int lw = this.font.width(liveText);
        g.drawString(this.font, balStr, winX + winW - bw - 10, winY + 11, TEXT_LIGHT, true);
        g.drawString(this.font, liveText, winX + winW - bw - lw - 18, winY + 11,
                pulse ? StockMarketScreen.LIVE_GREEN_BRIGHT : StockMarketScreen.LIVE_GREEN_SOFT, true);
    }

    private void renderFxCards(GuiGraphics g, int mouseX, int mouseY) {
        List<ClientMarketData.FxEntry> pools = ClientMarketData.fxPools();
        int listTop = winY + topBarH + 6;
        int listH = winH - topBarH - 14;
        int cardH = Math.min(72, Math.max(46, listH / Math.max(1, pools.size())));

        for (int i = 0; i < pools.size(); i++) {
            ClientMarketData.FxEntry fx = pools.get(i);
            int rx = winX + 7;
            int ry = listTop + i * cardH;
            int rw = leftW - 8;
            int rh = cardH - 4;
            boolean selected = (i == selectedFxIdx);
            boolean hovered = mouseX >= rx && mouseX < rx + rw && mouseY >= ry && mouseY < ry + rh;

            int fill = selected ? 0xFF3E5A47 : (hovered ? 0xFFD6D6D6 : MC_BG);
            int hi = selected ? 0xFF6FA37E : MC_HI;
            int sh = selected ? 0xFF233629 : MC_SH;
            StockMarketScreen.drawMcButtonPlate(g, rx, ry, rw, rh, fill, hi, sh, selected ? GOLD : MC_OUTLINE);

            int invCount = bagCount(fx.alias());
            int sx = rx + 4;
            int sy = ry + (rh - 18) / 2;
            StockMarketScreen.drawMcSlot(g, sx, sy);
            ItemStack icon = fxIcon(fx.alias());
            g.renderItem(icon, sx + 1, sy + 1);
            g.renderItemDecorations(this.font, icon, sx + 1, sy + 1, String.valueOf(invCount));

            int tx = sx + 22;
            int mainCol = selected ? TEXT_LIGHT : MC_INK;
            int subCol = selected ? 0xFFD4E5D9 : MC_INK_DIM;
            g.drawString(this.font, fx.code(), tx, ry + 5, mainCol, selected);

            String spotStr = String.format("%.2f CR", fx.spot());
            g.drawString(this.font, spotStr, rx + rw - 4 - this.font.width(spotStr), ry + 5, selected ? GOLD : MC_INK, selected);

            double chg = fx.change24h() * 100.0;
            String chgStr = String.format("%+.2f%%", chg);
            int chgCol = selected ? StockMarketScreen.priceColorLightStatic(chg) : priceColorOnStone(chg);
            g.drawString(this.font, Component.translatable("fx.mc_stock_market." + fx.alias() + ".name"),
                    tx, ry + 17, subCol, selected);
            g.drawString(this.font, chgStr, rx + rw - 4 - this.font.width(chgStr), ry + 17, chgCol, selected);

            if (rh >= 46) {
                String spreadInfo = String.format("B:%.1f / A:%.1f", fx.bid(), fx.ask());
                g.drawString(this.font, spreadInfo, tx, ry + 29, subCol, selected);
            }
        }
    }

    private List<Component> renderFxChart(GuiGraphics g, int mouseX, int mouseY) {
        List<ClientMarketData.FxEntry> pools = ClientMarketData.fxPools();
        if (pools.isEmpty()) return null;
        ClientMarketData.FxEntry fx = pools.get(Math.min(selectedFxIdx, pools.size() - 1));

        g.renderItem(fxIcon(fx.alias()), rightX + 4, chartY + 2);
        String title = fx.code() + " " + String.format("%.2f CR (%+.2f%%)", fx.spot(), fx.change24h() * 100.0);
        g.drawString(this.font, title, rightX + 23, chartY + 6, priceColorOnStone(fx.change24h()), false);

        return StockMarketScreen.renderDenseCandles(g, this.font, fx.candles(),
                plotX, plotY, plotW, plotH, rightX + 3,
                candlestickMode, false, false, 0xFF38BDF8, mouseX, mouseY);
    }

    private void renderFxDesk(GuiGraphics g) {
        List<ClientMarketData.FxEntry> pools = ClientMarketData.fxPools();
        if (pools.isEmpty()) return;
        ClientMarketData.FxEntry fx = pools.get(Math.min(selectedFxIdx, pools.size() - 1));
        int bodyY = bodyTop();

        if (activeSubTab == SUB_SWAP) {
            int invCount = bagCount(fx.alias());
            g.drawString(this.font, Component.translatable("gui.mc_stock_market.hud.fx_rates",
                    String.format("%.2f", fx.bid()),
                    String.format("%.2f", fx.ask()),
                    String.format("%.1f%%", fx.spread() * 100.0)),
                    rightX + 8, bodyY + 3, TEXT_LIGHT, true);

            String levelTxt = Component.translatable(fx.levelKey()).getString();
            g.drawString(this.font, Component.translatable("gui.mc_stock_market.hud.fx_pool",
                    levelTxt, invCount, fx.dailyUsed(), fx.dailyCap()),
                    rightX + 8, bodyY + 14, TEXT_MUTED, true);

            double capRatio = Math.min(1.0, (double) fx.dailyUsed() / Math.max(1, fx.dailyCap()));
            StockMarketScreen.drawMcXpBar(g, rightX + rightW - 76, bodyY + 15, 66, 5,
                    capRatio, capRatio >= 1.0 ? 0xFFFF5555 : 0xFF63E62E);

            g.drawString(this.font, Component.translatable("gui.mc_stock_market.fx.qty_lbl"),
                    rightX + 6, bodyY + 34, MC_INK, false);

            int qty = parseFxQty();
            Component preview = Component.translatable("gui.mc_stock_market.fx.preview",
                    qty, String.format("%.1f", qty * fx.bid()), String.format("%.1f", qty * fx.ask()));
            g.drawString(this.font, this.font.plainSubstrByWidth(preview.getString(), rightW - 12),
                    rightX + 6, bodyY + 49, MC_INK, false);
        } else {
            Component info = Component.translatable("gui.mc_stock_market.fx.contract_bar",
                    fx.code(), String.format("%.2f", fx.spot()), ClientMarketData.fxPositions().size());
            g.drawString(this.font, this.font.plainSubstrByWidth(info.getString(), rightW - 16),
                    rightX + 8, bodyY + 3, GOLD, true);

            g.drawString(this.font, Component.translatable("gui.mc_stock_market.fx.qty_lbl"),
                    rightX + 6, bodyY + 39, MC_INK, false);

            int qty = parseFxQty();
            double notional = fx.spot() * qty;
            double margin = notional / Math.max(1, fxLeverage);
            double req = margin + notional * 0.002;
            TraderRank[] ranks = TraderRank.values();
            int maxLev = ranks[Math.max(0, Math.min(ranks.length - 1, ClientMarketData.rankOrdinal()))].getMaxLeverage();
            int col = fxLeverage > maxLev ? 0xFFB81D1D : (fxShort ? 0xFF7B2CBF : 0xFF155E75);
            Component prev = fxLeverage > maxLev
                    ? Component.translatable("gui.mc_stock_market.trade.lev_locked_hint", maxLev)
                    : Component.translatable("gui.mc_stock_market.trade.preview_margin",
                    fxLeverage, String.format("%.2f", margin), String.format("%.2f", req));
            g.drawString(this.font, this.font.plainSubstrByWidth(prev.getString(), rightW - 12),
                    rightX + 6, bodyY + 53, col, false);
        }
    }

    private static int bagCount(String alias) {
        return switch (alias.toLowerCase(Locale.ROOT)) {
            case "emerald" -> ClientMarketData.invEmerald();
            case "diamond" -> ClientMarketData.invDiamond();
            default -> ClientMarketData.invNetherite();
        };
    }

    private static ItemStack fxIcon(String alias) {
        return switch (alias.toLowerCase(Locale.ROOT)) {
            case "emerald" -> new ItemStack(Items.EMERALD);
            case "diamond" -> new ItemStack(Items.DIAMOND);
            default -> new ItemStack(Items.NETHERITE_INGOT);
        };
    }

    private int priceColorOnStone(double delta) {
        if (Math.abs(delta) < 1e-6) return MC_INK;
        boolean cn = ClientMarketData.cnColors();
        int upColor = cn ? 0xFFB81D1D : 0xFF137333;
        int downColor = cn ? 0xFF137333 : 0xFFB81D1D;
        return delta > 0 ? upColor : downColor;
    }
}
