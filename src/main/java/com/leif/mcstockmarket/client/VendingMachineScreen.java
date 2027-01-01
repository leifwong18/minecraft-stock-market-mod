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
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Dual-Mode CR Self-Service Vending Machine Screen (v1.7.0):
 * - Tab 0: System Daily Market — 6 daily sell offers + 4 daily buybacks priced 100% dynamically by live stock quotes!
 * - Tab 1: Server-Wide Free Market — Global player consignment exchange preserving full enchantments/NBT/certificates!
 */
public class VendingMachineScreen extends Screen {
    private static final int MC_BG_INNER = StockMarketScreen.MC_BG_INNER;
    private static final int MC_INK = StockMarketScreen.MC_INK;
    private static final int CRT_BAR = StockMarketScreen.CRT_BAR;
    private static final int TEXT_LIGHT = StockMarketScreen.TEXT_LIGHT;
    private static final int TEXT_MUTED = StockMarketScreen.TEXT_MUTED;
    private static final int GOLD = StockMarketScreen.GOLD;
    private static final int LIVE_GREEN = StockMarketScreen.LIVE_GREEN_BRIGHT;

    private static final int TAB_SYSTEM = 0;
    private static final int TAB_FREE = 1;
    private static final String[] CATS = {"all", "building", "mining_tech", "farm_supply", "rare_luxury"};

    private int activeTab = TAB_SYSTEM;
    private int selectedCat = 0;
    private int sellPage = 0;
    private int buyPage = 0;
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
        bodyH = Math.max(150, winY + winH - 6 - bodyY);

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

        // Top 2 Mode Tabs: [System Daily Market] | [Server-Wide Free Market]
        int tabW = (winW - 18) / 2;
        Button sysTab = Button.builder(Component.translatable("gui.mc_stock_market.vending.tab_system"), b -> {
            activeTab = TAB_SYSTEM;
            rebuildDynamicWidgets();
        }).bounds(winX + 6, tabBarY, tabW, 16).build();
        sysTab.active = (activeTab != TAB_SYSTEM);
        addRenderableWidget(sysTab);

        Button freeTab = Button.builder(Component.translatable("gui.mc_stock_market.vending.tab_free",
                ClientMarketData.vendingFreeListings().size()), b -> {
            activeTab = TAB_FREE;
            rebuildDynamicWidgets();
        }).bounds(winX + 12 + tabW, tabBarY, tabW, 16).build();
        freeTab.active = (activeTab != TAB_FREE);
        addRenderableWidget(freeTab);

