package com.leif.mcstockmarket.client;

import com.leif.mcstockmarket.core.VendingMarketService;
import com.leif.mcstockmarket.network.TradeActionPayload;
import com.leif.mcstockmarket.registry.ModItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Handheld Online CR Vending Terminal Screen (v1.8.0):
 * - Tab 0: Categorized Online Store (Building / Mining & Tech / Farm & Supply / Rare & Luxury)
 *   Shows live price + modest 5% shipping fee (3-25 CR) + 1 MC-day delivery ETA.
 * - Tab 1: Pending Deliveries — live ETA countdown + 1-click 100% Refund before arrival!
 */
public class OnlineShopScreen extends Screen {
    private static final int MC_INK = StockMarketScreen.MC_INK;
    private static final int CRT_BAR = StockMarketScreen.CRT_BAR;
    private static final int TEXT_LIGHT = StockMarketScreen.TEXT_LIGHT;
    private static final int TEXT_MUTED = StockMarketScreen.TEXT_MUTED;
    private static final int GOLD = StockMarketScreen.GOLD;
    private static final int LIVE_GREEN = StockMarketScreen.LIVE_GREEN_BRIGHT;
    private static final int CYAN = 0xFF38BDF8;

    private static final int TAB_STORE = 0;
    private static final int TAB_ORDERS = 1;
    private static final String[] CATS = {"all", "building", "mining_tech", "farm_supply", "rare_luxury"};

    private int activeTab = TAB_STORE;
    private int selectedCat = 0;
    private int storePage = 0;
    private int ordersPage = 0;

    private int winX, winY, winW, winH;
    private int topBarH = 26;
    private int tabBarY, bodyY, bodyH;

