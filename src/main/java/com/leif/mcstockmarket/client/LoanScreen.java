package com.leif.mcstockmarket.client;

import com.leif.mcstockmarket.core.MarketEngine;
import com.leif.mcstockmarket.core.TraderRank;
import com.leif.mcstockmarket.network.TradeActionPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Dedicated Commercial Bank Loan Center Screen (v1.5.0):
 * - Fixed right-edge warning text overflow & bottom tips clipping across ALL GUI scales
 * - Minimalist controls: custom CR amount [EditBox] + single [MAX] button (no 100/500/1000 clutter)
 * - Prominent floating in-GUI Success/Failure feedback banner.
 * - Press E or ESC to close immediately.
 */
public class LoanScreen extends Screen {
    private static final int MC_BG_INNER = StockMarketScreen.MC_BG_INNER;
    private static final int MC_INK = StockMarketScreen.MC_INK;
    private static final int CRT_BAR = StockMarketScreen.CRT_BAR;
    private static final int TEXT_LIGHT = StockMarketScreen.TEXT_LIGHT;
    private static final int TEXT_MUTED = StockMarketScreen.TEXT_MUTED;
    private static final int GOLD = StockMarketScreen.GOLD;

    private String loanAmountText = "500";
    private EditBox amountBox;

    private int winX, winY, winW, winH;
    private int leftW, rightX, rightW;
    private int topBarH = 26;
    private int bodyTop, bodyH;
    private int leftProfileH, rightHeaderH, tipsBoxY;

    public LoanScreen() {
        super(Component.translatable("gui.mc_stock_market.loan_title"));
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

        leftW = Math.max(174, (int) (winW * 0.42));
        rightX = winX + leftW + 6;
        rightW = winW - leftW - 12;

        bodyTop = winY + topBarH + 5;
        bodyH = winH - topBarH - 11;

        leftProfileH = Math.min(114, Math.max(102, (int) (bodyH * 0.54)));
        rightHeaderH = 50;
        tipsBoxY = bodyTop + 132;

        rebuildDynamicWidgets();
    }

    private void rebuildDynamicWidgets() {
        boolean amtWasFocused = amountBox != null && amountBox.isFocused();
        if (amountBox != null) {
            loanAmountText = amountBox.getValue();
        }
        amountBox = null;
        this.clearWidgets();

        // Minimalist Custom CR Amount EditBox + single [MAX] button!
        int row1Y = bodyTop + rightHeaderH + 8;
        int maxBtnW = 56;
        int boxX = rightX + 54;
        int boxW = Math.max(76, rightX + rightW - 5 - maxBtnW - 4 - boxX);
        amountBox = new EditBox(this.font, boxX, row1Y, boxW, 15, Component.translatable("gui.mc_stock_market.loan.amt_lbl"));
        amountBox.setMaxLength(7);
        amountBox.setFilter(s -> s.isEmpty() || s.matches("\\d{1,7}"));
        amountBox.setValue(loanAmountText);
        amountBox.setResponder(s -> loanAmountText = s);
        addRenderableWidget(amountBox);
        if (amtWasFocused) {
            this.setFocused(amountBox);
            amountBox.setFocused(true);
        }

        addRenderableWidget(Button.builder(Component.translatable("gui.mc_stock_market.trade.max"), b -> {
            double avail = Math.max(0.0, ClientMarketData.loanLimit() - ClientMarketData.loanPrincipal());
            int val = Math.max(100, (int) Math.floor(avail));
            loanAmountText = String.valueOf(val);
            if (amountBox != null) amountBox.setValue(loanAmountText);
        }).bounds(rightX + rightW - 5 - maxBtnW, row1Y, maxBtnW, 15).build());

        // Primary Loan Action Buttons: Borrow | Repay | Repay All
        int row3Y = row1Y + 32;
        int halfW = (rightW - 14) / 2;
        addRenderableWidget(Button.builder(
                Component.translatable("gui.mc_stock_market.loan.exec_borrow"),
                b -> sendAction("LOAN_BORROW", parseLoanAmount())
        ).bounds(rightX + 5, row3Y, halfW, 16).build());

        addRenderableWidget(Button.builder(
                Component.translatable("gui.mc_stock_market.loan.exec_repay"),
                b -> sendAction("LOAN_REPAY", parseLoanAmount())
        ).bounds(rightX + 9 + halfW, row3Y, rightW - halfW - 14, 16).build());

        int row4Y = row3Y + 19;
        Button repayAll = Button.builder(
                Component.translatable("gui.mc_stock_market.loan.exec_repay_all"),
                b -> sendAction("LOAN_REPAY", -1)
        ).bounds(rightX + 5, row4Y, rightW - 10, 16).build();
        repayAll.active = ClientMarketData.loanTotalDebt() > 0.01;
        addRenderableWidget(repayAll);
    }

