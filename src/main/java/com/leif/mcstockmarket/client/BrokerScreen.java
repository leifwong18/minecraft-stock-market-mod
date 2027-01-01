package com.leif.mcstockmarket.client;

import com.leif.mcstockmarket.network.TradeActionPayload;
import com.leif.mcstockmarket.registry.ModItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Brand-New Standalone Securities Broker Counter Screen (v1.7.0):
 * - Completely replaces the vanilla Villager trading interface on plain Right-Click!
 * - Clean, focused layout with NO bottom shortcut bar (E / ESC closes cleanly).
 * - Upper Chalkboard: One-click Insider Tip purchase (30 CR or 3 Emeralds) with live result,
 *   70% base / 85% Pocket Watch accuracy badge, cooldown indicator, and exact ETA landing countdown!
 * - Lower Desk: CR Financial Supply Shop + IGS Private Security Iron Golem Hiring!
 */
public class BrokerScreen extends Screen {
    private static final int MC_BG_INNER = StockMarketScreen.MC_BG_INNER;
    private static final int MC_INK = StockMarketScreen.MC_INK;
    private static final int CRT_BAR = StockMarketScreen.CRT_BAR;
    private static final int TEXT_LIGHT = StockMarketScreen.TEXT_LIGHT;
    private static final int TEXT_MUTED = StockMarketScreen.TEXT_MUTED;
    private static final int GOLD = StockMarketScreen.GOLD;
    private static final int LIVE_GREEN = StockMarketScreen.LIVE_GREEN_BRIGHT;

    private record ShopEntry(String id, ItemStack icon, String nameKey, double priceCr) {}

    private final ShopEntry[] shopItems = {
            new ShopEntry("STOCK_PHONE", new ItemStack(ModItems.STOCK_PHONE.get()), "item.mc_stock_market.stock_phone", 180.0),
            new ShopEntry("LED_BOARD", new ItemStack(ModItems.STOCK_LED_BOARD.get()), "block.mc_stock_market.stock_led_board", 120.0),
            new ShopEntry("TERMINAL", new ItemStack(ModItems.STOCK_TERMINAL.get()), "block.mc_stock_market.stock_terminal", 220.0),
            new ShopEntry("VENDING", new ItemStack(ModItems.CR_VENDING_MACHINE.get()), "block.mc_stock_market.cr_vending_machine", 260.0),
            new ShopEntry("ONLINE_SHOP", new ItemStack(ModItems.ONLINE_SHOP_TERMINAL.get()), "item.mc_stock_market.online_shop_terminal", 240.0),
            new ShopEntry("GUIDE_BOOK", new ItemStack(ModItems.STOCK_GUIDE_BOOK.get()), "item.mc_stock_market.stock_guide_book", 15.0),
            new ShopEntry("IGS_CONTRACT", new ItemStack(ModItems.IGS_SECURITY_CONTRACT.get()), "item.mc_stock_market.igs_security_contract", 250.0),
            new ShopEntry("XP_BUNDLE", new ItemStack(Items.EXPERIENCE_BOTTLE, 4), "gui.mc_stock_market.broker.item_xp", 45.0)
    };

    private int winX, winY, winW, winH;
    private int topBarH = 26;
    private int intelY, intelH;
    private int lowerY, lowerH;
    private int shopX, shopW;
    private int secX, secW;

    public BrokerScreen() {
        super(Component.translatable("gui.mc_stock_market.broker.title"));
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
        winW = Math.min(this.width - 14, 456);
        winH = Math.min(this.height - 20, 276);
        winX = (this.width - winW) / 2;
        winY = (this.height - winH) / 2;

        intelY = winY + topBarH + 5;
        intelH = 82;
        lowerY = intelY + intelH + 5;
        lowerH = Math.max(124, winY + winH - 6 - lowerY);

        shopX = winX + 6;
        shopW = (int) ((winW - 16) * 0.64);
        secX = shopX + shopW + 4;
        secW = winW - 16 - shopW;

        rebuildDynamicWidgets();
    }

