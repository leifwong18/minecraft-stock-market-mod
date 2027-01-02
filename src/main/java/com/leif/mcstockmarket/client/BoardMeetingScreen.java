package com.leif.mcstockmarket.client;

import com.leif.mcstockmarket.network.ModNetwork;
import com.leif.mcstockmarket.network.TradeActionPayload;
import com.leif.mcstockmarket.registry.ModItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Shareholder Board Meeting & Voting Screen (MC Stone 3D UI, zero blur).
 */
public class BoardMeetingScreen extends Screen {
    private static final int W = 360;
    private static final int H = 222;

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
            int cardY = y0 + 36 + i * 76;
            final String pid = p.proposalId();

            Button btnA = Button.builder(
                    Component.translatable("gui.mc_stock_market.board.vote_a"),
                    b -> PacketDistributor.sendToServer(new TradeActionPayload("BOARD_VOTE", pid, 1, 0.0, 0))
            ).bounds(x0 + 16, cardY + 48, 154, 18).build();
            btnA.active = p.eligible() && !p.playerVoted();
            addRenderableWidget(btnA);

            Button btnB = Button.builder(
                    Component.translatable("gui.mc_stock_market.board.vote_b"),
                    b -> PacketDistributor.sendToServer(new TradeActionPayload("BOARD_VOTE", pid, 0, 0.0, 0))
            ).bounds(x0 + W - 170, cardY + 48, 154, 18).build();
            btnB.active = p.eligible() && !p.playerVoted();
            addRenderableWidget(btnB);
        }

        addRenderableWidget(Button.builder(
                Component.translatable("gui.mc_stock_market.tab.positions"),
                b -> PacketDistributor.sendToServer(new TradeActionPayload("OPEN_SCREEN", "", ModNetwork.SCREEN_POSITIONS, 0.0, 0))
        ).bounds(x0 + 10, y0 + H - 24, 96, 17).build());

        addRenderableWidget(Button.builder(
                Component.translatable("gui.mc_stock_market.close"),
                b -> this.onClose()
        ).bounds(x0 + W - 74, y0 + H - 24, 64, 17).build());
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
        g.fill(0, 0, this.width, this.height, 0xA0000000);
        int x0 = (this.width - W) / 2;
        int y0 = (this.height - H) / 2;

        StockMarketScreen.drawMcWindow(g, x0, y0, W, H);
        StockMarketScreen.drawMcRecessed(g, x0 + 6, y0 + 6, W - 12, 22, StockMarketScreen.CRT_BAR);
        StockMarketScreen.drawMcRecessed(g, x0 + 6, y0 + 32, W - 12, 160, StockMarketScreen.MC_BG_INNER);

        List<ClientMarketData.BoardProposalEntry> props = ClientMarketData.boardProposals();
        for (int i = 0; i < Math.min(2, props.size()); i++) {
            int cardY = y0 + 36 + i * 76;
            StockMarketScreen.drawMcRecessed(g, x0 + 10, cardY, W - 20, 72, StockMarketScreen.CRT_BAR);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int x0 = (this.width - W) / 2;
        int y0 = (this.height - H) / 2;

        g.renderItem(new ItemStack(ModItems.STOCK_CERTIFICATE.get()), x0 + 9, y0 + 9);
        g.drawString(this.font, Component.translatable("gui.mc_stock_market.board.title"),
                x0 + 28, y0 + 13, StockMarketScreen.GOLD, true);
        String dayTxt = "Day " + ClientMarketData.tradingDayCount();
        g.drawString(this.font, dayTxt, x0 + W - this.font.width(dayTxt) - 12, y0 + 13, StockMarketScreen.TEXT_MUTED, true);

        List<ClientMarketData.BoardProposalEntry> props = ClientMarketData.boardProposals();
        if (props.isEmpty()) {
            g.drawCenteredString(this.font, Component.translatable("gui.mc_stock_market.board.empty"),
                    x0 + W / 2, y0 + 102, StockMarketScreen.MC_INK);
        } else {
            for (int i = 0; i < Math.min(2, props.size()); i++) {
                ClientMarketData.BoardProposalEntry p = props.get(i);
                int cardY = y0 + 36 + i * 76;
                String kindCode = p.kind().toLowerCase();
                Component header = Component.translatable("gui.mc_stock_market.board.kind." + kindCode, p.stockCode());
                g.drawString(this.font, header, x0 + 16, cardY + 5, StockMarketScreen.GOLD, true);

                String tally = String.format("A:%d vs B:%d", p.aWeight(), p.bWeight());
                g.drawString(this.font, tally, x0 + W - 16 - this.font.width(tally), cardY + 5, 0xFF7DD3FC, true);

                String descA = this.font.plainSubstrByWidth(
                        Component.translatable("gui.mc_stock_market.board.opt_a." + kindCode).getString(), W - 32);
                String descB = this.font.plainSubstrByWidth(
                        Component.translatable("gui.mc_stock_market.board.opt_b." + kindCode).getString(), W - 32);
                g.drawString(this.font, descA, x0 + 16, cardY + 19, StockMarketScreen.LIVE_GREEN_BRIGHT, true);
                g.drawString(this.font, descB, x0 + 16, cardY + 32, 0xFFFF8A8A, true);
            }
        }

        StockMarketScreen.renderFeedbackBanner(g, this.font, x0, y0, W);
    }
}
