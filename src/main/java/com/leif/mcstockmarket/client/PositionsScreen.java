package com.leif.mcstockmarket.client;

import com.leif.mcstockmarket.network.TradeActionPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Dedicated Full-Window Portfolio & Positions Hall (v1.5.1):
 * Accessible directly from the 4th top creative-style mode tab:
 * [Stock Exchange] | [Central Bank FX] | [Commercial Loans] | [Positions]
 * Displays EVERY Spot holding, Stock Long/Short contract, and FX Long/Short contract
 * in a spacious paginated table with category filters, 1-click Close/Sell, and Close-All!
 */
public class PositionsScreen extends Screen {
    private static final int MC_BG_INNER = StockMarketScreen.MC_BG_INNER;
    private static final int MC_INK = StockMarketScreen.MC_INK;
    private static final int CRT_BAR = StockMarketScreen.CRT_BAR;
    private static final int TEXT_LIGHT = StockMarketScreen.TEXT_LIGHT;
    private static final int TEXT_MUTED = StockMarketScreen.TEXT_MUTED;
    private static final int GOLD = StockMarketScreen.GOLD;

    private static final int FILTER_ALL = 0;
    private static final int FILTER_SPOT = 1;
    private static final int FILTER_STOCK_CONTRACTS = 2;
    private static final int FILTER_FX_CONTRACTS = 3;
    private static final int FILTER_OPTIONS = 4;

    private record PosRow(
            String kind,       // "SPOT", "STOCK_CONTRACT", "FX_CONTRACT", "OPTION"
            String id,         // stockCode or UUID
            String tag,
            String symbol,
            String qtyText,
            String priceText,
            double pnl,
            String closeAction
    ) {}

    private int activeFilter = FILTER_ALL;
    private int currentPage = 0;

    private int winX, winY, winW, winH;
    private int topBarH = 26;
    private int summaryY, summaryH = 20;
    private int controlsY;
    private int tableY, tableH;

    public PositionsScreen() {
        super(Component.translatable("gui.mc_stock_market.positions_title"));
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

        summaryY = winY + topBarH + 4;
        controlsY = summaryY + summaryH + 5;
        tableY = controlsY + 18;
        tableH = Math.max(80, winY + winH - 6 - tableY);

        rebuildDynamicWidgets();
    }

    private int rowsPerPage() {
        return Math.max(4, (tableH - 18) / 18);
    }

