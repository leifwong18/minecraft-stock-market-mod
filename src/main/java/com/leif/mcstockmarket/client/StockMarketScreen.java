package com.leif.mcstockmarket.client;

import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.TraderRank;
import com.leif.mcstockmarket.network.TradeActionPayload;
import com.leif.mcstockmarket.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Pure Stock Exchange Trading Terminal Screen (v1.5.1):
 * - Top 4 Creative-style Mode Tabs: [Stock Exchange] | [Central Bank FX] | [Commercial Loans] | [Positions]
 * - 4 clean internal tabs: Trade | Orders | Supply & Perks | History
 * - Minimalist Trade desk: [Long/Short] + [Spot 1x / 2x / 3x / 5x] + [EditBox] + [MAX] + clean Buy/Sell or Open!
 * - Prominent floating in-GUI Success/Failure feedback banner.
 */
public class StockMarketScreen extends Screen {
    static final int MC_OUTLINE = 0xFF000000;
    static final int MC_HI = 0xFFFFFFFF;
    static final int MC_BG = 0xFFC6C6C6;
    static final int MC_BG_INNER = 0xFFB8B8B8;
    static final int MC_SH = 0xFF555555;
    static final int MC_SLOT_DARK = 0xFF373737;
    static final int MC_SLOT_BG = 0xFF8B8B8B;
    static final int MC_INK = 0xFF404040;
    static final int MC_INK_DIM = 0xFF5A5A5A;

    static final int CRT_BG = 0xFF10161D;
    static final int CRT_BAR = 0xFF1A222B;
    static final int TEXT_LIGHT = 0xFFF2F5F8;
    static final int TEXT_MUTED = 0xFFA5B1C2;
    static final int GOLD = 0xFFFFD84D;
    static final int LIVE_GREEN_BRIGHT = 0xFF4ADE80;
    static final int LIVE_GREEN_SOFT = 0xFF22C55E;

    // 5 Clean Stock Exchange Tabs (Positions promoted to top 4th Mode Tab!)
    private static final int TAB_TRADE = 0;
    private static final int TAB_ORDERS = 1;
    private static final int TAB_PERKS = 2;
    private static final int TAB_HISTORY = 3;
    private static final int TAB_OPTIONS = 4;

    static final int MODE_TAB_GAP = 4;
    static final int CHART_SLOTS = 40;

    private int activeTab;
    private int selectedStockIdx = 0;
    private boolean candlestickMode = true;
    private boolean showMa5 = false;
    private boolean showMa10 = false;

    private boolean tradeShort = false;
    private int selectedLeverage = 1;
    private String tradeQtyText = "10";
    private EditBox qtyBox;

    // v2.0.0 Short-Term Binary Options UI state
    private boolean optionCall = true;
    private int optionTierIdx = 0; // 0=T1(+-3%), 1=T2(+-6%), 2=T3(+-10%)
    private boolean optionThreeDay = false;
    private String optionPremText = "100";
    private EditBox optionPremBox;

    private int winX, winY, winW, winH;
    private int leftW, rightX, rightW;
    private int topBarH = 28;
    private int tickerH = 19;
    private int chartY, chartH;
    private int actionY, actionH;
    private int plotX, plotY, plotW, plotH;

    public StockMarketScreen(int initialTab) {
        super(Component.translatable("gui.mc_stock_market.title"));
        this.activeTab = Math.max(0, Math.min(4, initialTab));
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

        leftW = Math.max(122, (int) (winW * 0.29));
        rightX = winX + leftW + 5;
        rightW = winW - leftW - 11;

        int contentTop = winY + topBarH + 4;
        int contentH = winH - topBarH - tickerH - 10;
        actionH = Math.max(106, Math.min(130, (int) (contentH * 0.55)));
        chartH = Math.max(54, contentH - actionH - 4);
        chartY = contentTop;
        actionY = chartY + chartH + 4;

        plotX = rightX + 36;
        plotY = chartY + 20;
        plotW = rightW - 42;
        plotH = Math.max(28, chartH - 24);

        rebuildDynamicWidgets();
    }

    private int bodyTop() {
        return actionY + 20;
    }

    private int bodyHeight() {
        return Math.max(82, actionH - 22);
    }

    private void rebuildDynamicWidgets() {
        boolean qtyWasFocused = qtyBox != null && qtyBox.isFocused();
        if (qtyBox != null) {
            tradeQtyText = qtyBox.getValue();
        }
        boolean premWasFocused = optionPremBox != null && optionPremBox.isFocused();
        if (optionPremBox != null) {
            optionPremText = optionPremBox.getValue();
        }
        qtyBox = null;
        optionPremBox = null;
        this.clearWidgets();
        TraderRank rank = currentRank();

        int btnY = chartY + 3;
        addRenderableWidget(Button.builder(
                Component.translatable(candlestickMode ? "gui.mc_stock_market.chart.kline" : "gui.mc_stock_market.chart.line"),
                b -> {
                    candlestickMode = !candlestickMode;
                    rebuildDynamicWidgets();
                }).bounds(rightX + rightW - 50, btnY, 46, 14).build());

        if (rank.isUnlockMa5()) {
            addRenderableWidget(Button.builder(
                    Component.literal(showMa5 ? "MA5*" : "MA5"),
                    b -> { showMa5 = !showMa5; rebuildDynamicWidgets(); }
            ).bounds(rightX + rightW - 83, btnY, 31, 14).build());
        }
        if (rank.isUnlockMa10()) {
            addRenderableWidget(Button.builder(
                    Component.literal(showMa10 ? "MA10*" : "MA10"),
                    b -> { showMa10 = !showMa10; rebuildDynamicWidgets(); }
            ).bounds(rightX + rightW - 120, btnY, 35, 14).build());
        }

        // 5 Clean Stock Exchange Tabs (Trade | Orders | Perks | History | Options)
        String[] tabKeys = {
                "gui.mc_stock_market.tab.trade",
                "gui.mc_stock_market.tab.orders",
                "gui.mc_stock_market.tab.perks",
                "gui.mc_stock_market.tab.history",
                "gui.mc_stock_market.tab.options"
        };
        int tabW = (rightW - 6) / tabKeys.length;
        for (int i = 0; i < tabKeys.length; i++) {
            final int idx = i;
            Button tabBtn = Button.builder(Component.translatable(tabKeys[i]), b -> {
                activeTab = idx;
                rebuildDynamicWidgets();
            }).bounds(rightX + 3 + i * tabW, actionY + 3, tabW - 1, 14).build();
            tabBtn.active = (idx != activeTab);
            addRenderableWidget(tabBtn);
        }

        int bodyY = bodyTop();
        switch (activeTab) {
            case TAB_TRADE -> buildTradeWidgets(bodyY, qtyWasFocused);
            case TAB_ORDERS -> buildOrderButtons(bodyY);
            case TAB_PERKS -> buildPerksButtons(bodyY);
            case TAB_HISTORY -> {}
            case TAB_OPTIONS -> buildOptionsWidgets(bodyY, premWasFocused);
        }
    }

