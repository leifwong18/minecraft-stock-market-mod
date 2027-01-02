package com.leif.mcstockmarket.client;

import com.leif.mcstockmarket.network.TradeActionPayload;
import com.leif.mcstockmarket.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * 3-Tab CR Self-Service Vending Machine Screen (v2.1.0):
 * - Tab 0: System Buy (full-width 2-column categorized grid)
 * - Tab 1: System Sell / Buyback (full-width 2-column grid)
 * - Tab 2: Server-Wide Free Market (player consignment exchange)
 */
public class VendingMachineScreen extends Screen {
    private static final int MC_BG_INNER = StockMarketScreen.MC_BG_INNER;
    private static final int MC_INK = StockMarketScreen.MC_INK;
    private static final int CRT_BAR = StockMarketScreen.CRT_BAR;
    private static final int TEXT_LIGHT = StockMarketScreen.TEXT_LIGHT;
    private static final int TEXT_MUTED = StockMarketScreen.TEXT_MUTED;
    private static final int GOLD = StockMarketScreen.GOLD;
    private static final int LIVE_GREEN = StockMarketScreen.LIVE_GREEN_BRIGHT;

    private static final int TAB_BUY = 0;
    private static final int TAB_SELL = 1;
    private static final int TAB_FREE = 2;
    private static final String[] CATS = {"all", "building", "mining_tech", "farm_supply", "rare_luxury"};

    private static final int BUY_PER_PAGE = 12;  // 2 cols x 6 rows
    private static final int SELL_PER_PAGE = 10; // 2 cols x 5 rows

    private int activeTab = TAB_BUY;
    private int selectedCat = 0;
    private int buyTabPage = 0;
    private int sellTabPage = 0;
    private boolean onlyMyListings = false;
    private int freePage = 0;
    private String listPriceText = "100";
    private EditBox priceBox;

    private int winX, winY, winW, winH;
    private int topBarH = 26;
    private int tabBarY;
    private int bodyY, bodyH;

    public VendingMachineScreen() {
        super(Component.translatable("gui.mc_stock_market.vending.title"));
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
        winH = Math.min(this.height - 20, 286);
        winX = (this.width - winW) / 2;
        winY = (this.height - winH) / 2;

        tabBarY = winY + topBarH + 5;
        bodyY = tabBarY + 20;
        bodyH = Math.max(176, winY + winH - 6 - bodyY);

        rebuildDynamicWidgets();
    }

    private List<ClientMarketData.VendingOfferEntry> filteredSellOffers() {
        List<ClientMarketData.VendingOfferEntry> all = ClientMarketData.vendingSellOffers();
        if (selectedCat == 0) return all;
        String want = CATS[selectedCat];
        List<ClientMarketData.VendingOfferEntry> out = new ArrayList<>();
        for (ClientMarketData.VendingOfferEntry o : all) {
            if (want.equalsIgnoreCase(o.category())) out.add(o);
        }
        return out;
    }

    private int freeRowsPerPage() {
        return Math.max(4, (bodyH - 46) / 22);
    }

    private List<ClientMarketData.FreeListingEntry> filteredFreeListings() {
        List<ClientMarketData.FreeListingEntry> all = ClientMarketData.vendingFreeListings();
        if (!onlyMyListings) return all;
        String myUuid = Minecraft.getInstance().player != null
                ? Minecraft.getInstance().player.getUUID().toString() : "";
        List<ClientMarketData.FreeListingEntry> mine = new ArrayList<>();
        for (ClientMarketData.FreeListingEntry e : all) {
            if (e.sellerUuid().equalsIgnoreCase(myUuid)) mine.add(e);
        }
        return mine;
    }