    private void rebuildDynamicWidgets() {
        this.clearWidgets();

        // 1. One-click Insider Tip buttons inside Intel section
        int btnY = intelY + intelH - 20;
        int btnW = (winW - 26) / 2;
        int cdCycles = ClientMarketData.brokerTipCooldownCycles();
        boolean onCooldown = cdCycles > 0;

        Component crTipLbl = onCooldown
                ? Component.translatable("gui.mc_stock_market.broker.tip_cd",
                Math.max(1, (cdCycles * ClientMarketData.candleTicks()) / 20))
                : Component.translatable("gui.mc_stock_market.broker.buy_tip_cr", 30);
        Button tipCrBtn = Button.builder(crTipLbl, b -> sendAction("BROKER_TIP_CR", "TIP", 1))
                .bounds(winX + 10, btnY, btnW, 15).build();
        tipCrBtn.active = !onCooldown && ClientMarketData.balance() >= 30.0;
        addRenderableWidget(tipCrBtn);

        Component emrTipLbl = onCooldown
                ? Component.translatable("gui.mc_stock_market.broker.tip_cd",
                Math.max(1, (cdCycles * ClientMarketData.candleTicks()) / 20))
                : Component.translatable("gui.mc_stock_market.broker.buy_tip_emr", 3);
        Button tipEmrBtn = Button.builder(emrTipLbl, b -> sendAction("BROKER_TIP_EMR", "TIP", 1))
                .bounds(winX + 16 + btnW, btnY, btnW, 15).build();
        tipEmrBtn.active = !onCooldown && ClientMarketData.invEmerald() >= 3;
        addRenderableWidget(tipEmrBtn);

        // 2. Broker CR Supply Shop buttons (2 columns x 4 rows)
        int cols = 2;
        int cellW = (shopW - 12) / cols;
        int rowH = Math.max(24, (lowerH - 22) / 4);
        for (int i = 0; i < shopItems.length; i++) {
            ShopEntry entry = shopItems[i];
            int col = i % cols;
            int row = i / cols;
            int cx = shopX + 4 + col * (cellW + 4);
            int cy = lowerY + 18 + row * rowH;

            int buyW = 36;
            Button buyBtn = Button.builder(Component.translatable("gui.mc_stock_market.broker.buy_short"),
                    b -> sendAction("BROKER_BUY_ITEM", entry.id(), 1))
                    .bounds(cx + cellW - buyW - 2, cy + 3, buyW, 15).build();
            buyBtn.active = ClientMarketData.balance() + 1e-6 >= entry.priceCr();
            addRenderableWidget(buyBtn);
        }

        // 3. IGS Private Security Hiring buttons (Standard + Elite)
        boolean igsMajor = ClientMarketData.isIgsMajor();
        double stdCost = igsMajor ? 187.5 : 250.0;
        double eliteCost = igsMajor ? 450.0 : 600.0;
        int activeGuards = ClientMarketData.activeIgsGuards();
        boolean canHire = activeGuards < 2;

        int secBtnW = secW - 12;
        Button stdBtn = Button.builder(
                Component.translatable("gui.mc_stock_market.broker.hire_std", String.format("%.0f", stdCost)),
                b -> sendAction("HIRE_IGS_STD", "IGS", 1))
                .bounds(secX + 6, lowerY + 52, secBtnW, 18).build();
        stdBtn.active = canHire && ClientMarketData.balance() + 1e-6 >= stdCost;
        addRenderableWidget(stdBtn);

        Button eliteBtn = Button.builder(
                Component.translatable("gui.mc_stock_market.broker.hire_elite", String.format("%.0f", eliteCost)),
                b -> sendAction("HIRE_IGS_ELITE", "IGS", 1))
                .bounds(secX + 6, lowerY + 94, secBtnW, 18).build();
        eliteBtn.active = canHire && ClientMarketData.balance() + 1e-6 >= eliteCost;
        addRenderableWidget(eliteBtn);
    }