    private void buildTradeWidgets(int bodyY, boolean restoreQtyFocus) {
        ClientMarketData.StockEntry stock = selectedStock();
        if (stock == null) return;

        int row1Y = bodyY + 17;
        int dirW = 44;
        Button longBtn = Button.builder(Component.translatable("gui.mc_stock_market.trade.dir_long"), b -> {
            tradeShort = false;
            rebuildDynamicWidgets();
        }).bounds(rightX + 4, row1Y, dirW, 14).build();
        longBtn.active = tradeShort;
        addRenderableWidget(longBtn);

        Button shortBtn = Button.builder(Component.translatable("gui.mc_stock_market.trade.dir_short"), b -> {
            tradeShort = true;
            rebuildDynamicWidgets();
        }).bounds(rightX + 4 + dirW + 2, row1Y, dirW, 14).build();
        shortBtn.active = !tradeShort;
        addRenderableWidget(shortBtn);

        int levStartX = rightX + 4 + dirW * 2 + 8;
        int levAvail = Math.max(100, rightX + rightW - 4 - levStartX);
        int w1 = Math.max(42, (int) (levAvail * 0.36));
        int wOther = Math.max(24, (levAvail - w1 - 6) / 3);
        int[] levs = {1, 2, 3, 5};
        int curX = levStartX;
        for (int i = 0; i < levs.length; i++) {
            final int lv = levs[i];
            int bw = (i == 0) ? w1 : wOther;
            Component label = (i == 0 && !tradeShort)
                    ? Component.translatable("gui.mc_stock_market.trade.spot_1x")
                    : Component.literal(lv + "x");
            Button lb = Button.builder(label, b -> {
                selectedLeverage = lv;
                rebuildDynamicWidgets();
            }).bounds(curX, row1Y, bw, 14).build();
            lb.active = (lv != selectedLeverage);
            addRenderableWidget(lb);
            curX += bw + 2;
        }

        // Minimalist Input: [Share Qty EditBox] + single [MAX] button
        int row2Y = bodyY + 34;
        int maxBtnW = 56;
        int boxX = rightX + 42;
        int boxW = Math.max(80, rightX + rightW - 6 - maxBtnW - 4 - boxX);
        qtyBox = new EditBox(this.font, boxX, row2Y, boxW, 14, Component.translatable("gui.mc_stock_market.trade.qty_lbl"));
        qtyBox.setMaxLength(6);
        qtyBox.setFilter(s -> s.isEmpty() || s.matches("\\d{1,6}"));
        qtyBox.setValue(tradeQtyText);
        qtyBox.setResponder(s -> tradeQtyText = s);
        addRenderableWidget(qtyBox);
        if (restoreQtyFocus) {
            this.setFocused(qtyBox);
            qtyBox.setFocused(true);
        }

        addRenderableWidget(Button.builder(Component.translatable("gui.mc_stock_market.trade.max"), b -> {
            int maxQ = computeMaxAffordableQty(stock);
            tradeQtyText = String.valueOf(Math.max(1, maxQ));
            if (qtyBox != null) qtyBox.setValue(tradeQtyText);
        }).bounds(rightX + rightW - 4 - maxBtnW, row2Y, maxBtnW, 14).build());

        // Primary Execute Buttons: clean 2 buttons [Buy] | [Sell] for Spot 1x, or 1 button for Margin/Short
        int row4Y = bodyY + 64;
        int fullW = rightW - 8;
        if (!tradeShort && selectedLeverage == 1) {
            int halfW = (fullW - 4) / 2;
            addRenderableWidget(Button.builder(
                    Component.translatable("gui.mc_stock_market.trade.exec_buy"),
                    b -> sendAction("BUY_SPOT", stock.code(), parseTradeQty(), 0.0, 0)
            ).bounds(rightX + 4, row4Y, halfW, 15).build());

            addRenderableWidget(Button.builder(
                    Component.translatable("gui.mc_stock_market.trade.exec_sell"),
                    b -> sendAction("SELL_SPOT", stock.code(), parseTradeQty(), 0.0, 0)
            ).bounds(rightX + 8 + halfW, row4Y, fullW - halfW - 4, 15).build());
        } else {
            String action = tradeShort ? "OPEN_SHORT" : "OPEN_MARGIN";
            Component openLbl = Component.translatable(
                    tradeShort ? "gui.mc_stock_market.trade.exec_open_short" : "gui.mc_stock_market.trade.exec_open_long",
                    selectedLeverage);
            addRenderableWidget(Button.builder(openLbl,
                    b -> sendAction(action, stock.code(), parseTradeQty(), 0.0, selectedLeverage)
            ).bounds(rightX + 4, row4Y, fullW, 15).build());
        }
    }