    private int parseLoanAmount() {
        if (loanAmountText == null || loanAmountText.isBlank()) return 100;
        try {
            return Math.max(1, Math.min(10_000_000, Integer.parseInt(loanAmountText.trim())));
        } catch (NumberFormatException e) {
            return 100;
        }
    }

    private void sendAction(String action, int amount) {
        PacketDistributor.sendToServer(new TradeActionPayload(action, "CR", amount, 0.0, 0));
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
        } else if (modeClicked == 1) {
            StockMarketScreen.playClickSound();
            Minecraft.getInstance().setScreen(new FxScreen());
            return true;
        } else if (modeClicked == 3) {
            StockMarketScreen.playClickSound();
            Minecraft.getInstance().setScreen(new PositionsScreen());
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);

        StockMarketScreen.renderTopModeTabs(g, this.font, winX, winY, winW, 2, mouseX, mouseY);
        StockMarketScreen.drawMcWindow(g, winX, winY, winW, winH);
        StockMarketScreen.drawMcRecessed(g, winX + 5, winY + 5, winW - 10, topBarH - 4, CRT_BAR);

        // Left Credit Profile Panel
        StockMarketScreen.drawMcRecessed(g, winX + 5, bodyTop, leftW - 3, bodyH, MC_BG_INNER);
        StockMarketScreen.drawMcRecessed(g, winX + 9, bodyTop + 4, leftW - 11, leftProfileH, CRT_BAR);
        int rulesY = bodyTop + leftProfileH + 8;
        int rulesH = Math.max(40, bodyTop + bodyH - rulesY - 4);
        StockMarketScreen.drawMcRecessed(g, winX + 9, rulesY, leftW - 11, rulesH, CRT_BAR);

        // Right Loan Operations Panel
        StockMarketScreen.drawMcRecessed(g, rightX, bodyTop, rightW, bodyH, MC_BG_INNER);
        StockMarketScreen.drawMcRecessed(g, rightX + 4, bodyTop + 4, rightW - 8, rightHeaderH, CRT_BAR);
        int tipsH = Math.max(36, bodyTop + bodyH - tipsBoxY - 4);
        StockMarketScreen.drawMcRecessed(g, rightX + 4, tipsBoxY, rightW - 8, tipsH, CRT_BAR);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        renderHeader(g);
        renderCreditProfile(g);
        renderLoanDesk(g);