    private List<PosRow> collectRows() {
        List<PosRow> out = new ArrayList<>();
        if (activeFilter == FILTER_ALL || activeFilter == FILTER_SPOT) {
            for (ClientMarketData.StockEntry s : ClientMarketData.stocks()) {
                if (s.shares() > 0) {
                    double pnl = (s.price() - s.avgCost()) * s.shares();
                    String tag = "[" + Component.translatable("gui.mc_stock_market.pos.tag_spot").getString() + "]";
                    out.add(new PosRow("SPOT", s.code(), tag, s.code(),
                            "x" + s.shares(),
                            String.format("%.1f -> %.1f", s.avgCost(), s.price()),
                            pnl, "SELL_SPOT"));
                }
            }
        }
        if (activeFilter == FILTER_ALL || activeFilter == FILTER_STOCK_CONTRACTS) {
            for (ClientMarketData.LeveragedEntry p : ClientMarketData.leveragedPositions()) {
                String dir = Component.translatable(p.isShort()
                        ? "gui.mc_stock_market.trade.dir_short" : "gui.mc_stock_market.trade.dir_long").getString();
                double curPrice = findStockPrice(p.code(), p.entry());
                out.add(new PosRow("STOCK_CONTRACT", p.id(),
                        String.format("[%s %dx]", dir, p.leverage()), p.code(),
                        "x" + p.shares(),
                        String.format("%.1f -> %.1f", p.entry(), curPrice),
                        p.pnl(), "CLOSE_MARGIN"));
            }
        }
        if (activeFilter == FILTER_ALL || activeFilter == FILTER_FX_CONTRACTS) {
            for (ClientMarketData.FxPositionEntry fp : ClientMarketData.fxPositions()) {
                String dir = Component.translatable(fp.isShort()
                        ? "gui.mc_stock_market.pos.tag_fx_short" : "gui.mc_stock_market.pos.tag_fx_long").getString();
                out.add(new PosRow("FX_CONTRACT", fp.id(),
                        String.format("[%s %dx]", dir, fp.leverage()), fp.pairCode(),
                        "x" + fp.units(),
                        String.format("%.1f -> %.1f", fp.entryRate(), fp.currentRate()),
                        fp.pnl(), "CLOSE_FX_POS"));
            }
        }
        if (activeFilter == FILTER_ALL || activeFilter == FILTER_OPTIONS) {
            for (ClientMarketData.OptionEntry opt : ClientMarketData.options()) {
                String dir = "CALL".equals(opt.direction())
                        ? Component.translatable("gui.mc_stock_market.opt.call_short").getString()
                        : Component.translatable("gui.mc_stock_market.opt.put_short").getString();
                boolean itm = opt.inTheMoney();
                double estPnl = itm ? (opt.premium() * opt.multiplier() - opt.premium()) : -opt.premium();
                out.add(new PosRow("OPTION", opt.id(),
                        String.format("[%s %.1fx]", dir, opt.multiplier()),
                        opt.stockCode(),
                        String.format("%.0fCR", opt.premium()),
                        String.format("K%.1f D%d %s", opt.strike(), opt.expiryDay(), itm ? "ITM" : "OTM"),
                        estPnl, "AUTO"));
            }
        }
        return out;
    }

    private static double findStockPrice(String code, double fallback) {
        for (ClientMarketData.StockEntry s : ClientMarketData.stocks()) {
            if (s.code().equalsIgnoreCase(code)) return s.price();
        }
        return fallback;
    }