    private void rebuildDynamicWidgets() {
        boolean priceFocused = priceBox != null && priceBox.isFocused();
        if (priceBox != null) {
            listPriceText = priceBox.getValue();
        }
        priceBox = null;
        this.clearWidgets();

        // Top 3 Clean Mode Tabs: [System Buy] | [System Sell] | [Free Market (N)]
        int gap = 4;
        int tabW = (winW - 12 - gap * 2) / 3;
        Button buyTab = Button.builder(Component.translatable("gui.mc_stock_market.vending.tab_sys_buy"), b -> {
            activeTab = TAB_BUY;
            rebuildDynamicWidgets();
        }).bounds(winX + 6, tabBarY, tabW, 16).build();
        buyTab.active = (activeTab != TAB_BUY);
        addRenderableWidget(buyTab);

        Button sellTab = Button.builder(Component.translatable("gui.mc_stock_market.vending.tab_sys_sell"), b -> {
            activeTab = TAB_SELL;
            rebuildDynamicWidgets();
        }).bounds(winX + 6 + tabW + gap, tabBarY, tabW, 16).build();
        sellTab.active = (activeTab != TAB_SELL);
        addRenderableWidget(sellTab);

        int freeX = winX + 6 + (tabW + gap) * 2;
        int freeW = winX + winW - 6 - freeX;
        Button freeTab = Button.builder(Component.translatable("gui.mc_stock_market.vending.tab_free",
                ClientMarketData.vendingFreeListings().size()), b -> {
            activeTab = TAB_FREE;
            rebuildDynamicWidgets();
        }).bounds(freeX, tabBarY, freeW, 16).build();
        freeTab.active = (activeTab != TAB_FREE);
        addRenderableWidget(freeTab);

        switch (activeTab) {
            case TAB_BUY -> buildBuyTabWidgets();
            case TAB_SELL -> buildSellTabWidgets();
            default -> buildFreeMarketButtons(priceFocused);
        }
    }

    private void buildBuyTabWidgets() {
        int barY = bodyY + 4;
        int catW = 54;
        for (int i = 0; i < CATS.length; i++) {
            final int idx = i;
            String key = (i == 0) ? "gui.mc_stock_market.vending.cat.all" : ("gui.mc_stock_market.vending.cat." + CATS[i]);
            Button cb = Button.builder(Component.translatable(key), b -> {
                selectedCat = idx;
                buyTabPage = 0;
                rebuildDynamicWidgets();
            }).bounds(winX + 10 + i * (catW + 3), barY, catW, 14).build();
            cb.active = (selectedCat != i);
            addRenderableWidget(cb);
        }

        List<ClientMarketData.VendingOfferEntry> offers = filteredSellOffers();
        int totalPages = Math.max(1, (offers.size() + BUY_PER_PAGE - 1) / BUY_PER_PAGE);
        buyTabPage = Math.max(0, Math.min(buyTabPage, totalPages - 1));

        Button prevBtn = Button.builder(Component.literal("<"), b -> {
            buyTabPage = Math.max(0, buyTabPage - 1);
            rebuildDynamicWidgets();
        }).bounds(winX + winW - 76, barY, 18, 14).build();
        prevBtn.active = buyTabPage > 0;
        addRenderableWidget(prevBtn);

        Button nextBtn = Button.builder(Component.literal(">"), b -> {
            buyTabPage = Math.min(totalPages - 1, buyTabPage + 1);
            rebuildDynamicWidgets();
        }).bounds(winX + winW - 28, barY, 18, 14).build();
        nextBtn.active = buyTabPage < totalPages - 1;
        addRenderableWidget(nextBtn);

        int gridTop = bodyY + 22;
        int colGap = 6;
        int colW = (winW - 20 - colGap) / 2;
        int rowH = Math.max(25, (bodyH - 26) / 6);
        int start = buyTabPage * BUY_PER_PAGE;
        for (int i = 0; i < BUY_PER_PAGE && (start + i) < offers.size(); i++) {
            ClientMarketData.VendingOfferEntry o = offers.get(start + i);
            int col = i % 2;
            int row = i / 2;
            int cx = winX + 10 + col * (colW + colGap);
            int cy = gridTop + row * rowH;

            Button buyBtn = Button.builder(Component.translatable("gui.mc_stock_market.vending.btn_buy"),
                    b -> sendAction("VENDING_SYS_BUY", o.offerId(), 1, 0.0))
                    .bounds(cx + colW - 42, cy + 4, 38, 16).build();
            buyBtn.active = o.remaining() > 0 && ClientMarketData.balance() + 1e-6 >= o.livePrice();
            addRenderableWidget(buyBtn);
        }
    }

