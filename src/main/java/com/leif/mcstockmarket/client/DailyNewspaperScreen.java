package com.leif.mcstockmarket.client;

import com.leif.mcstockmarket.core.MacroSeason;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * v1.9.1 "The Block Street Daily" Newspaper Screen (100% razor-sharp, ZERO Gaussian blur!):
 * Opened directly by right-clicking DailyNewspaperItem in your backpack, via top tab [Daily], or /stock daily.
 */
public class DailyNewspaperScreen extends Screen {
    private static final int W = 352;
    private static final int H = 228;

    public DailyNewspaperScreen() {
        super(Component.translatable("gui.mc_stock_market.newspaper.title"));
    }

    @Override
    protected void init() {
        super.init();
        int x0 = (this.width - W) / 2;
        int y0 = (this.height - H) / 2;

        addRenderableWidget(Button.builder(
                Component.translatable("gui.mc_stock_market.close"),
                b -> this.onClose()
        ).bounds(x0 + W - 62, y0 + H - 22, 52, 16).build());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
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
        // Intentionally do NOT call super.renderBackground() so MC 1.21.1's Gaussian blur shader NEVER fogs the newspaper!
        g.fill(0, 0, this.width, this.height, 0xB0090D14);
        int x0 = (this.width - W) / 2;
        int y0 = (this.height - H) / 2;

        // Crisp warm editorial newsprint broadsheet with dark charcoal ink borders
        g.fill(x0 - 3, y0 - 3, x0 + W + 3, y0 + H + 3, 0xFF3E3529);
        g.fill(x0, y0, x0 + W, y0 + H, 0xFFF3EBD8);
        g.renderOutline(x0 + 4, y0 + 4, W - 8, H - 8, 0xFF5C4F3E);

        // Double editorial divider rule & Macro Banner box
        g.fill(x0 + 8, y0 + 32, x0 + W - 8, y0 + 34, 0xFF2B241C);
        g.fill(x0 + 8, y0 + 35, x0 + W - 8, y0 + 36, 0xFF7A6D5C);
        g.fill(x0 + 10, y0 + 40, x0 + W - 10, y0 + 68, 0xFFE6DCC5);
        g.renderOutline(x0 + 10, y0 + 40, W - 20, 28, 0xFF9C8B74);

        // Center column rule
        int midX = x0 + W / 2;
        g.fill(midX, y0 + 74, midX + 1, y0 + H - 28, 0xFFB8A992);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Render crisp zero-blur backdrop + buttons FIRST, then sharp text on top!
        super.render(g, mouseX, mouseY, partialTick);

        int x0 = (this.width - W) / 2;
        int y0 = (this.height - H) / 2;
        int midX = x0 + W / 2;

        // Masthead
        g.drawCenteredString(this.font, Component.translatable("gui.mc_stock_market.newspaper.masthead"),
                x0 + W / 2, y0 + 9, 0xFF1F1A14);
        String edStr = Component.translatable("gui.mc_stock_market.newspaper.edition",
                ClientMarketData.newspaperEdition()).getString();
        g.drawString(this.font, edStr, x0 + 10, y0 + 21, 0xFF574B3C, false);

        MacroSeason season = MacroSeason.byId(ClientMarketData.macroSeasonId());
        String seasonBadge = Component.translatable(season.getNameTranslationKey()).getString()
                + " (" + ClientMarketData.macroDaysLeft() + "d)";
        g.drawString(this.font, seasonBadge, x0 + W - 10 - this.font.width(seasonBadge), y0 + 21, 0xFF9A3412, false);

        // Macro Economy Banner text
        g.drawString(this.font, Component.translatable(season.getDescTranslationKey()),
                x0 + 15, y0 + 44, 0xFF292018, false);
        String macroRates = Component.translatable("gui.mc_stock_market.newspaper.macro_rates",
                String.format("%.0f", season.getLoanInterestMultiplier() * 100.0),
                String.format("%.0f", season.getVendingSellMultiplier() * 100.0),
                String.format("%.0f", season.getVendingBuybackMultiplier() * 100.0)).getString();
        g.drawString(this.font, macroRates, x0 + 15, y0 + 56, 0xFF5B4A38, false);

        // LEFT COLUMN: Top Gainer & Loser + Headlines
        int lx = x0 + 12;
        int ly = y0 + 75;
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.newspaper.col_market"),
                lx, ly, 0xFF1F1A14, false);
        ly += 12;