        if (activeTab == TAB_SYSTEM) {
            buildSystemMarketButtons();
        } else {
            buildFreeMarketButtons(priceFocused);
        }
    }

    private void buildSystemMarketButtons() {
        int leftW = (int) ((winW - 18) * 0.56);
        int rightX = winX + 6 + leftW + 6;
        int rightW = winW - 18 - leftW;

        // Category pills along top of Left panel (5 compact buttons)
        int catY = bodyY + 16;
        int catW = (leftW - 18) / CATS.length;
        for (int i = 0; i < CATS.length; i++) {
            final int idx = i;
            String key = (i == 0) ? "gui.mc_stock_market.vending.cat.all" : ("gui.mc_stock_market.vending.cat." + CATS[i]);
            Button cb = Button.builder(Component.translatable(key), b -> {
                selectedCat = idx;
                sellPage = 0;
                rebuildDynamicWidgets();
            }).bounds(winX + 9 + i * (catW + 2), catY, catW, 14).build();
            cb.active = (selectedCat != i);
            addRenderableWidget(cb);
        }

        // Left: Paginated Daily Sell Offers (6 per page across all 16 offers!)
        List<ClientMarketData.VendingOfferEntry> sells = filteredSellOffers();
        int sellPerPage = 6;
        int sellPages = Math.max(1, (sells.size() + sellPerPage - 1) / sellPerPage);
        sellPage = Math.max(0, Math.min(sellPage, sellPages - 1));

        Button sPrev = Button.builder(Component.literal("<"), b -> {
            sellPage = Math.max(0, sellPage - 1);
            rebuildDynamicWidgets();
        }).bounds(winX + 6 + leftW - 44, bodyY + 2, 16, 12).build();
        sPrev.active = sellPage > 0;
        addRenderableWidget(sPrev);

        Button sNext = Button.builder(Component.literal(">"), b -> {
            sellPage = Math.min(sellPages - 1, sellPage + 1);
            rebuildDynamicWidgets();
        }).bounds(winX + 6 + leftW - 22, bodyY + 2, 16, 12).build();
        sNext.active = sellPage < sellPages - 1;
        addRenderableWidget(sNext);

        int sellStart = sellPage * sellPerPage;
        int rowH = Math.max(23, (bodyH - 36) / sellPerPage);
        for (int i = 0; i < sellPerPage && (sellStart + i) < sells.size(); i++) {
            ClientMarketData.VendingOfferEntry o = sells.get(sellStart + i);
            int ry = bodyY + 33 + i * rowH;
            Button buyBtn = Button.builder(Component.translatable("gui.mc_stock_market.vending.btn_buy"),
                    b -> sendAction("VENDING_SYS_BUY", o.offerId(), 1, 0.0))
                    .bounds(winX + 6 + leftW - 44, ry + 3, 38, 15).build();
            buyBtn.active = o.remaining() > 0 && ClientMarketData.balance() + 1e-6 >= o.livePrice();
            addRenderableWidget(buyBtn);
        }

        // Right: Paginated Daily Buyback Offers (4 per page across 8 offers!)
        List<ClientMarketData.VendingOfferEntry> buys = ClientMarketData.vendingBuybackOffers();
        int buyPerPage = 4;
        int buyPages = Math.max(1, (buys.size() + buyPerPage - 1) / buyPerPage);
        buyPage = Math.max(0, Math.min(buyPage, buyPages - 1));

        Button bPrev = Button.builder(Component.literal("<"), b -> {
            buyPage = Math.max(0, buyPage - 1);
            rebuildDynamicWidgets();
        }).bounds(rightX + rightW - 44, bodyY + 2, 16, 12).build();
        bPrev.active = buyPage > 0;
        addRenderableWidget(bPrev);

        Button bNext = Button.builder(Component.literal(">"), b -> {
            buyPage = Math.min(buyPages - 1, buyPage + 1);
            rebuildDynamicWidgets();
        }).bounds(rightX + rightW - 22, bodyY + 2, 16, 12).build();
        bNext.active = buyPage < buyPages - 1;
        addRenderableWidget(bNext);

        int buyStart = buyPage * buyPerPage;
        int bRowH = Math.max(30, (bodyH - 36) / buyPerPage);
        for (int i = 0; i < buyPerPage && (buyStart + i) < buys.size(); i++) {
            ClientMarketData.VendingOfferEntry o = buys.get(buyStart + i);
            int ry = bodyY + 18 + i * bRowH;
            Button sellBtn = Button.builder(Component.translatable("gui.mc_stock_market.vending.btn_sell"),
                    b -> sendAction("VENDING_SYS_SELL", o.offerId(), 1, 0.0))
                    .bounds(rightX + rightW - 44, ry + 5, 38, 15).build();
            sellBtn.active = o.remaining() > 0 && o.playerHave() >= o.bundleQty();
            addRenderableWidget(sellBtn);
        }
    }

    private void buildFreeMarketButtons(boolean restoreFocus) {
        // Top toolbar: [Main-hand preview] + [Price EditBox] + [List Held Item] + [Filter All/Mine] + [< >]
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

        // Listing row buttons: [Buy] or [Cancel] if own listing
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
        super.renderBackground(g, mouseX, mouseY, partialTick);
        StockMarketScreen.drawMcWindow(g, winX, winY, winW, winH);
        StockMarketScreen.drawMcRecessed(g, winX + 5, winY + 5, winW - 10, topBarH - 4, CRT_BAR);

        if (activeTab == TAB_SYSTEM) {
            int leftW = (int) ((winW - 18) * 0.56);
            int rightX = winX + 6 + leftW + 6;
            int rightW = winW - 18 - leftW;
            StockMarketScreen.drawMcRecessed(g, winX + 6, bodyY, leftW, bodyH, MC_BG_INNER);
            StockMarketScreen.drawMcRecessed(g, rightX, bodyY, rightW, bodyH, MC_BG_INNER);
        } else {
            StockMarketScreen.drawMcRecessed(g, winX + 6, bodyY, winW - 12, bodyH, MC_BG_INNER);
            StockMarketScreen.drawMcRecessed(g, winX + 9, bodyY + 26, winW - 18, bodyH - 30, CRT_BAR);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        renderHeader(g);
        if (activeTab == TAB_SYSTEM) {
            renderSystemMarket(g, mouseX, mouseY);
        } else {
            renderFreeMarket(g, mouseX, mouseY);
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

    private void renderSystemMarket(GuiGraphics g, int mouseX, int mouseY) {
        int leftW = (int) ((winW - 18) * 0.56);
        int rightX = winX + 6 + leftW + 6;
        int rightW = winW - 18 - leftW;

        List<ClientMarketData.VendingOfferEntry> sells = filteredSellOffers();
        int sellPerPage = 6;
        int sellPages = Math.max(1, (sells.size() + sellPerPage - 1) / sellPerPage);
        int curSellPage = Math.max(0, Math.min(sellPage, sellPages - 1));

        List<ClientMarketData.VendingOfferEntry> buys = ClientMarketData.vendingBuybackOffers();
        int buyPerPage = 4;
        int buyPages = Math.max(1, (buys.size() + buyPerPage - 1) / buyPerPage);
        int curBuyPage = Math.max(0, Math.min(buyPage, buyPages - 1));

        g.drawString(this.font, Component.translatable("gui.mc_stock_market.vending.sys_sell_hdr").getString()
                        + " (" + (curSellPage + 1) + "/" + sellPages + ")",
                winX + 11, bodyY + 4, MC_INK, false);
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.vending.sys_buy_hdr").getString()
                        + " (" + (curBuyPage + 1) + "/" + buyPages + ")",
                rightX + 5, bodyY + 4, MC_INK, false);

        ItemStack hovered = ItemStack.EMPTY;

        // Left: Paginated & Categorized Daily Sell Offers
        int sellStart = curSellPage * sellPerPage;
        int rowH = Math.max(23, (bodyH - 36) / sellPerPage);
        for (int i = 0; i < sellPerPage && (sellStart + i) < sells.size(); i++) {
            ClientMarketData.VendingOfferEntry o = sells.get(sellStart + i);
            int ry = bodyY + 33 + i * rowH;
            StockMarketScreen.drawMcRecessed(g, winX + 9, ry, leftW - 6, 21, CRT_BAR);
            StockMarketScreen.drawMcSlot(g, winX + 11, ry + 1);
            ItemStack icon = o.displayStack();
            g.renderItem(icon, winX + 12, ry + 2);
            if (o.bundleQty() > 1) {
                g.renderItemDecorations(this.font, icon, winX + 12, ry + 2);
            }
            if (mouseX >= winX + 11 && mouseX <= winX + 29 && mouseY >= ry + 1 && mouseY <= ry + 19) {
                hovered = icon;
            }

            int tx = winX + 32;
            int maxW = leftW - 84;
            String title = icon.getHoverName().getString() + " x" + o.bundleQty() + " [" + o.linkedStock() + "]";
            g.drawString(this.font, this.font.plainSubstrByWidth(title, maxW), tx, ry + 2, TEXT_LIGHT, true);

            int priceCol = o.livePrice() < o.basePrice() * 0.97 ? LIVE_GREEN
                    : (o.livePrice() > o.basePrice() * 1.05 ? 0xFFFF8A8A : GOLD);
            String sub = String.format("%.1f CR  (%d/%d)", o.livePrice(), o.remaining(), o.maxStock());
            g.drawString(this.font, this.font.plainSubstrByWidth(sub, maxW), tx, ry + 11,
                    o.remaining() <= 0 ? TEXT_MUTED : priceCol, true);
        }

        // Right: Paginated Daily Buybacks (8 total, 4 per page)
        int buyStart = curBuyPage * buyPerPage;
        int bRowH = Math.max(30, (bodyH - 36) / buyPerPage);
        for (int i = 0; i < buyPerPage && (buyStart + i) < buys.size(); i++) {
            ClientMarketData.VendingOfferEntry o = buys.get(buyStart + i);
            int ry = bodyY + 18 + i * bRowH;
            StockMarketScreen.drawMcRecessed(g, rightX + 3, ry, rightW - 6, 25, CRT_BAR);
            StockMarketScreen.drawMcSlot(g, rightX + 5, ry + 3);
            ItemStack icon = o.displayStack();
            g.renderItem(icon, rightX + 6, ry + 4);
            if (o.bundleQty() > 1) {
                g.renderItemDecorations(this.font, icon, rightX + 6, ry + 4);
            }
            if (mouseX >= rightX + 5 && mouseX <= rightX + 23 && mouseY >= ry + 3 && mouseY <= ry + 21) {
                hovered = icon;
            }

            int tx = rightX + 26;
            int maxW = rightW - 76;
            String title = icon.getHoverName().getString() + " x" + o.bundleQty() + " [" + o.linkedStock() + "]";
            g.drawString(this.font, this.font.plainSubstrByWidth(title, maxW), tx, ry + 3, TEXT_LIGHT, true);

            String sub = String.format("+%.1f CR  [%d/%d]", o.livePrice(), o.playerHave(), o.bundleQty());
            g.drawString(this.font, this.font.plainSubstrByWidth(sub, maxW), tx, ry + 13,
                    o.playerHave() >= o.bundleQty() ? LIVE_GREEN : TEXT_MUTED, true);
        }

        g.drawString(this.font, this.font.plainSubstrByWidth(
                Component.translatable("gui.mc_stock_market.vending.market_note").getString(), rightW - 10),
                rightX + 5, bodyY + bodyH - 13, MC_INK, false);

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