    private void buildSellTabWidgets() {
        int barY = bodyY + 4;
        List<ClientMarketData.VendingOfferEntry> buys = ClientMarketData.vendingBuybackOffers();
        int totalPages = Math.max(1, (buys.size() + SELL_PER_PAGE - 1) / SELL_PER_PAGE);
        sellTabPage = Math.max(0, Math.min(sellTabPage, totalPages - 1));

        Button prevBtn = Button.builder(Component.literal("<"), b -> {
            sellTabPage = Math.max(0, sellTabPage - 1);
            rebuildDynamicWidgets();
        }).bounds(winX + winW - 76, barY, 18, 14).build();
        prevBtn.active = sellTabPage > 0;
        addRenderableWidget(prevBtn);

        Button nextBtn = Button.builder(Component.literal(">"), b -> {
            sellTabPage = Math.min(totalPages - 1, sellTabPage + 1);
            rebuildDynamicWidgets();
        }).bounds(winX + winW - 28, barY, 18, 14).build();
        nextBtn.active = sellTabPage < totalPages - 1;
        addRenderableWidget(nextBtn);

        int gridTop = bodyY + 22;
        int colGap = 6;
        int colW = (winW - 20 - colGap) / 2;
        int rowH = Math.max(30, (bodyH - 26) / 5);
        int start = sellTabPage * SELL_PER_PAGE;
        for (int i = 0; i < SELL_PER_PAGE && (start + i) < buys.size(); i++) {
            ClientMarketData.VendingOfferEntry o = buys.get(start + i);
            int col = i % 2;
            int row = i / 2;
            int cx = winX + 10 + col * (colW + colGap);
            int cy = gridTop + row * rowH;

            Button sellBtn = Button.builder(Component.translatable("gui.mc_stock_market.vending.btn_sell"),
                    b -> sendAction("VENDING_SYS_SELL", o.offerId(), 1, 0.0))
                    .bounds(cx + colW - 42, cy + 5, 38, 16).build();
            sellBtn.active = o.remaining() > 0 && o.playerHave() >= o.bundleQty();
            addRenderableWidget(sellBtn);
        }
    }

    private void buildFreeMarketButtons(boolean restoreFocus) {
        int barY = bodyY + 6;
        int boxX = winX + 168;
        int boxW = 68;
        priceBox = new EditBox(this.font, boxX, barY + 1, boxW, 15,
                Component.translatable("gui.mc_stock_market.vending.price_lbl"));
        priceBox.setMaxLength(7);
        priceBox.setFilter(s -> s.isEmpty() || s.matches("\\d{1,7}"));
        priceBox.setValue(listPriceText);
        priceBox.setResponder(s -> listPriceText = s);
        addRenderableWidget(priceBox);
        if (restoreFocus) {
            this.setFocused(priceBox);
            priceBox.setFocused(true);
        }

        ItemStack held = Minecraft.getInstance().player != null
                ? Minecraft.getInstance().player.getMainHandItem() : ItemStack.EMPTY;
        Button listBtn = Button.builder(Component.translatable("gui.mc_stock_market.vending.btn_list"), b -> {
            double price = parseListPrice();
            sendAction("VENDING_FREE_LIST", "HAND", 1, price);
        }).bounds(boxX + boxW + 4, barY + 1, 78, 15).build();
        listBtn.active = !held.isEmpty();
        addRenderableWidget(listBtn);

        Button filterBtn = Button.builder(Component.translatable(
                onlyMyListings ? "gui.mc_stock_market.vending.filter_mine" : "gui.mc_stock_market.vending.filter_all"), b -> {
            onlyMyListings = !onlyMyListings;
            freePage = 0;
            rebuildDynamicWidgets();
        }).bounds(winX + winW - 134, barY + 1, 66, 15).build();
        addRenderableWidget(filterBtn);

        List<ClientMarketData.FreeListingEntry> rows = filteredFreeListings();
        int perPage = freeRowsPerPage();
        int totalPages = Math.max(1, (rows.size() + perPage - 1) / perPage);
        if (freePage >= totalPages) freePage = totalPages - 1;
        if (freePage < 0) freePage = 0;

        Button prevBtn = Button.builder(Component.literal("<"), b -> {
            if (freePage > 0) { freePage--; rebuildDynamicWidgets(); }
        }).bounds(winX + winW - 64, barY + 1, 16, 15).build();
        prevBtn.active = freePage > 0;
        addRenderableWidget(prevBtn);

        Button nextBtn = Button.builder(Component.literal(">"), b -> {
            if (freePage < totalPages - 1) { freePage++; rebuildDynamicWidgets(); }
        }).bounds(winX + winW - 24, barY + 1, 16, 15).build();
        nextBtn.active = freePage < totalPages - 1;
        addRenderableWidget(nextBtn);

        String myUuid = Minecraft.getInstance().player != null
                ? Minecraft.getInstance().player.getUUID().toString() : "";
        int start = freePage * perPage;
        int end = Math.min(rows.size(), start + perPage);
        for (int i = start; i < end; i++) {
            ClientMarketData.FreeListingEntry item = rows.get(i);
            int ry = bodyY + 34 + (i - start) * 22;
            boolean isMine = item.sellerUuid().equalsIgnoreCase(myUuid);
            if (isMine) {
                addRenderableWidget(Button.builder(Component.translatable("gui.mc_stock_market.btn.cancel"),
                        b -> sendAction("VENDING_FREE_CANCEL", item.listingId(), 0, 0.0))
                        .bounds(winX + winW - 58, ry + 2, 46, 15).build());
            } else {
                Button buyBtn = Button.builder(Component.translatable("gui.mc_stock_market.vending.btn_buy"),
                        b -> sendAction("VENDING_FREE_BUY", item.listingId(), 0, 0.0))
                        .bounds(winX + winW - 58, ry + 2, 46, 15).build();
                buyBtn.active = ClientMarketData.balance() + 1e-6 >= item.priceCr();
                addRenderableWidget(buyBtn);
            }
        }
    }