    private void rebuildDynamicWidgets() {
        this.clearWidgets();

        // Board Meeting button in the summary bar (right side)
        int boardCount = ClientMarketData.boardProposals().size();
        Component boardLbl = boardCount > 0
                ? Component.translatable("gui.mc_stock_market.board.btn_n", boardCount)
                : Component.translatable("gui.mc_stock_market.board.btn");
        addRenderableWidget(Button.builder(boardLbl, b -> sendAction("OPEN_BOARD", "", 0))
                .bounds(winX + winW - 95, summaryY + 2, 87, 16).build());

        // Filter buttons on left: [All] [Spot] [Stock] [FX] [Options]
        String[] filterKeys = {
                "gui.mc_stock_market.pos.filter_all",
                "gui.mc_stock_market.pos.filter_spot",
                "gui.mc_stock_market.pos.filter_stock_contracts",
                "gui.mc_stock_market.pos.filter_fx_contracts",
                "gui.mc_stock_market.pos.filter_options"
        };
        int fx = winX + 7;
        int[] widths = {36, 40, 60, 56, 54};
        for (int i = 0; i < filterKeys.length; i++) {
            final int idx = i;
            Button fb = Button.builder(Component.translatable(filterKeys[i]), b -> {
                activeFilter = idx;
                currentPage = 0;
                rebuildDynamicWidgets();
            }).bounds(fx, controlsY, widths[i], 15).build();
            fb.active = (activeFilter != idx);
            addRenderableWidget(fb);
            fx += widths[i] + 2;
        }

        List<PosRow> rows = collectRows();
        int perPage = rowsPerPage();
        int totalPages = Math.max(1, (rows.size() + perPage - 1) / perPage);
        if (currentPage >= totalPages) currentPage = totalPages - 1;
        if (currentPage < 0) currentPage = 0;

        // Close-All Contracts button on far right
        int closeAllW = 72;
        int closeAllX = winX + winW - 7 - closeAllW;
        Button closeAllBtn = Button.builder(Component.translatable("gui.mc_stock_market.pos.close_all"), b -> {
            if (!ClientMarketData.leveragedPositions().isEmpty()) {
                sendAction("CLOSE_ALL_MARGIN", "ALL", 0);
            }
            if (!ClientMarketData.fxPositions().isEmpty()) {
                sendAction("CLOSE_ALL_FX_POS", "ALL", 0);
            }
        }).bounds(closeAllX, controlsY, closeAllW, 15).build();
        closeAllBtn.active = !ClientMarketData.leveragedPositions().isEmpty() || !ClientMarketData.fxPositions().isEmpty();
        addRenderableWidget(closeAllBtn);

        // Pagination [<] page [>]
        int nextX = closeAllX - 19;
        int prevX = nextX - 46;
        Button prevBtn = Button.builder(Component.literal("<"), b -> {
            if (currentPage > 0) {
                currentPage--;
                rebuildDynamicWidgets();
            }
        }).bounds(prevX, controlsY, 15, 15).build();
        prevBtn.active = currentPage > 0;
        addRenderableWidget(prevBtn);

        Button nextBtn = Button.builder(Component.literal(">"), b -> {
            if (currentPage < totalPages - 1) {
                currentPage++;
                rebuildDynamicWidgets();
            }
        }).bounds(nextX, controlsY, 15, 15).build();
        nextBtn.active = currentPage < totalPages - 1;
        addRenderableWidget(nextBtn);

        // Per-row Close / Sell-All buttons inside spacious table (Options settle automatically)
        int start = currentPage * perPage;
        int end = Math.min(rows.size(), start + perPage);
        for (int i = start; i < end; i++) {
            PosRow row = rows.get(i);
            if ("OPTION".equals(row.kind())) continue;
            int ry = tableY + 16 + (i - start) * 18;
            Component btnLbl = "SPOT".equals(row.kind())
                    ? Component.translatable("gui.mc_stock_market.pos.sell_all_short")
                    : Component.translatable("gui.mc_stock_market.btn.close");
            addRenderableWidget(Button.builder(btnLbl, b -> {
                if ("SPOT".equals(row.kind())) {
                    sendAction("SELL_SPOT", row.id(), -1);
                } else {
                    sendAction(row.closeAction(), row.id(), 0);
                }
            }).bounds(winX + winW - 56, ry, 46, 14).build());
        }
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
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int modeClicked = StockMarketScreen.hitTestTopModeTabs(winX, winY, winW, mouseX, mouseY);
        if (modeClicked >= 0 && modeClicked != 3 && StockMarketScreen.handleTopModeTabClick(modeClicked)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, 0xA0000000);

        // Top Mode Tabs (Positions active = 3)
        StockMarketScreen.renderTopModeTabs(g, this.font, winX, winY, winW, 3, mouseX, mouseY);
        StockMarketScreen.drawMcWindow(g, winX, winY, winW, winH);
        StockMarketScreen.drawMcRecessed(g, winX + 5, winY + 5, winW - 10, topBarH - 4, CRT_BAR);

        // Portfolio Summary bar
        StockMarketScreen.drawMcRecessed(g, winX + 5, summaryY, winW - 10, summaryH, CRT_BAR);

        // Main spacious table area
        StockMarketScreen.drawMcRecessed(g, winX + 5, controlsY - 2, winW - 10, winY + winH - 5 - (controlsY - 2), MC_BG_INNER);
        StockMarketScreen.drawMcRecessed(g, winX + 8, tableY, winW - 16, tableH - 2, CRT_BAR);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        renderHeader(g);
        renderSummaryBar(g);
        renderPositionsTable(g);

        StockMarketScreen.renderFeedbackBanner(g, this.font, winX, winY, winW);
    }