    public OnlineShopScreen() {
        super(Component.translatable("gui.mc_stock_market.online.title"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    public void onDataUpdated() {
        rebuildControls();
    }

    @Override
    protected void init() {
        super.init();
        winW = Math.min(this.width - 12, 468);
        winH = Math.min(this.height - 18, 286);
        winX = (this.width - winW) / 2;
        winY = (this.height - winH) / 2;

        tabBarY = winY + topBarH + 5;
        bodyY = tabBarY + 20;
        bodyH = Math.max(150, winY + winH - 6 - bodyY);
        rebuildControls();
    }

    private List<ClientMarketData.VendingOfferEntry> filteredOffers() {
        List<ClientMarketData.VendingOfferEntry> all = ClientMarketData.vendingSellOffers();
        if (selectedCat == 0) return all;
        String want = CATS[selectedCat];
        List<ClientMarketData.VendingOfferEntry> out = new ArrayList<>();
        for (ClientMarketData.VendingOfferEntry o : all) {
            if (want.equalsIgnoreCase(o.category())) out.add(o);
        }
        return out;
    }

    private int storePerPage() {
        return 8; // 2 columns x 4 rows
    }

    private int ordersPerPage() {
        return Math.max(4, (bodyH - 42) / 26);
    }

    private void rebuildControls() {
        this.clearWidgets();

        // Top 2 Tabs: [Online Store] | [Pending Deliveries (N)]
        int tabW = (winW - 18) / 2;
        Button storeTab = Button.builder(Component.translatable("gui.mc_stock_market.online.tab_store"), b -> {
            activeTab = TAB_STORE;
            rebuildControls();
        }).bounds(winX + 6, tabBarY, tabW, 16).build();
        storeTab.active = (activeTab != TAB_STORE);
        addRenderableWidget(storeTab);

        int pendingCount = ClientMarketData.onlineOrders().size();
        Button ordTab = Button.builder(Component.translatable("gui.mc_stock_market.online.tab_orders", pendingCount), b -> {
            activeTab = TAB_ORDERS;
            rebuildControls();
        }).bounds(winX + 12 + tabW, tabBarY, tabW, 16).build();
        ordTab.active = (activeTab != TAB_ORDERS);
        addRenderableWidget(ordTab);

        if (activeTab == TAB_STORE) {
            buildStoreControls();
        } else {
            buildOrdersControls();
        }
    }

    private void buildStoreControls() {
        // Category pills + page buttons
        int barY = bodyY + 4;
        int catW = 68;
        for (int i = 0; i < CATS.length; i++) {
            final int idx = i;
            String key = (i == 0) ? "gui.mc_stock_market.vending.cat.all" : ("gui.mc_stock_market.vending.cat." + CATS[i]);
            Button cb = Button.builder(Component.translatable(key), b -> {
                selectedCat = idx;
                storePage = 0;
                rebuildControls();
            }).bounds(winX + 10 + i * (catW + 3), barY, catW, 15).build();
            cb.active = (selectedCat != i);
            addRenderableWidget(cb);
        }

        List<ClientMarketData.VendingOfferEntry> offers = filteredOffers();
        int perPage = storePerPage();
        int totalPages = Math.max(1, (offers.size() + perPage - 1) / perPage);
        storePage = Math.max(0, Math.min(storePage, totalPages - 1));

        int navX = winX + winW - 56;
        Button prev = Button.builder(Component.literal("<"), b -> {
            storePage = Math.max(0, storePage - 1);
            rebuildControls();
        }).bounds(navX, barY, 20, 15).build();
        prev.active = storePage > 0;
        addRenderableWidget(prev);

        Button next = Button.builder(Component.literal(">"), b -> {
            storePage = Math.min(totalPages - 1, storePage + 1);
            rebuildControls();
        }).bounds(navX + 24, barY, 20, 15).build();
        next.active = storePage < totalPages - 1;
        addRenderableWidget(next);

        // 2-column x 4-row grid of offers with Order button
        int gridY = barY + 22;
        int cellW = (winW - 26) / 2;
        int rowH = Math.max(36, (bodyH - 44) / 4);
        int start = storePage * perPage;
        for (int i = 0; i < perPage && (start + i) < offers.size(); i++) {
            ClientMarketData.VendingOfferEntry o = offers.get(start + i);
            int col = i % 2;
            int row = i / 2;
            int cx = winX + 10 + col * (cellW + 6);
            int cy = gridY + row * rowH;

            double ship = VendingMarketService.computeShippingFee(o.livePrice());
            double total = o.livePrice() + ship;

            Button orderBtn = Button.builder(Component.translatable("gui.mc_stock_market.online.btn_order"),
                    b -> sendAction("ONLINE_ORDER", o.offerId()))
                    .bounds(cx + cellW - 48, cy + 9, 44, 16).build();
            orderBtn.active = o.remaining() > 0 && ClientMarketData.balance() + 1e-6 >= total;
            addRenderableWidget(orderBtn);
        }
    }

    private void buildOrdersControls() {
        List<ClientMarketData.OnlineOrderEntry> orders = ClientMarketData.onlineOrders();
        int perPage = ordersPerPage();
        int totalPages = Math.max(1, (orders.size() + perPage - 1) / perPage);
        ordersPage = Math.max(0, Math.min(ordersPage, totalPages - 1));

        int barY = bodyY + 4;
        int navX = winX + winW - 56;
        Button prev = Button.builder(Component.literal("<"), b -> {
            ordersPage = Math.max(0, ordersPage - 1);
            rebuildControls();
        }).bounds(navX, barY, 20, 15).build();
        prev.active = ordersPage > 0;
        addRenderableWidget(prev);

        Button next = Button.builder(Component.literal(">"), b -> {
            ordersPage = Math.min(totalPages - 1, ordersPage + 1);
            rebuildControls();
        }).bounds(navX + 24, barY, 20, 15).build();
        next.active = ordersPage < totalPages - 1;
        addRenderableWidget(next);

        int start = ordersPage * perPage;
        for (int i = 0; i < perPage && (start + i) < orders.size(); i++) {
            ClientMarketData.OnlineOrderEntry ord = orders.get(start + i);
            int ry = bodyY + 24 + i * 26;
            Button refundBtn = Button.builder(Component.translatable("gui.mc_stock_market.online.btn_refund"),
                    b -> sendAction("ONLINE_REFUND", ord.orderId()))
                    .bounds(winX + winW - 86, ry + 4, 74, 16).build();
            addRenderableWidget(refundBtn);
        }
    }

    private void sendAction(String action, String symbol) {
        PacketDistributor.sendToServer(new TradeActionPayload(action, symbol, 1, 0.0, 0));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.minecraft != null && this.minecraft.options.keyInventory.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, 0x99000000);
        StockMarketScreen.drawMcWindow(g, winX, winY, winW, winH);
        StockMarketScreen.drawMcRecessed(g, winX + 6, winY + 5, winW - 12, 22, CRT_BAR);
        StockMarketScreen.drawMcRecessed(g, winX + 6, bodyY, winW - 12, bodyH, 0xFF23272F);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        // Header
        g.renderItem(new ItemStack(ModItems.ONLINE_SHOP_TERMINAL.get()), winX + 9, winY + 8);
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.online.title"),
                winX + 28, winY + 12, CYAN, true);
        Component bal = Component.translatable("gui.mc_stock_market.vending.balance",
                String.format("%.2f", ClientMarketData.balance()));
        g.drawString(this.font, bal, winX + winW - this.font.width(bal) - 10, winY + 12, GOLD, true);

        if (activeTab == TAB_STORE) {
            renderStoreBody(g, mouseX, mouseY);
        } else {
            renderOrdersBody(g, mouseX, mouseY);
        }

        StockMarketScreen.renderFeedbackBanner(g, this.font, winX, winY, winW);
    }

    private void renderStoreBody(GuiGraphics g, int mouseX, int mouseY) {
        List<ClientMarketData.VendingOfferEntry> offers = filteredOffers();
        int perPage = storePerPage();
        int totalPages = Math.max(1, (offers.size() + perPage - 1) / perPage);
        int start = Math.min(storePage, totalPages - 1) * perPage;

        int gridY = bodyY + 26;
        int cellW = (winW - 26) / 2;
        int rowH = Math.max(36, (bodyH - 44) / 4);
        ItemStack hovered = ItemStack.EMPTY;

        for (int i = 0; i < perPage && (start + i) < offers.size(); i++) {
            ClientMarketData.VendingOfferEntry o = offers.get(start + i);
            int col = i % 2;
            int row = i / 2;
            int cx = winX + 10 + col * (cellW + 6);
            int cy = gridY + row * rowH;

            StockMarketScreen.drawMcRecessed(g, cx, cy, cellW, 33, CRT_BAR);
            StockMarketScreen.drawMcSlot(g, cx + 3, cy + 7);
            g.renderItem(o.displayStack(), cx + 4, cy + 8);
            g.renderItemDecorations(this.font, o.displayStack(), cx + 4, cy + 8);

            if (mouseX >= cx + 3 && mouseX <= cx + 21 && mouseY >= cy + 7 && mouseY <= cy + 25) {
                hovered = o.displayStack();
            }

            int tx = cx + 24;
            int maxW = cellW - 76;
            String name = o.displayStack().getHoverName().getString() + " x" + o.bundleQty();
            g.drawString(this.font, this.font.plainSubstrByWidth(name, maxW), tx, cy + 4, TEXT_LIGHT, true);

            double ship = VendingMarketService.computeShippingFee(o.livePrice());
            String priceLine = String.format("%.1f CR", o.livePrice())
                    + " " + Component.translatable("gui.mc_stock_market.online.ship_tag", String.format("%.1f", ship)).getString();
            g.drawString(this.font, this.font.plainSubstrByWidth(priceLine, maxW), tx, cy + 14, GOLD, true);

            String meta = Component.translatable("gui.mc_stock_market.vending.stock_rem",
                    o.remaining(), o.maxStock()).getString();
            g.drawString(this.font, this.font.plainSubstrByWidth(meta, maxW), tx, cy + 23,
                    o.remaining() > 0 ? TEXT_MUTED : 0xFFFF6B6B, true);
        }

        // Bottom info strip
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.online.store_hint"),
                winX + 12, winY + winH - 16, TEXT_MUTED, true);
        String pageTxt = (storePage + 1) + "/" + totalPages;
        g.drawString(this.font, pageTxt, winX + winW - this.font.width(pageTxt) - 12, winY + winH - 16, TEXT_LIGHT, true);

        if (!hovered.isEmpty()) {
            g.renderTooltip(this.font, hovered, mouseX, mouseY);
        }
    }