    private double parseListPrice() {
        if (listPriceText == null || listPriceText.isBlank()) return 100.0;
        try {
            return Math.max(1.0, Math.min(1_000_000.0, Double.parseDouble(listPriceText.trim())));
        } catch (NumberFormatException e) {
            return 100.0;
        }
    }

    private void sendAction(String action, String symbol, int qty, double auxVal) {
        PacketDistributor.sendToServer(new TradeActionPayload(action, symbol, qty, auxVal, 0));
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
        g.fill(0, 0, this.width, this.height, 0xA0000000);
        StockMarketScreen.drawMcWindow(g, winX, winY, winW, winH);
        StockMarketScreen.drawMcRecessed(g, winX + 5, winY + 5, winW - 10, topBarH - 4, CRT_BAR);
        StockMarketScreen.drawMcRecessed(g, winX + 6, bodyY, winW - 12, bodyH, MC_BG_INNER);
        if (activeTab == TAB_FREE) {
            StockMarketScreen.drawMcRecessed(g, winX + 9, bodyY + 26, winW - 18, bodyH - 30, CRT_BAR);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        renderHeader(g);
        switch (activeTab) {
            case TAB_BUY -> renderBuyTab(g, mouseX, mouseY);
            case TAB_SELL -> renderSellTab(g, mouseX, mouseY);
            default -> renderFreeMarket(g, mouseX, mouseY);
        }

        StockMarketScreen.renderFeedbackBanner(g, this.font, winX, winY, winW);
    }

    private void renderHeader(GuiGraphics g) {
        g.renderItem(new ItemStack(ModItems.CR_VENDING_MACHINE.get()), winX + 8, winY + 8);
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.vending.title"),
                winX + 27, winY + 11, GOLD, true);

        long remTicks = Math.max(0L, 24_000L - (ClientMarketData.marketTick() % 24_000L));
        long remMin = remTicks / 1200L;
        long remSec = (remTicks % 1200L) / 20L;
        Component refreshStr = Component.translatable("gui.mc_stock_market.vending.refresh_eta",
                String.format("%02d:%02d", remMin, remSec));
        Component balStr = Component.translatable("gui.mc_stock_market.hud.cash_only",
                String.format("%.2f", ClientMarketData.balance()));

        int bw = this.font.width(balStr);
        int rw = this.font.width(refreshStr);
        g.drawString(this.font, balStr, winX + winW - bw - 10, winY + 11, TEXT_LIGHT, true);
        g.drawString(this.font, refreshStr, winX + winW - bw - rw - 18, winY + 11, 0xFF7DD3FC, true);
    }