    private void sendAction(String action, String symbol, int qty) {
        PacketDistributor.sendToServer(new TradeActionPayload(action, symbol, qty, 0.0, 0));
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
        super.renderBackground(g, mouseX, mouseY, partialTick);
        StockMarketScreen.drawMcWindow(g, winX, winY, winW, winH);
        StockMarketScreen.drawMcRecessed(g, winX + 5, winY + 5, winW - 10, topBarH - 4, CRT_BAR);

        // Intel Chalkboard container
        StockMarketScreen.drawMcRecessed(g, winX + 5, intelY, winW - 10, intelH, MC_BG_INNER);
        StockMarketScreen.drawMcRecessed(g, winX + 9, intelY + 14, winW - 18, intelH - 38, CRT_BAR);

        // Lower left Supply Shop + Lower right IGS Security
        StockMarketScreen.drawMcRecessed(g, shopX, lowerY, shopW, lowerH, MC_BG_INNER);
        StockMarketScreen.drawMcRecessed(g, secX, lowerY, secW, lowerH, MC_BG_INNER);
        StockMarketScreen.drawMcRecessed(g, secX + 4, lowerY + 16, secW - 8, lowerH - 20, CRT_BAR);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        renderTopHeader(g);
        renderIntelDesk(g);
        renderSupplyShop(g, mouseX, mouseY);
        renderSecurityDesk(g);

        StockMarketScreen.renderFeedbackBanner(g, this.font, winX, winY, winW);
    }

    private void renderTopHeader(GuiGraphics g) {
        g.renderItem(new ItemStack(Items.EMERALD), winX + 8, winY + 8);
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.broker.title"),
                winX + 27, winY + 11, GOLD, true);

        boolean hasWatch = ClientMarketData.hasPocketWatch();
        Component accBadge = Component.translatable(
                hasWatch ? "gui.mc_stock_market.broker.acc_watch" : "gui.mc_stock_market.broker.acc_base");
        Component balStr = Component.translatable("gui.mc_stock_market.broker.wallet",
                String.format("%.1f", ClientMarketData.balance()), ClientMarketData.invEmerald());