    private void renderOrdersBody(GuiGraphics g, int mouseX, int mouseY) {
        List<ClientMarketData.OnlineOrderEntry> orders = ClientMarketData.onlineOrders();
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.online.orders_hdr"),
                winX + 12, bodyY + 8, TEXT_LIGHT, true);

        if (orders.isEmpty()) {
            g.drawCenteredString(this.font, Component.translatable("gui.mc_stock_market.online.orders_empty"),
                    winX + winW / 2, bodyY + bodyH / 2 - 4, TEXT_MUTED);
            return;
        }

        int perPage = ordersPerPage();
        int start = ordersPage * perPage;
        ItemStack hovered = ItemStack.EMPTY;

        for (int i = 0; i < perPage && (start + i) < orders.size(); i++) {
            ClientMarketData.OnlineOrderEntry ord = orders.get(start + i);
            int ry = bodyY + 24 + i * 26;
            StockMarketScreen.drawMcRecessed(g, winX + 10, ry, winW - 20, 23, CRT_BAR);
            StockMarketScreen.drawMcSlot(g, winX + 13, ry + 2);
            g.renderItem(ord.displayStack(), winX + 14, ry + 3);
            g.renderItemDecorations(this.font, ord.displayStack(), winX + 14, ry + 3);

            if (mouseX >= winX + 13 && mouseX <= winX + 31 && mouseY >= ry + 2 && mouseY <= ry + 20) {
                hovered = ord.displayStack();
            }

            int tx = winX + 35;
            String title = ord.displayStack().getHoverName().getString() + " x" + ord.count();
            g.drawString(this.font, this.font.plainSubstrByWidth(title, 180), tx, ry + 3, TEXT_LIGHT, true);

            long remSec = Math.max(1L, ord.remainingTicks() / 20L);
            long mins = remSec / 60L;
            long secs = remSec % 60L;
            String sub = Component.translatable("gui.mc_stock_market.online.order_eta",
                    String.format("%02d:%02d", mins, secs),
                    String.format("%.1f", ord.totalPaidCr())).getString();
            g.drawString(this.font, this.font.plainSubstrByWidth(sub, 250), tx, ry + 13, LIVE_GREEN, true);
        }

        if (!hovered.isEmpty()) {
            g.renderTooltip(this.font, hovered, mouseX, mouseY);
        }
    }
}