    private void renderBuyTab(GuiGraphics g, int mouseX, int mouseY) {
        List<ClientMarketData.VendingOfferEntry> offers = filteredSellOffers();
        int totalPages = Math.max(1, (offers.size() + BUY_PER_PAGE - 1) / BUY_PER_PAGE);
        int curPage = Math.max(0, Math.min(buyTabPage, totalPages - 1));

        String pageStr = (curPage + 1) + "/" + totalPages;
        int pageCenterX = winX + winW - 43;
        g.drawString(this.font, pageStr, pageCenterX - this.font.width(pageStr) / 2, bodyY + 7, MC_INK, false);

        ItemStack hovered = ItemStack.EMPTY;
        int gridTop = bodyY + 22;
        int colGap = 6;
        int colW = (winW - 20 - colGap) / 2;
        int rowH = Math.max(25, (bodyH - 26) / 6);
        int cardH = rowH - 2;

        int start = curPage * BUY_PER_PAGE;
        for (int i = 0; i < BUY_PER_PAGE && (start + i) < offers.size(); i++) {
            ClientMarketData.VendingOfferEntry o = offers.get(start + i);
            int col = i % 2;
            int row = i / 2;
            int cx = winX + 10 + col * (colW + colGap);
            int cy = gridTop + row * rowH;

            StockMarketScreen.drawMcRecessed(g, cx, cy, colW, cardH, CRT_BAR);
            int slotY = cy + Math.max(1, (cardH - 18) / 2);
            StockMarketScreen.drawMcSlot(g, cx + 3, slotY);
            ItemStack icon = o.displayStack();
            g.renderItem(icon, cx + 4, slotY + 1);
            if (o.bundleQty() > 1) {
                g.renderItemDecorations(this.font, icon, cx + 4, slotY + 1);
            }
            if (mouseX >= cx + 3 && mouseX <= cx + 21 && mouseY >= slotY && mouseY <= slotY + 18) {
                hovered = icon;
            }

            int tx = cx + 25;
            int maxW = colW - 72;
            String title = icon.getHoverName().getString() + " x" + o.bundleQty() + " [" + o.linkedStock() + "]";
            g.drawString(this.font, this.font.plainSubstrByWidth(title, maxW), tx, cy + 3, TEXT_LIGHT, true);

            int priceCol = o.livePrice() < o.basePrice() * 0.97 ? LIVE_GREEN
                    : (o.livePrice() > o.basePrice() * 1.05 ? 0xFFFF8A8A : GOLD);
            String sub = String.format("%.1f CR  (%d/%d)", o.livePrice(), o.remaining(), o.maxStock());
            g.drawString(this.font, this.font.plainSubstrByWidth(sub, maxW), tx, cy + 13,
                    o.remaining() <= 0 ? TEXT_MUTED : priceCol, true);
        }

        if (!hovered.isEmpty()) {
            g.renderTooltip(this.font, hovered, mouseX, mouseY);
        }
    }

    private void renderSellTab(GuiGraphics g, int mouseX, int mouseY) {
        List<ClientMarketData.VendingOfferEntry> buys = ClientMarketData.vendingBuybackOffers();
        int totalPages = Math.max(1, (buys.size() + SELL_PER_PAGE - 1) / SELL_PER_PAGE);
        int curPage = Math.max(0, Math.min(sellTabPage, totalPages - 1));

        g.drawString(this.font, Component.translatable("gui.mc_stock_market.vending.tab_sys_sell"),
                winX + 12, bodyY + 7, MC_INK, false);
        String pageStr = (curPage + 1) + "/" + totalPages;
        int pageCenterX = winX + winW - 43;
        g.drawString(this.font, pageStr, pageCenterX - this.font.width(pageStr) / 2, bodyY + 7, MC_INK, false);

        ItemStack hovered = ItemStack.EMPTY;
        int gridTop = bodyY + 22;
        int colGap = 6;
        int colW = (winW - 20 - colGap) / 2;
        int rowH = Math.max(30, (bodyH - 26) / 5);
        int cardH = rowH - 3;

        int start = curPage * SELL_PER_PAGE;
        for (int i = 0; i < SELL_PER_PAGE && (start + i) < buys.size(); i++) {
            ClientMarketData.VendingOfferEntry o = buys.get(start + i);
            int col = i % 2;
            int row = i / 2;
            int cx = winX + 10 + col * (colW + colGap);
            int cy = gridTop + row * rowH;

            StockMarketScreen.drawMcRecessed(g, cx, cy, colW, cardH, CRT_BAR);
            int slotY = cy + Math.max(1, (cardH - 18) / 2);
            StockMarketScreen.drawMcSlot(g, cx + 3, slotY);
            ItemStack icon = o.displayStack();
            g.renderItem(icon, cx + 4, slotY + 1);
            if (o.bundleQty() > 1) {
                g.renderItemDecorations(this.font, icon, cx + 4, slotY + 1);
            }
            if (mouseX >= cx + 3 && mouseX <= cx + 21 && mouseY >= slotY && mouseY <= slotY + 18) {
                hovered = icon;
            }

            int tx = cx + 25;
            int maxW = colW - 72;
            String title = icon.getHoverName().getString() + " x" + o.bundleQty() + " [" + o.linkedStock() + "]";
            g.drawString(this.font, this.font.plainSubstrByWidth(title, maxW), tx, cy + 4, TEXT_LIGHT, true);

            String sub = String.format("+%.1f CR  [%d/%d]", o.livePrice(), o.playerHave(), o.bundleQty());
            g.drawString(this.font, this.font.plainSubstrByWidth(sub, maxW), tx, cy + 15,
                    o.playerHave() >= o.bundleQty() ? LIVE_GREEN : TEXT_MUTED, true);
        }

        if (!hovered.isEmpty()) {
            g.renderTooltip(this.font, hovered, mouseX, mouseY);
        }
    }