        List<ClientMarketData.StockEntry> stocks = ClientMarketData.stocks();
        ClientMarketData.StockEntry topGain = null, topLoss = null;
        for (ClientMarketData.StockEntry st : stocks) {
            if ("ETF".equals(st.code())) continue;
            if (topGain == null || st.changePct() > topGain.changePct()) topGain = st;
            if (topLoss == null || st.changePct() < topLoss.changePct()) topLoss = st;
        }
        if (topGain != null) {
            String gLine = Component.translatable("gui.mc_stock_market.newspaper.top_gain",
                    topGain.code(), String.format("%.1f", topGain.price()),
                    String.format("%+.1f", topGain.changePct() * 100.0)).getString();
            g.drawString(this.font, gLine, lx, ly, 0xFFB91C1C, false);
            ly += 11;
        }
        if (topLoss != null) {
            String lLine = Component.translatable("gui.mc_stock_market.newspaper.top_loss",
                    topLoss.code(), String.format("%.1f", topLoss.price()),
                    String.format("%+.1f", topLoss.changePct() * 100.0)).getString();
            g.drawString(this.font, lLine, lx, ly, 0xFF15803D, false);
            ly += 14;
        }

        g.drawString(this.font, Component.translatable("gui.mc_stock_market.newspaper.col_headlines"),
                lx, ly, 0xFF1F1A14, false);
        ly += 11;
        List<String> heads = ClientMarketData.headlines();
        int maxW = (W / 2) - 20;
        for (int i = 0; i < Math.min(3, heads.size()); i++) {
            String clean = heads.get(i).replaceAll("§.", "");
            List<net.minecraft.util.FormattedCharSequence> wrapped = this.font.split(Component.literal("• " + clean), maxW);
            for (int w = 0; w < Math.min(2, wrapped.size()) && ly < y0 + H - 30; w++) {
                g.drawString(this.font, wrapped.get(w), lx, ly, 0xFF3E3529, false);
                ly += 10;
            }
        }

        // RIGHT COLUMN: Vending Daily Spotlight + Server Pulse
        int rx = midX + 8;
        int ry = y0 + 75;
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.newspaper.col_vending"),
                rx, ry, 0xFF1F1A14, false);
        ry += 12;

        String spot1 = ClientMarketData.newspaperSpotSell1();
        String spot2 = ClientMarketData.newspaperSpotSell2();
        String spotBuy = ClientMarketData.newspaperSpotBuyback();
        if (!spot1.isEmpty()) {
            g.drawString(this.font, "• " + trimFit(spot1, maxW), rx, ry, 0xFF3E3529, false);
            ry += 11;
        }
        if (!spot2.isEmpty()) {
            g.drawString(this.font, "• " + trimFit(spot2, maxW), rx, ry, 0xFF3E3529, false);
            ry += 11;
        }
        if (!spotBuy.isEmpty()) {
            g.drawString(this.font, "★ " + trimFit(spotBuy, maxW), rx, ry, 0xFF9A3412, false);
            ry += 15;
        }

        g.drawString(this.font, Component.translatable("gui.mc_stock_market.newspaper.col_pulse"),
                rx, ry, 0xFF1F1A14, false);
        ry += 12;
        long curDay = ClientMarketData.marketTick() / 24_000L;
        long nextEarn = ClientMarketData.lastEarningsDay() + ClientMarketData.earningsPeriodDays();
        long daysToEarn = Math.max(1L, nextEarn - curDay);
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.newspaper.earnings_cd", daysToEarn),
                rx, ry, 0xFF3E3529, false);
        ry += 11;

        String leader = ClientMarketData.newspaperRichLeader();
        if (!leader.isEmpty()) {
            g.drawString(this.font, trimFit(leader, maxW), rx, ry, 0xFF7C2D12, false);
            ry += 11;
        }
        if (ClientMarketData.shortSniperActive()) {
            g.drawString(this.font, Component.translatable("gui.mc_stock_market.newspaper.sniper_ready"),
                    rx, ry, 0xFF6B21A8, false);
        }

        g.drawString(this.font, Component.translatable("gui.mc_stock_market.newspaper.footer"),
                x0 + 10, y0 + H - 18, 0xFF7A6D5C, false);
    }

    private String trimFit(String s, int maxPx) {
        if (this.font.width(s) <= maxPx) return s;
        String t = s;
        while (t.length() > 4 && this.font.width(t + "...") > maxPx) {
            t = t.substring(0, t.length() - 1);
        }
        return t + "...";
    }
}