    private int parseTradeQty() {
        if (tradeQtyText == null || tradeQtyText.isBlank()) return 1;
        try {
            return Math.max(1, Math.min(100_000, Integer.parseInt(tradeQtyText.trim())));
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    private int computeMaxAffordableQty(ClientMarketData.StockEntry stock) {
        double price = Math.max(0.01, stock.price());
        double bal = ClientMarketData.balance();
        double unitReq = (!tradeShort && selectedLeverage == 1)
                ? price * 1.0015
                : (price / Math.max(1, selectedLeverage)) + (price * 0.0015);
        int maxBuy = (int) Math.floor(bal / Math.max(0.01, unitReq));
        if (maxBuy <= 0 && !tradeShort && selectedLeverage == 1 && stock.unlocked() > 0) {
            return stock.unlocked();
        }
        return Math.max(1, maxBuy);
    }

    private void buildOrderButtons(int bodyY) {
        ClientMarketData.StockEntry stock = selectedStock();
        if (stock == null) return;
        int bw = (rightW - 14) / 4;
        addRenderableWidget(Button.builder(Component.literal("TP +5%"),
                b -> sendAction("PLACE_ORDER", stock.code(), -1, stock.price() * 1.05, 0)
        ).bounds(rightX + 4, bodyY + 11, bw, 14).build());
        addRenderableWidget(Button.builder(Component.literal("TP +15%"),
                b -> sendAction("PLACE_ORDER", stock.code(), -1, stock.price() * 1.15, 0)
        ).bounds(rightX + 6 + bw, bodyY + 11, bw, 14).build());
        addRenderableWidget(Button.builder(Component.literal("SL -5%"),
                b -> sendAction("PLACE_ORDER", stock.code(), -1, stock.price() * 0.95, 1)
        ).bounds(rightX + 8 + bw * 2, bodyY + 11, bw, 14).build());
        addRenderableWidget(Button.builder(Component.literal("SL -15%"),
                b -> sendAction("PLACE_ORDER", stock.code(), -1, stock.price() * 0.85, 1)
        ).bounds(rightX + 10 + bw * 3, bodyY + 11, bw, 14).build());

        List<ClientMarketData.OrderEntry> orders = ClientMarketData.orders();
        int maxShow = Math.max(2, Math.min(3, (bodyHeight() - 32) / 17));
        for (int i = 0; i < Math.min(maxShow, orders.size()); i++) {
            ClientMarketData.OrderEntry o = orders.get(i);
            addRenderableWidget(Button.builder(Component.translatable("gui.mc_stock_market.btn.cancel"),
                    b -> sendAction("CANCEL_ORDER", o.id(), 0, 0.0, 0)
            ).bounds(rightX + rightW - 44, bodyY + 30 + i * 17, 38, 14).build());
        }
    }

    private void buildPerksButtons(int bodyY) {
        ClientMarketData.StockEntry stock = selectedStock();
        if (stock == null) return;

        if (!"ETF".equalsIgnoreCase(stock.code())) {
            Button deliverBtn = Button.builder(
                    Component.translatable("gui.mc_stock_market.supply.deliver_btn"),
                    b -> sendAction("DELIVER_SUPPLY", stock.code(), 1, 0.0, 0)
            ).bounds(rightX + rightW - 64, bodyY + 41, 56, 15).build();
            deliverBtn.active = (stock.supplyUsed() < stock.supplyMax() && stock.supplyHave() >= stock.supplyReq());
            addRenderableWidget(deliverBtn);
        }

        int certY = bodyY + Math.min(66, bodyHeight() - 17);
        int startX = rightX + 26;
        if ("IGS".equalsIgnoreCase(stock.code())) {
            int bw = Math.min(86, (rightW - 38) / 3);
            addRenderableWidget(Button.builder(Component.translatable("gui.mc_stock_market.btn.cert_1"),
                    b -> sendAction("WITHDRAW_CERT", stock.code(), 1, 0.0, 0)
            ).bounds(startX, certY, bw, 15).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.mc_stock_market.btn.cert_10"),
                    b -> sendAction("WITHDRAW_CERT", stock.code(), 10, 0.0, 0)
            ).bounds(startX + bw + 3, certY, bw, 15).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.mc_stock_market.btn.hire_igs_quick"),
                    b -> sendAction("HIRE_IGS_STD", "IGS", 1, 0.0, 0)
            ).bounds(startX + (bw + 3) * 2, certY, bw, 15).build());
        } else {
            int bw = Math.min(126, (rightW - 34) / 2);
            addRenderableWidget(Button.builder(Component.translatable("gui.mc_stock_market.btn.cert_1"),
                    b -> sendAction("WITHDRAW_CERT", stock.code(), 1, 0.0, 0)
            ).bounds(startX, certY, bw, 15).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.mc_stock_market.btn.cert_10"),
                    b -> sendAction("WITHDRAW_CERT", stock.code(), 10, 0.0, 0)
            ).bounds(startX + bw + 4, certY, bw, 15).build());
        }
    }

    private void buildOptionsWidgets(int bodyY, boolean restoreFocus) {
        ClientMarketData.StockEntry stock = selectedStock();
        if (stock == null) return;

        int row1Y = bodyY + 17;
        int dirW = 42;
        Button callBtn = Button.builder(Component.translatable("gui.mc_stock_market.opt.call_short"), b -> {
            optionCall = true;
            rebuildDynamicWidgets();
        }).bounds(rightX + 4, row1Y, dirW, 14).build();
        callBtn.active = !optionCall;
        addRenderableWidget(callBtn);

        Button putBtn = Button.builder(Component.translatable("gui.mc_stock_market.opt.put_short"), b -> {
            optionCall = false;
            rebuildDynamicWidgets();
        }).bounds(rightX + 4 + dirW + 2, row1Y, dirW, 14).build();
        putBtn.active = optionCall;
        addRenderableWidget(putBtn);

        // 3 Tiers: ±3% / ±6% / ±10%
        int tierX = rightX + 4 + dirW * 2 + 8;
        String[] tierLabels = {"±3%", "±6%", "±10%"};
        int tierW = 30;
        for (int i = 0; i < 3; i++) {
            final int ti = i;
            Button tb = Button.builder(Component.literal(tierLabels[i]), b -> {
                optionTierIdx = ti;
                rebuildDynamicWidgets();
            }).bounds(tierX + i * (tierW + 2), row1Y, tierW, 14).build();
            tb.active = (optionTierIdx != ti);
            addRenderableWidget(tb);
        }

        // Tenor toggle: Today Close vs 3-Day Close
        int tenorX = tierX + 3 * (tierW + 2) + 4;
        int tenorW = Math.max(46, rightX + rightW - 4 - tenorX);
        Component tenorLbl = Component.translatable(optionThreeDay
                ? "gui.mc_stock_market.opt.tenor_3d" : "gui.mc_stock_market.opt.tenor_1d");
        addRenderableWidget(Button.builder(tenorLbl, b -> {
            optionThreeDay = !optionThreeDay;
            rebuildDynamicWidgets();
        }).bounds(tenorX, row1Y, tenorW, 14).build());

        // Row 2: Premium EditBox (20..2000 CR) + quick [200] + [Buy Option]
        int row2Y = bodyY + 35;
        int boxX = rightX + 54;
        int buyBtnW = 92;
        int boxW = Math.max(60, rightX + rightW - 6 - buyBtnW - 4 - boxX);
        optionPremBox = new EditBox(this.font, boxX, row2Y, boxW, 14,
                Component.translatable("gui.mc_stock_market.opt.prem_lbl"));
        optionPremBox.setMaxLength(5);
        optionPremBox.setFilter(s -> s.isEmpty() || s.matches("\\d{1,5}"));
        optionPremBox.setValue(optionPremText);
        optionPremBox.setResponder(s -> optionPremText = s);
        addRenderableWidget(optionPremBox);
        if (restoreFocus) {
            this.setFocused(optionPremBox);
            optionPremBox.setFocused(true);
        }

        Button buyOptBtn = Button.builder(Component.translatable("gui.mc_stock_market.opt.buy_btn"), b -> {
            double prem = parseOptionPremium();
            String dir = optionCall ? "CALL" : "PUT";
            String tier = switch (optionTierIdx) {
                case 1 -> "AGGRESSIVE";
                case 2 -> "MOONSHOT";
                default -> "CONSERVATIVE";
            };
            String tenor = optionThreeDay ? "THREE_DAY" : "INTRADAY";
            sendAction("BUY_OPTION", stock.code() + "|" + dir + "|" + tier + "|" + tenor, 0, prem, 0);
        }).bounds(rightX + rightW - 4 - buyBtnW, row2Y, buyBtnW, 14).build();
        buyOptBtn.active = ClientMarketData.marketOpen() && ClientMarketData.breakerRemaining() <= 0;
        addRenderableWidget(buyOptBtn);
    }

    private double parseOptionPremium() {
        if (optionPremText == null || optionPremText.isBlank()) return 100.0;
        try {
            return Math.max(20.0, Math.min(2000.0, Double.parseDouble(optionPremText.trim())));
        } catch (NumberFormatException e) {
            return 100.0;
        }
    }

    private double optionDeltaPct() {
        return switch (optionTierIdx) {
            case 1 -> 0.06;
            case 2 -> 0.10;
            default -> 0.03;
        };
    }

    private double optionMultiplier() {
        if (!optionThreeDay) {
            return switch (optionTierIdx) {
                case 1 -> 3.3;
                case 2 -> 5.2;
                default -> 2.0;
            };
        }
        return switch (optionTierIdx) {
            case 1 -> 2.8;
            case 2 -> 4.2;
            default -> 1.8;
        };
    }

    private void sendAction(String action, String symbol, int qty, double auxVal, int auxInt) {
        PacketDistributor.sendToServer(new TradeActionPayload(action, symbol, qty, auxVal, auxInt));
    }

    private int stockListRowHeight(int stockCount) {
        int listTop = winY + topBarH + 6;
        int listBot = winY + winH - tickerH - 6;
        int avail = Math.max(70, listBot - listTop - 2);
        return Math.min(31, Math.max(19, avail / Math.max(1, stockCount)));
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
        int modeClicked = hitTestTopModeTabs(winX, winY, winW, mouseX, mouseY);
        if (modeClicked >= 0 && modeClicked != 0 && handleTopModeTabClick(modeClicked)) {
            return true;
        }

        List<ClientMarketData.StockEntry> stocks = ClientMarketData.stocks();
        int listTop = winY + topBarH + 6;
        int rowH = stockListRowHeight(stocks.size());
        if (mouseX >= winX + 7 && mouseX <= winX + leftW - 1) {
            for (int i = 0; i < stocks.size(); i++) {
                int ry = listTop + i * rowH;
                if (mouseY >= ry && mouseY < ry + rowH - 1) {
                    selectedStockIdx = i;
                    playClickSound();
                    rebuildDynamicWidgets();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    static void playClickSound() {
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, 0xA0000000);

        renderTopModeTabs(g, this.font, winX, winY, winW, 0, mouseX, mouseY);
        drawMcWindow(g, winX, winY, winW, winH);
        drawMcRecessed(g, winX + 5, winY + 5, winW - 10, topBarH - 4, CRT_BAR);

        int listTop = winY + topBarH + 4;
        int listH = winH - topBarH - tickerH - 10;
        drawMcRecessed(g, winX + 5, listTop, leftW - 4, listH, MC_SLOT_BG);

        drawMcRecessed(g, rightX, chartY, rightW, chartH, MC_BG_INNER);
        drawMcRecessed(g, plotX - 1, plotY - 1, plotW + 2, plotH + 2, CRT_BG);

        drawMcRecessed(g, rightX, actionY, rightW, actionH, MC_BG_INNER);
        g.fill(rightX + 3, actionY + 18, rightX + rightW - 3, actionY + 19, MC_SH);
        g.fill(rightX + 3, actionY + 19, rightX + rightW - 3, actionY + 20, MC_HI);

        int bodyY = bodyTop();
        int bH = bodyHeight();
        switch (activeTab) {
            case TAB_TRADE -> drawMcRecessed(g, rightX + 4, bodyY, rightW - 8, 15, CRT_BAR);
            case TAB_ORDERS -> drawMcRecessed(g, rightX + 4, bodyY + 27, rightW - 8, Math.max(38, bH - 29), CRT_BAR);
            case TAB_PERKS -> {
                drawMcRecessed(g, rightX + 4, bodyY, rightW - 8, 27, CRT_BAR);
                drawMcRecessed(g, rightX + 4, bodyY + 29, rightW - 8, 34, CRT_BAR);
            }
            case TAB_HISTORY -> drawMcRecessed(g, rightX + 4, bodyY, rightW - 8, bH - 2, CRT_BAR);
            case TAB_OPTIONS -> {
                drawMcRecessed(g, rightX + 4, bodyY, rightW - 8, 15, CRT_BAR);
                drawMcRecessed(g, rightX + 4, bodyY + 52, rightW - 8, Math.max(26, bH - 54), CRT_BAR);
            }
        }

        int ty = winY + winH - tickerH - 3;
        drawMcRecessed(g, winX + 5, ty, winW - 10, tickerH - 2, CRT_BAR);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        renderTopBar(g);
        ClientMarketData.StockEntry hoveredStock = renderStockList(g, mouseX, mouseY);
        List<Component> chartTooltip = renderChartPanel(g, mouseX, mouseY);
        renderActionPanel(g);
        renderTickerBar(g);

        renderFeedbackBanner(g, this.font, winX, winY, winW);

        if (hoveredStock != null) {
            renderStockTooltip(g, hoveredStock, mouseX, mouseY);
        } else if (chartTooltip != null && !chartTooltip.isEmpty()) {
            g.renderComponentTooltip(this.font, chartTooltip, mouseX, mouseY);
        }
    }

    static void renderFeedbackBanner(GuiGraphics g, Font font, int winX, int winY, int winW) {
        ClientMarketData.GuiFeedback fb = ClientMarketData.activeFeedback();
        if (fb == null || fb.message() == null) return;

        String raw = stripFormatting(fb.message().getString());
        if (raw.isBlank()) return;

        String prefix = fb.success() ? "✔ " : "✖ ";
        int maxTextW = winW - 28;
        String clipped = font.plainSubstrByWidth(prefix + raw, maxTextW);
        int tw = font.width(clipped);
        int bw = Math.min(winW - 16, tw + 16);
        int bx = winX + (winW - bw) / 2;
        int by = Math.max(4, winY - 2);
        int bh = 18;

        int bg = fb.success() ? 0xF0103824 : 0xF0451216;
        int border = fb.success() ? 0xFF4ADE80 : 0xFFFF5E5E;
        int textCol = fb.success() ? 0xFFE6FFE9 : 0xFFFFE4E6;

        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        g.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, 0xFF000000);
        g.fill(bx, by, bx + bw, by + bh, border);
        g.fill(bx + 1, by + 1, bx + bw - 1, by + bh - 1, bg);
        g.drawString(font, clipped, bx + (bw - tw) / 2, by + 5, textCol, true);
        g.pose().popPose();
    }

    private void renderTopBar(GuiGraphics g) {
        g.renderItem(new ItemStack(Items.EMERALD), winX + 8, winY + 8);

        TraderRank rank = currentRank();
        String modeKey = "mode.mc_stock_market." + ClientMarketData.adaptiveMode().toLowerCase(Locale.ROOT);
        long curDay = ClientMarketData.marketTick() / MarketEngine.TICKS_PER_DAY;
        long nextEarnDay = ClientMarketData.lastEarningsDay() + ClientMarketData.earningsPeriodDays();
        long earnDaysRem = Math.max(0L, nextEarnDay - curDay);

        double totalPnl = ClientMarketData.realizedPnl() + ClientMarketData.unrealizedPnl();
        int pnlColor = priceColorLight(totalPnl);

        Component line1 = Component.translatable("gui.mc_stock_market.hud.summary",
                String.format("%.1f", ClientMarketData.balance()),
                String.format("%.1f", ClientMarketData.portfolioValue()),
                String.format("%+.1f", totalPnl));
        g.drawString(this.font, line1, winX + 27, winY + 7, pnlColor, true);

        boolean pulse = ((System.currentTimeMillis() / 900L) % 2L) == 0L;
        boolean mOpen = ClientMarketData.marketOpen();
        long remSec = ClientMarketData.ticksToTransition() / 20L;
        String mmss = String.format("%d:%02d", remSec / 60L, remSec % 60L);
        String statusText = mOpen
                ? Component.translatable("gui.mc_stock_market.hud.market_open", mmss).getString()
                : Component.translatable("gui.mc_stock_market.hud.market_closed", mmss).getString();
        String cleanRank = stripFormatting(Component.translatable(rank.getTranslationKey()).getString());
        String rightMeta = String.format("D%d [%s] %s",
                ClientMarketData.tradingDayCount(), cleanRank, Component.translatable(modeKey).getString());
        int metaW = this.font.width(rightMeta);
        int statusW = this.font.width(statusText);
        int metaX = winX + winW - metaW - 10;
        g.drawString(this.font, rightMeta, metaX, winY + 7, GOLD, true);
        int statusCol = mOpen ? (pulse ? LIVE_GREEN_BRIGHT : LIVE_GREEN_SOFT) : (pulse ? 0xFFFBBF24 : 0xFFD97706);
        g.drawString(this.font, statusText, metaX - statusW - 6, winY + 7, statusCol, true);

        if (ClientMarketData.breakerRemaining() > 0) {
            g.drawString(this.font, Component.translatable("gui.mc_stock_market.breaker_banner",
                    ClientMarketData.breakerRemaining()), winX + 27, winY + 18, 0xFFFF6B6B, true);
        } else if (!mOpen) {
            g.drawString(this.font, Component.translatable("gui.mc_stock_market.hud.night_closed_hint"),
                    winX + 27, winY + 18, 0xFFFBBF24, true);
        } else if (ClientMarketData.loanTotalDebt() > 0.01) {
            int col = ClientMarketData.loanOverdue() ? 0xFFFF5555 : 0xFFFFB84D;
            Component debtText = Component.translatable(
                    ClientMarketData.loanOverdue() ? "gui.mc_stock_market.hud.debt_overdue" : "gui.mc_stock_market.hud.debt",
                    String.format("%.1f", ClientMarketData.loanTotalDebt()));
            g.drawString(this.font, debtText, winX + 27, winY + 18, col, true);
        } else {
            String hot = ClientMarketData.hotStock();
            Component sub = (hot != null && !hot.isBlank())
                    ? Component.translatable("gui.mc_stock_market.hud.hot_sector", hot, earnDaysRem)
                    : Component.translatable("gui.mc_stock_market.subtitle", ClientMarketData.cycleCount());
            g.drawString(this.font, sub, winX + 27, winY + 18, TEXT_MUTED, true);
        }
    }

    private ClientMarketData.StockEntry renderStockList(GuiGraphics g, int mouseX, int mouseY) {
        int listTop = winY + topBarH + 6;
        List<ClientMarketData.StockEntry> stocks = ClientMarketData.stocks();
        int rowH = stockListRowHeight(stocks.size());
        ClientMarketData.StockEntry hoveredEntry = null;
        String hotStock = ClientMarketData.hotStock();

        for (int i = 0; i < stocks.size(); i++) {
            ClientMarketData.StockEntry s = stocks.get(i);
            int ry = listTop + i * rowH;
            int rx = winX + 7;
            int rw = leftW - 8;
            int rh = rowH - 2;
            boolean selected = (i == selectedStockIdx);
            boolean hovered = mouseX >= rx && mouseX < rx + rw && mouseY >= ry && mouseY < ry + rh;
            if (hovered) hoveredEntry = s;

            int fill = selected ? 0xFF3E5A47 : (hovered ? 0xFFD6D6D6 : MC_BG);
            int hi = selected ? 0xFF6FA37E : MC_HI;
            int sh = selected ? 0xFF233629 : MC_SH;
            drawMcButtonPlate(g, rx, ry, rw, rh, fill, hi, sh, selected ? GOLD : MC_OUTLINE);

            int iconX = rx + 3;
            int iconY = ry + Math.max(1, (rh - 16) / 2);
            if (rh >= 20) {
                drawMcSlot(g, iconX - 1, iconY - 1);
                g.renderItem(stockIcon(s.code()), iconX, iconY);
            }

            int textX = (rh >= 20) ? (rx + 23) : (rx + 4);
            int mainCol = selected ? TEXT_LIGHT : MC_INK;
            int subCol = selected ? 0xFFD4E5D9 : MC_INK_DIM;
            boolean shadow = selected;

            boolean isHot = s.code().equalsIgnoreCase(hotStock);
            String label = (s.st() ? "[ST]" : "") + s.code() + (isHot ? "★" : "");
            int lblCol = s.st() ? (selected ? 0xFFFF6B6B : 0xFFB02020) : (isHot && selected ? GOLD : mainCol);
            g.drawString(this.font, label, textX, ry + 3, lblCol, shadow);

            double pct = s.changePct() * 100.0;
            int chgCol = selected ? priceColorLight(pct) : priceColorOnStone(pct);
            String priceStr = String.format("%.2f", s.price());
            g.drawString(this.font, priceStr, rx + rw - 4 - this.font.width(priceStr), ry + 3, mainCol, shadow);

            if (rowH >= 24) {
                String nameStr = Component.translatable("stock.mc_stock_market." + s.code().toLowerCase(Locale.ROOT) + ".name").getString();
                String pctStr = String.format("%+.2f%%", pct);
                int pctW = this.font.width(pctStr);
                int maxNameW = Math.max(16, (rx + rw - 6 - pctW) - textX);
                nameStr = this.font.plainSubstrByWidth(nameStr, maxNameW);
                g.drawString(this.font, nameStr, textX, ry + rh - 10, subCol, shadow);
                g.drawString(this.font, pctStr, rx + rw - 4 - pctW, ry + rh - 10, chgCol, shadow);
            }
        }
        return hoveredEntry;
    }

    private void renderStockTooltip(GuiGraphics g, ClientMarketData.StockEntry s, int mouseX, int mouseY) {
        String codeLower = s.code().toLowerCase(Locale.ROOT);
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal(s.code() + " - ")
                .append(Component.translatable("stock.mc_stock_market." + codeLower + ".name")));
        lines.add(Component.translatable("gui.mc_stock_market.hud.spot_hold",
                s.shares(), s.unlocked(),
                String.format("%.2f", s.avgCost()),
                String.format("%+.2f", (s.price() - s.avgCost()) * s.shares())));
        lines.add(Component.translatable("stock.mc_stock_market." + codeLower + ".buff"));
        g.renderComponentTooltip(this.font, lines, mouseX, mouseY);
    }

    private List<Component> renderChartPanel(GuiGraphics g, int mouseX, int mouseY) {
        ClientMarketData.StockEntry s = selectedStock();
        if (s == null) return null;

        String name = Component.translatable("stock.mc_stock_market." + s.code().toLowerCase(Locale.ROOT) + ".name").getString();
        String title = (s.st() ? "[ST] " : "") + s.code() + " " + name + " " + String.format("%.2f CR (%+.2f%%)", s.price(), s.changePct() * 100.0);
        List<ClientMarketData.CandlePoint> candles = s.candles();
        double changePct = s.changePct() * 100.0;

        g.renderItem(stockIcon(s.code()), rightX + 4, chartY + 2);
        int maxTitleW = Math.max(60, rightW - 148);
        String clippedTitle = this.font.plainSubstrByWidth(title, maxTitleW);
        g.drawString(this.font, clippedTitle, rightX + 23, chartY + 6, priceColorOnStone(changePct), false);

        return renderDenseCandles(g, this.font, candles, plotX, plotY, plotW, plotH, rightX + 3,
                candlestickMode, showMa5 && currentRank().isUnlockMa5(), showMa10 && currentRank().isUnlockMa10(),
                priceColorLight(changePct), mouseX, mouseY);
    }

    static List<Component> renderDenseCandles(GuiGraphics g, Font font,
                                              List<ClientMarketData.CandlePoint> candles,
                                              int plotX, int plotY, int plotW, int plotH, int labelX,
                                              boolean candlestickMode, boolean showMa5, boolean showMa10,
                                              int lineColor, int mouseX, int mouseY) {
        if (candles == null || candles.isEmpty()) return null;

        int n = Math.min(candles.size(), CHART_SLOTS);
        List<ClientMarketData.CandlePoint> visible = candles.size() > CHART_SLOTS
                ? candles.subList(candles.size() - CHART_SLOTS, candles.size())
                : candles;

        double minV = Double.MAX_VALUE;
        double maxV = -Double.MAX_VALUE;
        for (ClientMarketData.CandlePoint c : visible) {
            minV = Math.min(minV, Math.min(c.low(), Math.min(c.open(), c.close())));
            maxV = Math.max(maxV, Math.max(c.high(), Math.max(c.open(), c.close())));
        }
        if (maxV - minV < 0.4) {
            double mid = (maxV + minV) / 2.0;
            minV = mid - 0.4;
            maxV = mid + 0.4;
        }
        double pad = (maxV - minV) * 0.08;
        minV -= pad;
        maxV += pad;

        int gridSteps = plotH >= 60 ? 3 : 2;
        for (int i = 0; i <= gridSteps; i++) {
            int gy = plotY + (plotH * i) / gridSteps;
            g.fill(plotX, gy, plotX + plotW, gy + 1, 0x26FFFFFF);
            double val = maxV - (maxV - minV) * i / (double) gridSteps;
            int lblY = Math.max(plotY, Math.min(plotY + plotH - 8, gy - 4));
            g.drawString(font, String.format("%.1f", val), labelX, lblY, MC_INK, false);
        }

        double stepX = (double) plotW / CHART_SLOTS;
        int startSlot = CHART_SLOTS - n;
        int hoveredIdx = -1;
        if (mouseX >= plotX && mouseX < plotX + plotW && mouseY >= plotY && mouseY < plotY + plotH) {
            int slot = (int) ((mouseX - plotX) / stepX);
            if (slot >= startSlot && slot < CHART_SLOTS) {
                hoveredIdx = slot - startSlot;
            }
        }

        if (candlestickMode) {
            int barW = Math.max(2, Math.min(6, (int) Math.floor(stepX * 0.68)));
            for (int i = 0; i < n; i++) {
                ClientMarketData.CandlePoint c = visible.get(i);
                int cx = plotX + (int) ((startSlot + i + 0.5) * stepX);
                int yHigh = mapY(c.high(), minV, maxV, plotY, plotH);
                int yLow = mapY(c.low(), minV, maxV, plotY, plotH);
                int yOpen = mapY(c.open(), minV, maxV, plotY, plotH);
                int yClose = mapY(c.close(), minV, maxV, plotY, plotH);
                int col = priceColorLightStatic(c.close() - c.open());

                if (i == hoveredIdx) g.fill(cx, plotY, cx + 1, plotY + plotH, 0x55FFFFFF);
                g.fill(cx, Math.min(yHigh, yLow), cx + 1, Math.max(yHigh, yLow) + 1, col);
                int top = Math.min(yOpen, yClose);
                int bot = Math.max(yOpen, yClose);
                if (bot == top) bot = top + 1;
                g.fill(cx - barW / 2, top, cx - barW / 2 + barW, bot + 1, col);
            }
        } else {
            for (int i = 1; i < n; i++) {
                int x1 = plotX + (int) ((startSlot + i - 0.5) * stepX);
                int y1 = mapY(visible.get(i - 1).close(), minV, maxV, plotY, plotH);
                int x2 = plotX + (int) ((startSlot + i + 0.5) * stepX);
                int y2 = mapY(visible.get(i).close(), minV, maxV, plotY, plotH);
                drawLine(g, x1, y1, x2, y2, lineColor);
            }
            if (hoveredIdx >= 0) {
                int cx = plotX + (int) ((startSlot + hoveredIdx + 0.5) * stepX);
                int cy = mapY(visible.get(hoveredIdx).close(), minV, maxV, plotY, plotH);
                g.fill(cx, plotY, cx + 1, plotY + plotH, 0x55FFFFFF);
                g.fill(cx - 2, cy - 2, cx + 3, cy + 3, GOLD);
            }
        }

        if (showMa5) {
            drawMovingAverageDense(g, visible, 5, startSlot, minV, maxV, plotX, plotY, plotH, stepX, GOLD);
        }
        if (showMa10) {
            drawMovingAverageDense(g, visible, 10, startSlot, minV, maxV, plotX, plotY, plotH, stepX, 0xFF38BDF8);
        }

        if (hoveredIdx >= 0) {
            ClientMarketData.CandlePoint hc = visible.get(hoveredIdx);
            return List.of(Component.translatable("gui.mc_stock_market.hud.candle_tip",
                    String.format("%.2f", hc.open()),
                    String.format("%.2f", hc.high()),
                    String.format("%.2f", hc.low()),
                    String.format("%.2f", hc.close())));
        }
        return null;
    }

    private static void drawMovingAverageDense(GuiGraphics g, List<ClientMarketData.CandlePoint> candles, int period,
                                               int startSlot, double minV, double maxV,
                                               int plotX, int plotY, int plotH, double stepX, int color) {
        double sum = 0.0;
        int prevX = -1, prevY = -1;
        for (int i = 0; i < candles.size(); i++) {
            sum += candles.get(i).close();
            if (i >= period) sum -= candles.get(i - period).close();
            double avg = sum / Math.min(i + 1, period);
            int x = plotX + (int) ((startSlot + i + 0.5) * stepX);
            int y = mapY(avg, minV, maxV, plotY, plotH);
            if (prevX >= 0) drawLine(g, prevX, prevY, x, y, color);
            prevX = x;
            prevY = y;
        }
    }

    private void renderActionPanel(GuiGraphics g) {
        int bodyY = bodyTop();
        switch (activeTab) {
            case TAB_TRADE -> renderTradeBody(g, bodyY);
            case TAB_ORDERS -> renderOrdersBody(g, bodyY);
            case TAB_PERKS -> renderPerksBody(g, bodyY);
            case TAB_HISTORY -> renderHistoryBody(g, bodyY);
            case TAB_OPTIONS -> renderOptionsBody(g, bodyY);
        }
    }

    private void renderOptionsBody(GuiGraphics g, int bodyY) {
        ClientMarketData.StockEntry s = selectedStock();
        if (s == null) return;
        double delta = optionDeltaPct();
        double strike = optionCall ? s.price() * (1.0 + delta) : s.price() * (1.0 - delta);
        double prem = parseOptionPremium();
        double mult = optionMultiplier();
        double payout = prem * mult;

        Component topLine = Component.translatable("gui.mc_stock_market.opt.header",
                s.code(), String.format("%.2f", s.price()), ClientMarketData.options().size());
        g.drawString(this.font, this.font.plainSubstrByWidth(topLine.getString(), rightW - 14),
                rightX + 8, bodyY + 3, GOLD, true);

        g.drawString(this.font, Component.translatable("gui.mc_stock_market.opt.prem_lbl"),
                rightX + 6, bodyY + 38, MC_INK, false);

        Component strikeLine = Component.translatable(
                optionCall ? "gui.mc_stock_market.opt.preview_call" : "gui.mc_stock_market.opt.preview_put",
                String.format("%.2f", strike),
                String.format("%.1fx", mult),
                String.format("%.1f", payout));
        g.drawString(this.font, this.font.plainSubstrByWidth(strikeLine.getString(), rightW - 16),
                rightX + 8, bodyY + 56, optionCall ? LIVE_GREEN_BRIGHT : 0xFFFF7A7A, true);

        Component safeNote = Component.translatable("gui.mc_stock_market.opt.safe_note",
                String.format("%.0f", prem));
        g.drawString(this.font, this.font.plainSubstrByWidth(safeNote.getString(), rightW - 16),
                rightX + 8, bodyY + 67, TEXT_MUTED, true);
    }

    private void renderTradeBody(GuiGraphics g, int bodyY) {
        ClientMarketData.StockEntry s = selectedStock();
        if (s == null) return;
        double pnl = (s.price() - s.avgCost()) * s.shares();

        if (ClientMarketData.penaltyRemTicks() > 0) {
            g.drawString(this.font, Component.translatable("gui.mc_stock_market.sec_penalty_warn",
                    ClientMarketData.penaltyRemTicks() / 20L), rightX + 8, bodyY + 3, 0xFFFF6B6B, true);
        } else {
            Component hold = Component.translatable("gui.mc_stock_market.hud.spot_hold",
                    s.shares(), s.unlocked(),
                    String.format("%.2f", s.avgCost()),
                    String.format("%+.2f", pnl));
            g.drawString(this.font, this.font.plainSubstrByWidth(hold.getString(), rightW - 74),
                    rightX + 8, bodyY + 3, priceColorLight(pnl), true);

            int openContracts = ClientMarketData.leveragedPositions().size()
                    + ClientMarketData.fxPositions().size()
                    + ClientMarketData.options().size();
            if (openContracts > 0) {
                Component cBadge = Component.translatable("gui.mc_stock_market.trade.contracts_hint", openContracts);
                g.drawString(this.font, cBadge, rightX + rightW - 8 - this.font.width(cBadge), bodyY + 3, GOLD, true);
            }
        }

        g.drawString(this.font, Component.translatable("gui.mc_stock_market.trade.qty_lbl"),
                rightX + 6, bodyY + 37, MC_INK, false);

        int qty = parseTradeQty();
        double notional = s.price() * qty;
        double fee = notional * 0.0015;
        int maxLev = currentRank().getMaxLeverage();
        if (!tradeShort && selectedLeverage == 1) {
            double total = notional + fee;
            Component prev = Component.translatable("gui.mc_stock_market.trade.preview_spot",
                    qty, String.format("%.2f", total), String.format("%.2f", fee));
            g.drawString(this.font, this.font.plainSubstrByWidth(prev.getString(), rightW - 12),
                    rightX + 6, bodyY + 52,
                    total > ClientMarketData.balance() ? 0xFFB81D1D : MC_INK, false);
        } else {
            double margin = notional / Math.max(1, selectedLeverage);
            double totalReq = margin + fee;
            int col = selectedLeverage > maxLev ? 0xFFB81D1D : (tradeShort ? 0xFF7B2CBF : 0xFF155E75);
            Component prev = (selectedLeverage > maxLev)
                    ? Component.translatable("gui.mc_stock_market.trade.lev_locked_hint", maxLev)
                    : Component.translatable("gui.mc_stock_market.trade.preview_margin",
                    selectedLeverage, String.format("%.2f", margin), String.format("%.2f", totalReq));
            g.drawString(this.font, this.font.plainSubstrByWidth(prev.getString(), rightW - 12),
                    rightX + 6, bodyY + 52, col, false);
        }
    }

    private void renderOrdersBody(GuiGraphics g, int bodyY) {
        ClientMarketData.StockEntry s = selectedStock();
        String code = s != null ? s.code() : "-";
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.orders.header",
                code, ClientMarketData.orders().size()), rightX + 6, bodyY + 1, MC_INK, false);

        List<ClientMarketData.OrderEntry> orders = ClientMarketData.orders();
        if (orders.isEmpty()) {
            g.drawString(this.font, Component.translatable("gui.mc_stock_market.orders.empty"), rightX + 8, bodyY + 35, TEXT_MUTED, true);
        } else {
            int maxShow = Math.max(2, Math.min(3, (bodyHeight() - 32) / 17));
            for (int i = 0; i < Math.min(maxShow, orders.size()); i++) {
                ClientMarketData.OrderEntry o = orders.get(i);
                String line = String.format("%s %s x%d @ %.2f CR", o.code(), o.type(), o.shares(), o.target());
                g.drawString(this.font, line, rightX + 8, bodyY + 33 + i * 17, TEXT_LIGHT, true);
            }
        }
    }

    private void renderPerksBody(GuiGraphics g, int bodyY) {
        ClientMarketData.StockEntry s = selectedStock();
        if (s == null) return;
        String buffKey = "stock.mc_stock_market." + s.code().toLowerCase(Locale.ROOT) + ".buff";

        Component status = Component.translatable(s.major()
                ? "gui.mc_stock_market.hud.status_active" : "gui.mc_stock_market.hud.status_locked");
        boolean superBull = "ETF".equalsIgnoreCase(s.code()) ? s.price() >= 135.0 : s.price() >= 140.0;
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.perks.selected", s.code(), status),
                rightX + 8, bodyY + 3, s.major() ? GOLD : TEXT_MUTED, true);
        if (superBull) {
            Component sb = Component.translatable("gui.mc_stock_market.perks.super_bull");
            g.drawString(this.font, sb, rightX + rightW - 8 - this.font.width(sb), bodyY + 3, LIVE_GREEN_BRIGHT, true);
        }
        String buffStr = this.font.plainSubstrByWidth(Component.translatable(buffKey).getString(), rightW - 16);
        g.drawString(this.font, buffStr, rightX + 8, bodyY + 14, TEXT_LIGHT, true);

        if ("ETF".equalsIgnoreCase(s.code())) {
            g.drawString(this.font, this.font.plainSubstrByWidth(Component.translatable("gui.mc_stock_market.supply.etf_note").getString(), rightW - 16),
                    rightX + 8, bodyY + 34, GOLD, true);
            g.drawString(this.font, this.font.plainSubstrByWidth(Component.translatable("gui.mc_stock_market.supply.etf_sub").getString(), rightW - 16),
                    rightX + 8, bodyY + 46, TEXT_MUTED, true);
        } else {
            ItemStack supplyIcon = supplyItemIcon(s.code());
            drawMcSlot(g, rightX + 8, bodyY + 37);
            g.renderItem(supplyIcon, rightX + 9, bodyY + 38);

            int textX = rightX + 30;
            int maxW = rightW - 98;
            boolean hasEnough = s.supplyHave() >= s.supplyReq();
            Component line1 = Component.translatable("gui.mc_stock_market.supply.header",
                    s.supplyReq(), supplyIcon.getHoverName(), s.supplyHave());
            g.drawString(this.font, this.font.plainSubstrByWidth(line1.getString(), maxW),
                    textX, bodyY + 32, hasEnough ? LIVE_GREEN_BRIGHT : TEXT_LIGHT, true);

            Component line2 = Component.translatable("gui.mc_stock_market.supply.reward",
                    String.format("%.0f", s.supplyReward()));
            g.drawString(this.font, this.font.plainSubstrByWidth(line2.getString(), maxW),
                    textX, bodyY + 42, GOLD, true);

            Component line3 = Component.translatable("gui.mc_stock_market.supply.quota",
                    s.supplyUsed(), s.supplyMax());
            g.drawString(this.font, this.font.plainSubstrByWidth(line3.getString(), maxW),
                    textX, bodyY + 52, s.supplyUsed() >= s.supplyMax() ? 0xFFFF6B6B : TEXT_MUTED, true);
        }

        int certY = bodyY + Math.min(65, bodyHeight() - 18);
        drawMcSlot(g, rightX + 6, certY);
        g.renderItem(new ItemStack(ModItems.STOCK_CERTIFICATE.get()), rightX + 7, certY + 1);
    }

    private void renderHistoryBody(GuiGraphics g, int bodyY) {
        List<ClientMarketData.TradeEntry> trades = ClientMarketData.trades();
        if (trades.isEmpty()) {
            g.drawString(this.font, Component.translatable("gui.mc_stock_market.history.empty"),
                    rightX + 8, bodyY + 8, TEXT_MUTED, true);
            return;
        }
        int visibleCap = Math.max(1, (bodyHeight() - 8) / 11);
        int maxRows = Math.min(trades.size(), visibleCap);
        for (int i = 0; i < maxRows; i++) {
            ClientMarketData.TradeEntry t = trades.get(i);
            String line = String.format("%-7s %-6s x%-3d @%6.1f | %7.1f CR %s",
                    t.action(), t.symbol(), t.qty(), t.price(), t.total(),
                    Math.abs(t.pnl()) > 0.01 ? String.format("(%+.1f)", t.pnl()) : "");
            g.drawString(this.font, this.font.plainSubstrByWidth(line, rightW - 16),
                    rightX + 8, bodyY + 4 + i * 11,
                    Math.abs(t.pnl()) > 0.01 ? priceColorLight(t.pnl()) : TEXT_LIGHT, true);
        }
    }

    private void renderTickerBar(GuiGraphics g) {
        int ty = winY + winH - tickerH - 3;
        g.renderItem(new ItemStack(Items.BELL), winX + 8, ty + 1);

        List<String> feed = ClientMarketData.headlines();
        String hl;
        if (feed.isEmpty()) {
            hl = Component.translatable("gui.mc_stock_market.default_headline").getString();
        } else {
            int idx = (int) ((System.currentTimeMillis() / 4000L) % feed.size());
            String prefix = feed.size() > 1 ? String.format("[%d/%d] ", idx + 1, feed.size()) : "";
            hl = prefix + feed.get(idx);
        }
        String clipped = this.font.plainSubstrByWidth(hl, winW - 36);
        g.drawString(this.font, clipped, winX + 27, ty + 5, GOLD, true);
    }

    // ==================== Shared Top 6 Mode Switcher Tabs & MC UI Primitives ====================

    private static int topModeTabWidth(int winW) {
        return Math.min(84, Math.max(58, (winW - 12 - MODE_TAB_GAP * 5) / 6));
    }

    /**
     * Top Creative-Inventory style Mode Tabs (6 Dedicated Tabs!):
     * 0 = Stock Exchange | 1 = Central Bank FX | 2 = Commercial Loans | 3 = Positions | 4 = Relics | 5 = Daily
     */
    static void renderTopModeTabs(GuiGraphics g, Font font, int winX, int winY, int winW,
                                  int activeMode, int mouseX, int mouseY) {
        int openContracts = ClientMarketData.leveragedPositions().size()
                + ClientMarketData.fxPositions().size()
                + ClientMarketData.options().size();
        Component[] labels = {
                Component.translatable("gui.mc_stock_market.mode.exchange"),
                Component.translatable("gui.mc_stock_market.mode.fx"),
                Component.translatable("gui.mc_stock_market.mode.loan"),
                openContracts > 0
                        ? Component.translatable("gui.mc_stock_market.mode.positions_n", openContracts)
                        : Component.translatable("gui.mc_stock_market.mode.positions"),
                Component.translatable("gui.mc_stock_market.btn_relic_bar"),
                Component.translatable("gui.mc_stock_market.btn_daily_news")
        };
        ItemStack[] icons = {
                new ItemStack(ModItems.STOCK_CERTIFICATE.get()),
                new ItemStack(Items.EMERALD),
                new ItemStack(Items.GOLD_INGOT),
                new ItemStack(Items.CHEST),
                new ItemStack(ModItems.GOLDEN_ABACUS.get()),
                new ItemStack(ModItems.DAILY_NEWSPAPER.get())
        };
        int tabW = topModeTabWidth(winW);
        for (int i = 0; i < 6; i++) {
            int tx = winX + 6 + i * (tabW + MODE_TAB_GAP);
            boolean active = (i == activeMode);
            int ty = active ? winY - 19 : winY - 16;
            int th = active ? 22 : 17;
            boolean hovered = mouseX >= tx && mouseX < tx + tabW && mouseY >= ty && mouseY <= winY;

            int fill = active ? MC_BG : (hovered ? 0xFFB0B0B0 : 0xFF8B8B8B);
            int hi = active ? MC_HI : 0xFFCCCCCC;
            int sh = active ? MC_SH : 0xFF444444;

            g.fill(tx + 1, ty, tx + tabW - 1, ty + th, MC_OUTLINE);
            g.fill(tx, ty + 1, tx + tabW, ty + th, MC_OUTLINE);
            g.fill(tx + 1, ty + 1, tx + tabW - 1, ty + th, fill);
            g.fill(tx + 1, ty + 1, tx + tabW - 1, ty + 2, hi);
            g.fill(tx + 1, ty + 1, tx + 2, ty + th, hi);
            g.fill(tx + tabW - 2, ty + 2, tx + tabW - 1, ty + th, sh);

            g.renderItem(icons[i], tx + 3, ty + (active ? 2 : 1));
            String clipped = font.plainSubstrByWidth(labels[i].getString(), Math.max(16, tabW - 22));
            g.drawString(font, clipped, tx + 20, ty + (active ? 6 : 5), active ? MC_INK : 0xFFF0F0F0, !active);
        }
    }

    static int hitTestTopModeTabs(int winX, int winY, int winW, double mouseX, double mouseY) {
        if (mouseY < winY - 20 || mouseY > winY) return -1;
        int tabW = topModeTabWidth(winW);
        for (int i = 0; i < 6; i++) {
            int tx = winX + 6 + i * (tabW + MODE_TAB_GAP);
            if (mouseX >= tx && mouseX < tx + tabW) return i;
        }
        return -1;
    }

    static boolean handleTopModeTabClick(int modeClicked) {
        playClickSound();
        switch (modeClicked) {
            case 0 -> Minecraft.getInstance().setScreen(new StockMarketScreen(0));
            case 1 -> Minecraft.getInstance().setScreen(new FxScreen());
            case 2 -> Minecraft.getInstance().setScreen(new LoanScreen());
            case 3 -> Minecraft.getInstance().setScreen(new PositionsScreen());
            case 4 -> PacketDistributor.sendToServer(new TradeActionPayload("OPEN_RELIC_BAR", "", 0, 0.0, 0));
            case 5 -> PacketDistributor.sendToServer(new TradeActionPayload("OPEN_NEWSPAPER", "", 0, 0.0, 0));
            default -> { return false; }
        }
        return true;
    }

    static String stripFormatting(String s) {
        if (s == null) return "";
        return s.replaceAll("§.", "");
    }

    static void drawMcWindow(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x + 2, y, x + w - 2, y + h, MC_OUTLINE);
        g.fill(x, y + 2, x + w, y + h - 2, MC_OUTLINE);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, MC_OUTLINE);

        g.fill(x + 2, y + 1, x + w - 2, y + h - 1, MC_BG);
        g.fill(x + 1, y + 2, x + w - 1, y + h - 2, MC_BG);

        g.fill(x + 2, y + 1, x + w - 3, y + 3, MC_HI);
        g.fill(x + 1, y + 2, x + 3, y + h - 3, MC_HI);

        g.fill(x + 3, y + h - 3, x + w - 2, y + h - 1, MC_SH);
        g.fill(x + w - 3, y + 3, x + w - 1, y + h - 2, MC_SH);
    }

    static void drawMcRecessed(GuiGraphics g, int x, int y, int w, int h, int fill) {
        g.fill(x, y, x + w - 1, y + 1, MC_SLOT_DARK);
        g.fill(x, y, x + 1, y + h - 1, MC_SLOT_DARK);
        g.fill(x + 1, y + h - 1, x + w, y + h, MC_HI);
        g.fill(x + w - 1, y + 1, x + w, y + h, MC_HI);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    static void drawMcSlot(GuiGraphics g, int x, int y) {
        drawMcRecessed(g, x, y, 18, 18, MC_SLOT_BG);
    }

    static void drawMcButtonPlate(GuiGraphics g, int x, int y, int w, int h,
                                  int fill, int hi, int sh, int border) {
        g.fill(x, y, x + w, y + h, border);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, hi);
        g.fill(x + 1, y + 1, x + 2, y + h - 1, hi);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, sh);
        g.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, sh);
    }

    static void drawMcXpBar(GuiGraphics g, int x, int y, int w, int h, double progress, int fillCol) {
        g.fill(x, y, x + w, y + h, 0xFF000000);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF1D241C);
        int fillW = (int) Math.round((w - 2) * Math.max(0.0, Math.min(1.0, progress)));
        if (fillW > 0) {
            g.fill(x + 1, y + 1, x + 1 + fillW, y + h - 1, fillCol);
            g.fill(x + 1, y + 1, x + 1 + fillW, y + 2, 0x66FFFFFF);
        }
        for (int i = 1; i < 5; i++) {
            int nx = x + (w * i) / 5;
            g.fill(nx, y + 1, nx + 1, y + h - 1, 0x55000000);
        }
    }

    private static ItemStack stockIcon(String code) {
        return switch (code.toUpperCase(Locale.ROOT)) {
            case "DSM" -> new ItemStack(Items.DEEPSLATE_DIAMOND_ORE);
            case "IGS" -> new ItemStack(Items.IRON_BLOCK);
            case "BKC" -> new ItemStack(Items.BRICKS);
            case "EEX" -> new ItemStack(Items.ENDER_PEARL);
            case "VAG" -> new ItemStack(Items.GOLDEN_CARROT);
            case "RST" -> new ItemStack(Items.REDSTONE_BLOCK);
            default -> new ItemStack(ModItems.STOCK_CERTIFICATE.get());
        };
    }

    private static ItemStack supplyItemIcon(String code) {
        return switch (code.toUpperCase(Locale.ROOT)) {
            case "DSM" -> new ItemStack(Items.IRON_INGOT);
            case "IGS" -> new ItemStack(Items.ARROW);
            case "BKC" -> new ItemStack(Items.STONE_BRICKS);
            case "EEX" -> new ItemStack(Items.ENDER_PEARL);
            case "VAG" -> new ItemStack(Items.WHEAT);
            case "RST" -> new ItemStack(Items.REDSTONE_BLOCK);
            default -> new ItemStack(Items.EMERALD);
        };
    }

    private ClientMarketData.StockEntry selectedStock() {
        List<ClientMarketData.StockEntry> stocks = ClientMarketData.stocks();
        if (stocks.isEmpty()) return null;
        if (selectedStockIdx >= stocks.size()) selectedStockIdx = 0;
        return stocks.get(selectedStockIdx);
    }

    private TraderRank currentRank() {
        TraderRank[] ranks = TraderRank.values();
        int idx = Math.max(0, Math.min(ranks.length - 1, ClientMarketData.rankOrdinal()));
        return ranks[idx];
    }

    static int priceColorLightStatic(double delta) {
        if (Math.abs(delta) < 1e-6) return TEXT_LIGHT;
        boolean cn = ClientMarketData.cnColors();
        int upColor = cn ? 0xFFFF5E5E : 0xFF4ADE80;
        int downColor = cn ? 0xFF4ADE80 : 0xFFFF5E5E;
        return delta > 0 ? upColor : downColor;
    }

    private int priceColorLight(double delta) {
        return priceColorLightStatic(delta);
    }

    private int priceColorOnStone(double delta) {
        if (Math.abs(delta) < 1e-6) return MC_INK;
        boolean cn = ClientMarketData.cnColors();
        int upColor = cn ? 0xFFB81D1D : 0xFF137333;
        int downColor = cn ? 0xFF137333 : 0xFFB81D1D;
        return delta > 0 ? upColor : downColor;
    }

    static int mapY(double val, double minV, double maxV, int plotY, int plotH) {
        double norm = (val - minV) / Math.max(1e-6, maxV - minV);
        norm = Math.max(0.0, Math.min(1.0, norm));
        return plotY + plotH - 2 - (int) Math.round(norm * (plotH - 4));
    }

    static void drawLine(GuiGraphics g, int x0, int y0, int x1, int y1, int color) {
        int dx = Math.abs(x1 - x0);
        int dy = Math.abs(y1 - y0);
        int sx = x0 < x1 ? 1 : -1;
        int sy = y0 < y1 ? 1 : -1;
        int err = dx - dy;
        while (true) {
            g.fill(x0, y0, x0 + 1, y0 + 1, color);
            if (x0 == x1 && y0 == y1) break;
            int e2 = 2 * err;
            if (e2 > -dy) { err -= dy; x0 += sx; }
            if (e2 < dx) { err += dx; y0 += sy; }
        }
    }
}