    private void renderHeader(GuiGraphics g) {
        g.renderItem(new ItemStack(Items.CHEST), winX + 8, winY + 8);
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.positions_title"),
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

    private void renderSummaryBar(GuiGraphics g) {
        int stockContracts = ClientMarketData.leveragedPositions().size();
        int fxContracts = ClientMarketData.fxPositions().size();
        double unreal = ClientMarketData.unrealizedPnl();
        Component summary = Component.translatable("gui.mc_stock_market.pos.summary_bar",
                String.format("%.1f", ClientMarketData.portfolioValue()),
                stockContracts,
                fxContracts,
                String.format("%+.1f", unreal));
        g.drawString(this.font, this.font.plainSubstrByWidth(summary.getString(), winW - 112),
                winX + 11, summaryY + 6, StockMarketScreen.priceColorLightStatic(unreal), true);
    }

    private void renderPositionsTable(GuiGraphics g) {
        List<PosRow> rows = collectRows();
        int perPage = rowsPerPage();
        int totalPages = Math.max(1, (rows.size() + perPage - 1) / perPage);
        int curPage = Math.max(0, Math.min(totalPages - 1, currentPage));

        // Page indicator centered between [<] and [>]
        int closeAllX = winX + winW - 7 - 72;
        int pageCenterX = closeAllX - 19 - 15;
        String pStr = (curPage + 1) + "/" + totalPages;
        g.drawString(this.font, pStr, pageCenterX - this.font.width(pStr) / 2, controlsY + 4, MC_INK, false);

        // Table column header
        int colTag = winX + 13;
        int colSym = winX + 86;
        int colQty = winX + 148;
        int colPrice = winX + 198;
        int colPnl = winX + 314;
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.pos.col_type"), colTag, tableY + 4, TEXT_MUTED, true);
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.pos.col_sym"), colSym, tableY + 4, TEXT_MUTED, true);
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.pos.col_qty"), colQty, tableY + 4, TEXT_MUTED, true);
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.pos.col_price"), colPrice, tableY + 4, TEXT_MUTED, true);
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.pos.col_pnl"), colPnl, tableY + 4, TEXT_MUTED, true);
        g.fill(winX + 11, tableY + 14, winX + winW - 11, tableY + 15, 0x33FFFFFF);

        if (rows.isEmpty()) {
            g.drawString(this.font, Component.translatable("gui.mc_stock_market.pos.empty"),
                    winX + 14, tableY + 26, TEXT_MUTED, true);
            return;
        }

        int start = curPage * perPage;
        int end = Math.min(rows.size(), start + perPage);
        for (int i = start; i < end; i++) {
            PosRow r = rows.get(i);
            int ry = tableY + 19 + (i - start) * 18;
            if ((i - start) % 2 == 1) {
                g.fill(winX + 10, ry - 3, winX + winW - 10, ry + 13, 0x18FFFFFF);
            }
            int tagCol = switch (r.kind()) {
                case "SPOT" -> 0xFF38BDF8;
                case "FX_CONTRACT" -> GOLD;
                case "OPTION" -> 0xFF4ADE80;
                default -> 0xFFE879F9;
            };
            g.drawString(this.font, r.tag(), colTag, ry, tagCol, true);
            g.drawString(this.font, r.symbol(), colSym, ry, TEXT_LIGHT, true);
            g.drawString(this.font, r.qtyText(), colQty, ry, TEXT_LIGHT, true);
            g.drawString(this.font, r.priceText(), colPrice, ry, TEXT_MUTED, true);
            String pnlStr = String.format("%+.1f CR", r.pnl());
            g.drawString(this.font, pnlStr, colPnl, ry, StockMarketScreen.priceColorLightStatic(r.pnl()), true);
            if ("OPTION".equals(r.kind())) {
                Component autoLbl = Component.translatable("gui.mc_stock_market.opt.auto_settle");
                g.drawString(this.font, autoLbl, winX + winW - 54, ry, GOLD, true);
            }
        }
    }
}