        // Prominent in-GUI Success/Failure Notification Banner
        StockMarketScreen.renderFeedbackBanner(g, this.font, winX, winY, winW);
    }

    private void renderHeader(GuiGraphics g) {
        g.renderItem(new ItemStack(Items.GOLD_INGOT), winX + 8, winY + 8);
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.loan_title"),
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

    private void renderCreditProfile(GuiGraphics g) {
        int lx = winX + 14;
        int maxW = leftW - 22;

        TraderRank[] ranks = TraderRank.values();
        TraderRank rank = ranks[Math.max(0, Math.min(ranks.length - 1, ClientMarketData.rankOrdinal()))];
        String cleanRank = StockMarketScreen.stripFormatting(Component.translatable(rank.getTranslationKey()).getString());

        double limit = Math.max(1.0, ClientMarketData.loanLimit());
        double principal = ClientMarketData.loanPrincipal();
        double interest = ClientMarketData.loanInterest();
        double totalDebt = ClientMarketData.loanTotalDebt();
        double avail = Math.max(0.0, limit - principal);
        long remDays = totalDebt > 0.01
                ? Math.max(0L, (ClientMarketData.loanDueTick() - ClientMarketData.marketTick()) / MarketEngine.TICKS_PER_DAY)
                : 0L;

        g.drawString(this.font, Component.translatable("gui.mc_stock_market.loan.profile_title", cleanRank),
                lx, bodyTop + 9, GOLD, true);
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.loan.credit_limit",
                String.format("%.0f", limit)), lx, bodyTop + 22, TEXT_LIGHT, true);
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.loan.available",
                String.format("%.1f", avail)), lx, bodyTop + 33, StockMarketScreen.LIVE_GREEN_BRIGHT, true);

        double usedRatio = Math.min(1.0, principal / limit);
        StockMarketScreen.drawMcXpBar(g, lx, bodyTop + 45, maxW, 6, usedRatio,
                usedRatio > 0.85 ? 0xFFFF5555 : (usedRatio > 0.5 ? GOLD : 0xFF38BDF8));

        g.drawString(this.font, Component.translatable("gui.mc_stock_market.loan.principal_line",
                String.format("%.2f", principal)), lx, bodyTop + 56, TEXT_LIGHT, true);
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.loan.interest_line",
                String.format("%.2f", interest)), lx, bodyTop + 67, interest > 0.01 ? GOLD : TEXT_MUTED, true);
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.loan.total_line",
                String.format("%.2f", totalDebt)), lx, bodyTop + 78, totalDebt > 0.01 ? 0xFFFFB84D : TEXT_MUTED, true);

        int statusCol = ClientMarketData.loanOverdue() ? 0xFFFF5555 : (totalDebt > 0.01 ? GOLD : StockMarketScreen.LIVE_GREEN_BRIGHT);
        Component termLbl = ClientMarketData.loanOverdue()
                ? Component.translatable("gui.mc_stock_market.loan.status_overdue")
                : (totalDebt > 0.01
                ? Component.translatable("gui.mc_stock_market.loan.status_days", remDays)
                : Component.translatable("gui.mc_stock_market.loan.status_clean"));
        g.drawString(this.font, this.font.plainSubstrByWidth(termLbl.getString(), maxW),
                lx, bodyTop + 91, statusCol, true);

        int rulesY = bodyTop + leftProfileH + 13;
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.loan.rules_title"),
                lx, rulesY, 0xFFFF6B6B, true);
        Component rulesBody = Component.translatable("gui.mc_stock_market.loan.rules_body");
        int ry = rulesY + 12;
        for (FormattedCharSequence line : this.font.split(rulesBody, maxW)) {
            if (ry > bodyTop + bodyH - 12) break;
            g.drawString(this.font, line, lx, ry, TEXT_MUTED, true);
            ry += 10;
        }
    }

    private void renderLoanDesk(GuiGraphics g) {
        int rx = rightX + 8;
        int maxW = rightW - 16;
        double avail = Math.max(0.0, ClientMarketData.loanLimit() - ClientMarketData.loanPrincipal());

        g.drawString(this.font, Component.translatable("gui.mc_stock_market.loan.desk_title"),
                rx, bodyTop + 8, GOLD, true);
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.hud.loan_limit",
                String.format("%.0f", ClientMarketData.loanLimit()),
                String.format("%.1f", avail)), rx, bodyTop + 19, TEXT_LIGHT, true);

        // Strictly wrapped warning text inside rightHeaderH so it NEVER overflows the right border!
        List<FormattedCharSequence> warnLines = this.font.split(
                Component.translatable("gui.mc_stock_market.loan_warning"), maxW);
        int wy = bodyTop + 31;
        for (int i = 0; i < Math.min(2, warnLines.size()); i++) {
            g.drawString(this.font, warnLines.get(i), rx, wy + i * 9, 0xFFFF8A8A, true);
        }

        int row1Y = bodyTop + rightHeaderH + 8;
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.loan.amt_lbl"),
                rightX + 6, row1Y + 4, MC_INK, false);

        int amt = parseLoanAmount();
        double dailyInterest = amt * 0.015;
        Component prev = Component.translatable("gui.mc_stock_market.loan.preview",
                amt, String.format("%.2f", dailyInterest));
        g.drawString(this.font, this.font.plainSubstrByWidth(prev.getString(), maxW),
                rightX + 6, row1Y + 19, MC_INK, false);

        // Bottom-right Credit Tips box (strictly wrapped inside remaining height!)
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.loan.tips_title"),
                rx, tipsBoxY + 5, GOLD, true);
        Component tipsBody = Component.translatable("gui.mc_stock_market.loan.tips_body");
        int ty = tipsBoxY + 17;
        for (FormattedCharSequence line : this.font.split(tipsBody, maxW)) {
            if (ty > bodyTop + bodyH - 12) break;
            g.drawString(this.font, line, rx, ty, TEXT_MUTED, true);
            ty += 10;
        }
    }
}