        int bw = this.font.width(balStr);
        int aw = this.font.width(accBadge);
        g.drawString(this.font, balStr, winX + winW - bw - 10, winY + 11, TEXT_LIGHT, true);
        g.drawString(this.font, accBadge, winX + winW - bw - aw - 18, winY + 11,
                hasWatch ? 0xFF38BDF8 : TEXT_MUTED, true);
    }

    private void renderIntelDesk(GuiGraphics g) {
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.broker.intel_hdr"),
                winX + 10, intelY + 4, MC_INK, false);

        String tipStock = ClientMarketData.brokerTipStock();
        int etaSec = ClientMarketData.brokerTipEtaSec();
        if (tipStock == null || tipStock.isBlank() || etaSec <= 0) {
            g.drawString(this.font, Component.translatable("gui.mc_stock_market.broker.tip_empty"),
                    winX + 15, intelY + 23, TEXT_MUTED, true);
            g.drawString(this.font, Component.translatable("gui.mc_stock_market.broker.tip_sub"),
                    winX + 15, intelY + 35, 0xFF94A3B8, true);
        } else {
            boolean bull = ClientMarketData.brokerTipBullish();
            boolean isRumor = ClientMarketData.brokerTipIsRumor();
            boolean confirm = ClientMarketData.brokerTipConfirm();
            int dirCol = StockMarketScreen.priceColorLightStatic(bull ? 1.0 : -1.0);

            Component dirComp = Component.translatable(bull
                    ? "msg.mc_stock_market.broker.dir_up" : "msg.mc_stock_market.broker.dir_down");
            Component line1;
            if (isRumor) {
                Component verd = Component.translatable(confirm
                        ? "msg.mc_stock_market.broker.rumor_true" : "msg.mc_stock_market.broker.rumor_false");
                line1 = Component.translatable("gui.mc_stock_market.broker.tip_active_rumor", tipStock, verd, dirComp);
            } else {
                line1 = Component.translatable("gui.mc_stock_market.broker.tip_active_next", tipStock, dirComp);
            }
            g.drawString(this.font, this.font.plainSubstrByWidth(line1.getString(), winW - 30),
                    winX + 15, intelY + 21, dirCol, true);

            Component etaLine = Component.translatable("gui.mc_stock_market.broker.tip_eta",
                    etaSec, ClientMarketData.brokerTipAccuracyPct());
            g.drawString(this.font, this.font.plainSubstrByWidth(etaLine.getString(), winW - 30),
                    winX + 15, intelY + 34, GOLD, true);
        }
    }

    private void renderSupplyShop(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.broker.shop_hdr"),
                shopX + 6, lowerY + 5, MC_INK, false);

        int cols = 2;
        int cellW = (shopW - 12) / cols;
        int rowH = Math.max(24, (lowerH - 22) / 4);
        ItemStack hovered = ItemStack.EMPTY;

        for (int i = 0; i < shopItems.length; i++) {
            ShopEntry entry = shopItems[i];
            int col = i % cols;
            int row = i / cols;
            int cx = shopX + 4 + col * (cellW + 4);
            int cy = lowerY + 18 + row * rowH;

            StockMarketScreen.drawMcRecessed(g, cx, cy, cellW, 21, CRT_BAR);
            StockMarketScreen.drawMcSlot(g, cx + 2, cy + 1);
            g.renderItem(entry.icon(), cx + 3, cy + 2);
            if (entry.icon().getCount() > 1) {
                g.renderItemDecorations(this.font, entry.icon(), cx + 3, cy + 2);
            }

            if (mouseX >= cx + 2 && mouseX <= cx + 20 && mouseY >= cy + 1 && mouseY <= cy + 19) {
                hovered = entry.icon();
            }

            int textX = cx + 22;
            int maxTextW = cellW - 64;
            String name = Component.translatable(entry.nameKey()).getString();
            g.drawString(this.font, this.font.plainSubstrByWidth(name, maxTextW), textX, cy + 2, TEXT_LIGHT, true);
            g.drawString(this.font, String.format("%.0f CR", entry.priceCr()), textX, cy + 11, GOLD, true);
        }

        if (!hovered.isEmpty()) {
            g.renderTooltip(this.font, hovered, mouseX, mouseY);
        }
    }

    private void renderSecurityDesk(GuiGraphics g) {
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.broker.igs_hdr"),
                secX + 6, lowerY + 5, MC_INK, false);

        int rx = secX + 8;
        int maxW = secW - 16;
        int active = ClientMarketData.activeIgsGuards();
        boolean igsMajor = ClientMarketData.isIgsMajor();

        Component countComp = Component.translatable("gui.mc_stock_market.broker.igs_count", active, 2);
        g.drawString(this.font, countComp, rx, lowerY + 21, active >= 2 ? 0xFFFF6B6B : LIVE_GREEN, true);
        if (igsMajor) {
            g.drawString(this.font, this.font.plainSubstrByWidth(
                    Component.translatable("gui.mc_stock_market.broker.igs_discount").getString(), maxW),
                    rx, lowerY + 32, GOLD, true);
        } else {
            g.drawString(this.font, this.font.plainSubstrByWidth(
                    Component.translatable("gui.mc_stock_market.broker.igs_no_discount").getString(), maxW),
                    rx, lowerY + 32, TEXT_MUTED, true);
        }

        g.drawString(this.font, this.font.plainSubstrByWidth(
                Component.translatable("gui.mc_stock_market.broker.igs_std_desc").getString(), maxW),
                rx, lowerY + 42, 0xFF7DD3FC, true);

        g.drawString(this.font, this.font.plainSubstrByWidth(
                Component.translatable("gui.mc_stock_market.broker.igs_elite_desc").getString(), maxW),
                rx, lowerY + 84, GOLD, true);
    }
}