    private void renderFreeMarket(GuiGraphics g, int mouseX, int mouseY) {
        ItemStack held = Minecraft.getInstance().player != null
                ? Minecraft.getInstance().player.getMainHandItem() : ItemStack.EMPTY;
        int barY = bodyY + 6;
        StockMarketScreen.drawMcSlot(g, winX + 10, barY - 1);
        if (!held.isEmpty()) {
            g.renderItem(held, winX + 11, barY);
            g.renderItemDecorations(this.font, held, winX + 11, barY);
            String heldLbl = held.getHoverName().getString() + " x" + held.getCount();
            g.drawString(this.font, this.font.plainSubstrByWidth(heldLbl, 118), winX + 31, barY + 4, MC_INK, false);
        } else {
            g.drawString(this.font, Component.translatable("gui.mc_stock_market.vending.hold_to_list"),
                    winX + 31, barY + 4, 0xFF666666, false);
        }
        g.drawString(this.font, "CR:", winX + 150, barY + 4, MC_INK, false);

        List<ClientMarketData.FreeListingEntry> rows = filteredFreeListings();
        int perPage = freeRowsPerPage();
        int totalPages = Math.max(1, (rows.size() + perPage - 1) / perPage);
        int curPage = Math.max(0, Math.min(totalPages - 1, freePage));
        String pageStr = (curPage + 1) + "/" + totalPages;
        g.drawString(this.font, pageStr, winX + winW - 36 - this.font.width(pageStr) / 2, barY + 4, MC_INK, false);

        if (rows.isEmpty()) {
            g.drawString(this.font, Component.translatable("gui.mc_stock_market.vending.free_empty"),
                    winX + 18, bodyY + 42, TEXT_MUTED, true);
            return;
        }

        ItemStack hovered = ItemStack.EMPTY;
        int start = curPage * perPage;
        int end = Math.min(rows.size(), start + perPage);
        for (int i = start; i < end; i++) {
            ClientMarketData.FreeListingEntry e = rows.get(i);
            int ry = bodyY + 34 + (i - start) * 22;
            if ((i - start) % 2 == 1) {
                g.fill(winX + 11, ry - 1, winX + winW - 11, ry + 19, 0x16FFFFFF);
            }
            StockMarketScreen.drawMcSlot(g, winX + 14, ry);
            ItemStack st = e.displayStack();
            g.renderItem(st, winX + 15, ry + 1);
            if (st.getCount() > 1) {
                g.renderItemDecorations(this.font, st, winX + 15, ry + 1);
            }
            if (mouseX >= winX + 14 && mouseX <= winX + 32 && mouseY >= ry && mouseY <= ry + 18) {
                hovered = st;
            }

            String nameStr = st.getHoverName().getString() + " x" + e.count();
            g.drawString(this.font, this.font.plainSubstrByWidth(nameStr, 175), winX + 36, ry + 5, TEXT_LIGHT, true);
            g.drawString(this.font, this.font.plainSubstrByWidth(e.sellerName(), 82), winX + 218, ry + 5, TEXT_MUTED, true);
            g.drawString(this.font, String.format("%.1f CR", e.priceCr()), winX + 308, ry + 5, GOLD, true);
        }

        if (!hovered.isEmpty()) {
            g.renderTooltip(this.font, hovered, mouseX, mouseY);
        }
    }
}
