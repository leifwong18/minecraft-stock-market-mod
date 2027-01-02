package com.leif.mcstockmarket.client;

import com.leif.mcstockmarket.network.ModNetwork;
import com.leif.mcstockmarket.network.TradeActionPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Crisp zero-blur Shareholder Board Meeting & Voting Screen (v2.0.0).
 * Accessible from PositionsScreen [Board Meeting (N)] button for Tier 2 Board Directors
 * (>= 300 unlocked shares AND >= 50,000 CR market value).
 */
public class BoardMeetingScreen extends Screen {
    private static final int W = 356;
    private static final int H = 228;

    public BoardMeetingScreen() {
        super(Component.translatable("gui.mc_stock_market.board.title"));
    }

    @Override
    protected void init() {
        super.init();
        int x0 = (this.width - W) / 2;
        int y0 = (this.height - H) / 2;

        List<ClientMarketData.BoardProposalEntry> props = ClientMarketData.boardProposals();
        for (int i = 0; i < Math.min(2, props.size()); i++) {
            ClientMarketData.BoardProposalEntry p = props.get(i);
            int cardY = y0 + 42 + i * 76;
            final String pid = p.proposalId();

            Button btnA = Button.builder(
                    Component.translatable("gui.mc_stock_market.board.vote_a"),
                    b -> PacketDistributor.sendToServer(new TradeActionPayload("BOARD_VOTE", pid, 1, 0.0, 0))
            ).bounds(x0 + 16, cardY + 48, 152, 18).build();
            btnA.active = p.eligible() && !p.playerVoted();
            addRenderableWidget(btnA);

            Button btnB = Button.builder(
                    Component.translatable("gui.mc_stock_market.board.vote_b"),
                    b -> PacketDistributor.sendToServer(new TradeActionPayload("BOARD_VOTE", pid, 0, 0.0, 0))
            ).bounds(x0 + W - 168, cardY + 48, 152, 18).build();
            btnB.active = p.eligible() && !p.playerVoted();
            addRenderableWidget(btnB);
        }

        addRenderableWidget(Button.builder(
                Component.translatable("gui.mc_stock_market.tab.positions"),
                b -> PacketDistributor.sendToServer(new TradeActionPayload("OPEN_SCREEN", "", ModNetwork.SCREEN_POSITIONS, 0.0, 0))
        ).bounds(x0 + 12, y0 + H - 24, 96, 18).build());

        addRenderableWidget(Button.builder(
                Component.translatable("gui.mc_stock_market.close"),
                b -> this.onClose()
        ).bounds(x0 + W - 76, y0 + H - 24, 64, 18).build());
    }

    public void refreshFromSync() {
        this.rebuildWidgets();
    }

    @Override
    public boolean isPauseScreen() { return false; }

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
        // Zero Gaussian blur: Wall Street dark navy & gold boardroom theme
        g.fill(0, 0, this.width, this.height, 0xB0090C14);
        int x0 = (this.width - W) / 2;
        int y0 = (this.height - H) / 2;
        g.fill(x0 - 2, y0 - 2, x0 + W + 2, y0 + H + 2, 0xFFD97706);
        g.fill(x0, y0, x0 + W, y0 + H, 0xFF131926);
        g.fill(x0, y0, x0 + W, y0 + 24, 0xFF0D111B);
        g.fill(x0, y0 + 24, x0 + W, y0 + 25, 0xFFF59E0B);

        List<ClientMarketData.BoardProposalEntry> props = ClientMarketData.boardProposals();
        for (int i = 0; i < Math.min(2, props.size()); i++) {
            int cardY = y0 + 42 + i * 76;
            g.fill(x0 + 10, cardY, x0 + W - 10, cardY + 70, 0xFF1B2436);
            g.renderOutline(x0 + 10, cardY, W - 20, 70, 0xFFCA8A04);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int x0 = (this.width - W) / 2;
        int y0 = (this.height - H) / 2;

        g.drawString(this.font, Component.translatable("gui.mc_stock_market.board.title"),
                x0 + 12, y0 + 8, 0xFFFDE047, true);
        String dayTxt = "Day " + ClientMarketData.tradingDayCount();
        g.drawString(this.font, dayTxt, x0 + W - this.font.width(dayTxt) - 12, y0 + 8, 0xFF94A3B8, false);

        g.drawString(this.font, Component.translatable("gui.mc_stock_market.board.subtitle"),
                x0 + 12, y0 + 29, 0xFFCBD5E1, false);

        List<ClientMarketData.BoardProposalEntry> props = ClientMarketData.boardProposals();
        if (props.isEmpty()) {
            g.drawCenteredString(this.font, Component.translatable("gui.mc_stock_market.board.empty"),
                    x0 + W / 2, y0 + 100, 0xFF94A3B8);
        } else {
            for (int i = 0; i < Math.min(2, props.size()); i++) {
                ClientMarketData.BoardProposalEntry p = props.get(i);
                int cardY = y0 + 42 + i * 76;
                String kindCode = p.kind().toLowerCase();
                Component header = Component.translatable("gui.mc_stock_market.board.kind." + kindCode, p.stockCode());
                g.drawString(this.font, header, x0 + 16, cardY + 5, 0xFFFACC15, true);

                String tally = String.format("A:%d vs B:%d", p.aWeight(), p.bWeight());
                g.drawString(this.font, tally, x0 + W - 16 - this.font.width(tally), cardY + 5, 0xFF93C5FD, false);

                String descA = this.font.plainSubstrByWidth(
                        Component.translatable("gui.mc_stock_market.board.opt_a." + kindCode).getString(), W - 32);
                String descB = this.font.plainSubstrByWidth(
                        Component.translatable("gui.mc_stock_market.board.opt_b." + kindCode).getString(), W - 32);
                g.drawString(this.font, descA, x0 + 16, cardY + 19, 0xFF86EFAC, false);
                g.drawString(this.font, descB, x0 + 16, cardY + 32, 0xFFFCA5A5, false);
            }
        }

        ClientMarketData.GuiFeedback fb = ClientMarketData.activeFeedback();
        if (fb != null) {
            g.drawString(this.font, fb.message(), x0 + 114, y0 + H - 19,
                    fb.success() ? 0xFF4ADE80 : 0xFFF87171, false);
        }
    }
}
