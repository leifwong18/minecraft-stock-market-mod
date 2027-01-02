package com.leif.mcstockmarket.client;

import com.leif.mcstockmarket.block.StockLedBoardBlock;
import com.leif.mcstockmarket.block.StockLedBoardBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

import java.util.List;

/**
 * Rebuilt Wall-Street / Bloomberg-style 2D Multi-Block LED Market Board Renderer (v1.6.0).
 *
 * Features:
 * - True 2D multi-block wall detection (up to 6 wide x 4 tall) rendered seamlessly from the top-left origin.
 * - Expanded frustum bounding box so wide/tall walls never pop out when looking away from the corner.
 * - Fullbright OLED dark-slate canvas with metallic bezel, glowing status indicators, and zero z-fighting.
 * - 3 switchable live display modes:
 *     0: Market Overview (Stock cards with live glowing mini sparklines + Hot sector + FX strip + scrolling news)
 *     1: Single-Stock Big K-Line Wall (Full 3D-world OHLC candlestick chart + Y-axis + live price & redstone alert line)
 *     2: Central Bank FX Wall (3-pair EMR/DIA/NET Spot/Bid/Ask quotes + live FX K-line/sparkline charts)
 */
public class StockLedBoardRenderer implements BlockEntityRenderer<StockLedBoardBlockEntity> {
    private static final int FULL_BRIGHT = 0xF000F0;

    // OLED Dark Wall-Street Palette
    private static final int COL_BEZEL       = 0xFF1F2B3D;
    private static final int COL_BEZEL_GLOW  = 0xFF334763;
    private static final int COL_ALERT_GLOW  = 0xFFEF4444;
    private static final int COL_SCREEN_BG   = 0xFF080D15;
    private static final int COL_HEADER_BG   = 0xFF101929;
    private static final int COL_FOOTER_BG   = 0xFF0C1422;
    private static final int COL_CARD_BG     = 0xFF111B2B;
    private static final int COL_CARD_BORDER = 0xFF1E2E45;
    private static final int COL_HOT_BORDER  = 0xFFEAB308;
    private static final int COL_CHART_BG    = 0xFF070C14;
    private static final int COL_GRID        = 0xFF172336;
    private static final int COL_ACCENT_CYAN = 0xFF38BDF8;
    private static final int COL_GOLD        = 0xFFFACC15;
    private static final int COL_TEXT_BRIGHT = 0xFFF1F5F9;
    private static final int COL_TEXT_DIM    = 0xFF94A3B8;

    private final Font font;

    public StockLedBoardRenderer(BlockEntityRendererProvider.Context ctx) {
        this.font = ctx.getFont();
    }

    @Override
    public void render(StockLedBoardBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        Level level = be.getLevel();
        if (level == null) return;
        BlockState state = be.getBlockState();
        if (!(state.getBlock() instanceof StockLedBoardBlock)) return;

        Direction facing = state.getValue(StockLedBoardBlock.FACING);
        Direction rightDir = facing.getCounterClockWise();
        Direction leftDir = facing.getClockWise();
        BlockPos origin = be.getBlockPos();

        // Only the top-left corner of a contiguous same-facing wall renders the unified canvas
        if (isSameBoard(level, origin.relative(leftDir), facing)
                || isSameBoard(level, origin.above(), facing)) {
            return;
        }

        // Measure width (1..6) along rightDir
        int spanW = 1;
        while (spanW < 6 && isSameBoard(level, origin.relative(rightDir, spanW), facing)) {
            spanW++;
        }

        // Measure height (1..4) downward, requiring every column in the row to be present
        int spanH = 1;
        while (spanH < 4) {
            boolean fullRow = true;
            for (int c = 0; c < spanW; c++) {
                if (!isSameBoard(level, origin.relative(rightDir, c).below(spanH), facing)) {
                    fullRow = false;
                    break;
                }
            }
            if (!fullRow) break;
            spanH++;
        }

        // Adaptive pixel density so both 1x1 panels and giant 6x4 jumbotrons stay razor-sharp and readable
        float pxPerBlock = 108.0f;
        if (spanW >= 5 || spanH >= 4) {
            pxPerBlock = 74.0f;
        } else if (spanW >= 4 || spanH >= 3) {
            pxPerBlock = 88.0f;
        } else if (spanW >= 3 && spanH >= 2) {
            pxPerBlock = 100.0f;
        }
        float scale = 1.0f / pxPerBlock;
        float margin = 0.025f;
        int canvasW = Math.max(80, Math.round((spanW - margin * 2.0f) * pxPerBlock));
        int canvasH = Math.max(80, Math.round((spanH - margin * 2.0f) * pxPerBlock));

        poseStack.pushPose();
        poseStack.translate(0.5, 0.5, 0.5);
        float yRot = switch (facing) {
            case SOUTH -> 0f;
            case WEST -> -90f;
            case NORTH -> 180f;
            case EAST -> 90f;
            default -> 0f;
        };
        poseStack.mulPose(Axis.YP.rotationDegrees(yRot));
        // Thin board front face sits at z = -0.375; place opaque OLED glass cleanly forward at z = -0.358
        poseStack.translate(-0.5 + margin, 0.5 - margin, -0.358);
        poseStack.scale(scale, -scale, scale);

        boolean powered = state.getValue(StockLedBoardBlock.POWERED);
        boolean breaker = ClientMarketData.breakerRemaining() > 0;
        boolean cn = ClientMarketData.cnColors();
        int upCol = cn ? 0xFFEF4444 : 0xFF22C55E;
        int downCol = cn ? 0xFF22C55E : 0xFFEF4444;
        long gameTime = level.getGameTime();

        // 1. Seamless OLED Backdrop + Metallic Bezel
        VertexConsumer quads = bufferSource.getBuffer(RenderType.textBackground());
        Matrix4f mat = poseStack.last().pose();
        int outerBorder = (powered || breaker) && ((gameTime / 10L) % 2L == 0L) ? COL_ALERT_GLOW : COL_BEZEL_GLOW;

        fillRect(mat, quads, 0, 0, canvasW, canvasH, 0.0f, COL_BEZEL);
        fillRect(mat, quads, 1, 1, canvasW - 2, canvasH - 2, 0.1f, outerBorder);
        fillRect(mat, quads, 2, 2, canvasW - 4, canvasH - 4, 0.2f, COL_SCREEN_BG);

        int headerH = canvasH >= 150 ? 19 : 14;
        int footerH = canvasH >= 150 ? 16 : 13;
        int mode = be.getDisplayMode();

        boolean marketOpen = ClientMarketData.marketOpen();
        // 2. Top Header Strip
        fillRect(mat, quads, 2, 2, canvasW - 4, headerH, 0.3f, COL_HEADER_BG);
        fillRect(mat, quads, 2, 2 + headerH - 1, canvasW - 4, 1, 0.4f,
                breaker ? COL_ALERT_GLOW : (!marketOpen ? 0xFFF59E0B : COL_ACCENT_CYAN));

        // Pulsing LIVE / CLOSED / HALT indicator square
        boolean pulse = ((gameTime / 15L) % 2L) == 0L;
        int dotCol = breaker ? (pulse ? 0xFFEF4444 : 0xFF7F1D1D)
                : (!marketOpen ? (pulse ? 0xFFF59E0B : 0xFF92400E) : (pulse ? 0xFF22C55E : 0xFF15803D));
        int dotSize = headerH >= 18 ? 5 : 4;
        fillRect(mat, quads, 6, 2 + (headerH - dotSize) / 2f, dotSize, dotSize, 0.5f, dotCol);

        // 3. Bottom News Marquee & Alert Bar Background
        int footerY = canvasH - 2 - footerH;
        fillRect(mat, quads, 2, footerY, canvasW - 4, footerH, 0.3f, COL_FOOTER_BG);
        fillRect(mat, quads, 2, footerY, canvasW - 4, 1, 0.4f, COL_CARD_BORDER);

        int bodyX = 4;
        int bodyY = 2 + headerH + 2;
        int bodyW = canvasW - 8;
        int bodyH = Math.max(20, footerY - bodyY - 2);

        // 4. Render Mode-Specific Body (Quads first, then Typography)
        List<ClientMarketData.StockEntry> stocks = ClientMarketData.stocks();
        List<ClientMarketData.FxEntry> fxPools = ClientMarketData.fxPools();

        if (stocks.isEmpty() && fxPools.isEmpty()) {
            String waiting = Component.translatable("led.mc_stock_market.connecting").getString();
            int ww = font.width(waiting);
            drawText(poseStack, bufferSource, waiting, bodyX + Math.max(0, (bodyW - ww) / 2),
                    bodyY + bodyH / 2 - 4, bodyW, COL_ACCENT_CYAN, 1.0f);
        } else {
            switch (mode) {
                case StockLedBoardBlockEntity.MODE_KLINE ->
                        renderBigKlineMode(be, poseStack, bufferSource, stocks, fxPools,
                                bodyX, bodyY, bodyW, bodyH, upCol, downCol);
                case StockLedBoardBlockEntity.MODE_FX ->
                        renderFxWallMode(poseStack, bufferSource, fxPools,
                                bodyX, bodyY, bodyW, bodyH, upCol, downCol);
                default ->
                        renderOverviewMode(poseStack, bufferSource, stocks, fxPools,
                                bodyX, bodyY, bodyW, bodyH, upCol, downCol);
            }
        }

        // 5. Render Header Typography
        int textY = 2 + (headerH - 8) / 2;
        String liveTag = breaker ? "HALT" : (!marketOpen ? "CLOSED" : ("D" + ClientMarketData.tradingDayCount()));
        int liveTagCol = breaker ? 0xFFEF4444 : (!marketOpen ? 0xFFFBBF24 : 0xFF4ADE80);
        drawText(poseStack, bufferSource, liveTag, 14, textY, 38, liveTagCol, 1.0f);

        String titleKey = switch (mode) {
            case StockLedBoardBlockEntity.MODE_KLINE -> "led.mc_stock_market.mode.1";
            case StockLedBoardBlockEntity.MODE_FX -> "led.mc_stock_market.mode.2";
            default -> "led.mc_stock_market.title";
        };
        String titleStr = Component.translatable(titleKey).getString();
        int modeBadgeW = 24;
        String modeTag = "[" + (mode + 1) + "/3]";
        drawText(poseStack, bufferSource, modeTag, canvasW - 5 - modeBadgeW, textY, modeBadgeW, 0xFF64748B, 1.0f);

        if (canvasW >= 210) {
            drawText(poseStack, bufferSource, titleStr, 42, textY, 105, COL_TEXT_BRIGHT, 1.0f);
            String hot = ClientMarketData.hotStock();
            ClientMarketData.StockEntry etf = findStock(stocks, "ETF");
            StringBuilder rightHdr = new StringBuilder();
            if (hot != null && !hot.isBlank()) {
                rightHdr.append("★").append(hot).append("  ");
            }
            if (etf != null) {
                rightHdr.append(String.format("ETF %.1f (%+.1f%%)", etf.price(), etf.changePct() * 100.0));
            }
            String rh = rightHdr.toString();
            int rhW = font.width(rh);
            int rhX = Math.max(145, canvasW - modeBadgeW - 10 - rhW);
            int rhCol = etf != null && etf.changePct() < -1e-4 ? downCol : (etf != null && etf.changePct() > 1e-4 ? upCol : COL_GOLD);
            drawText(poseStack, bufferSource, rh, rhX, textY, canvasW - modeBadgeW - 8 - rhX, rhCol, 1.0f);
        } else {
            drawText(poseStack, bufferSource, titleStr, 38, textY, canvasW - 44 - modeBadgeW, COL_TEXT_BRIGHT, 1.0f);
        }

        // 6. Render Footer: Redstone Alert Badge + Smooth Scrolling News Marquee
        renderFooterMarquee(be, powered, poseStack, bufferSource,
                5, footerY + (footerH - 8) / 2, canvasW - 10, gameTime, partialTick);

        poseStack.popPose();
    }

    // ==================== MODE 0: MARKET OVERVIEW ====================

    private void renderOverviewMode(PoseStack poseStack, MultiBufferSource bufferSource,
                                    List<ClientMarketData.StockEntry> stocks,
                                    List<ClientMarketData.FxEntry> fxPools,
                                    int x, int y, int w, int h, int upCol, int downCol) {
        List<ClientMarketData.StockEntry> individuals = stocks.stream()
                .filter(s -> !"ETF".equals(s.code())).toList();
        if (individuals.isEmpty()) individuals = stocks;

        // Compact 1x1 layout: crisp 6-row table with left accent bars (Pass 1: Quads, Pass 2: Text!)
        if (w < 145 && h < 145) {
            int count = Math.min(6, individuals.size());
            int rowH = Math.max(10, h / Math.max(1, count));
            VertexConsumer quads = bufferSource.getBuffer(RenderType.textBackground());
            Matrix4f mat = poseStack.last().pose();
            String hot = ClientMarketData.hotStock();

            // Pass 1: Draw all row backgrounds and left accent bars BEFORE any Font.drawInBatch() flushes BufferSource
            for (int i = 0; i < count; i++) {
                ClientMarketData.StockEntry s = individuals.get(i);
                int ry = y + i * rowH;
                double pct = s.changePct() * 100.0;
                int col = Math.abs(pct) < 1e-4 ? COL_TEXT_BRIGHT : (pct > 0 ? upCol : downCol);
                boolean isHot = s.code().equals(hot);

                fillRect(mat, quads, x, ry, w, rowH - 1, 0.35f, i % 2 == 0 ? COL_CARD_BG : 0xFF0D1523);
                fillRect(mat, quads, x, ry, 2, rowH - 1, 0.45f, isHot ? COL_GOLD : col);
            }

            // Pass 2: Draw all row typography
            for (int i = 0; i < count; i++) {
                ClientMarketData.StockEntry s = individuals.get(i);
                int ry = y + i * rowH;
                double pct = s.changePct() * 100.0;
                int col = Math.abs(pct) < 1e-4 ? COL_TEXT_BRIGHT : (pct > 0 ? upCol : downCol);
                boolean isHot = s.code().equals(hot);

                String left = (isHot ? "★" : "") + s.code();
                String right = String.format("%.1f %+.1f%%", s.price(), pct);
                int ty = ry + Math.max(0, (rowH - 9) / 2);
                drawText(poseStack, bufferSource, left, x + 4, ty, 32, isHot ? COL_GOLD : COL_TEXT_BRIGHT, 1.0f);
                int rw = font.width(right);
                drawText(poseStack, bufferSource, right, Math.max(x + 34, x + w - rw - 2), ty, w - 36, col, 1.0f);
            }
            return;
        }

        // Multi-block Overview: Optional FX Strip at bottom of body if height permits
        boolean showFxStrip = !fxPools.isEmpty() && h >= 120;
        int fxStripH = showFxStrip ? 15 : 0;
        int gridH = h - (showFxStrip ? fxStripH + 3 : 0);

        int cols = w >= 245 ? 3 : 2;
        int rows = (int) Math.ceil(Math.min(6, individuals.size()) / (double) cols);
        int gap = 3;
        int cardW = (w - gap * (cols - 1)) / cols;
        int cardH = Math.max(20, (gridH - gap * (rows - 1)) / Math.max(1, rows));
        String hot = ClientMarketData.hotStock();

        // Pass 1: Draw all card backgrounds, borders, accent bars, and glowing mini sparklines
        VertexConsumer quads = bufferSource.getBuffer(RenderType.textBackground());
        Matrix4f mat = poseStack.last().pose();
        int count = Math.min(6, individuals.size());

        for (int i = 0; i < count; i++) {
            ClientMarketData.StockEntry s = individuals.get(i);
            int c = i % cols;
            int r = i / cols;
            int cx = x + c * (cardW + gap);
            int cy = y + r * (cardH + gap);
            double pct = s.changePct() * 100.0;
            int col = Math.abs(pct) < 1e-4 ? COL_ACCENT_CYAN : (pct > 0 ? upCol : downCol);
            boolean isHot = s.code().equals(hot);

            fillRect(mat, quads, cx, cy, cardW, cardH, 0.35f, isHot ? COL_HOT_BORDER : COL_CARD_BORDER);
            fillRect(mat, quads, cx + 1, cy + 1, cardW - 2, cardH - 2, 0.42f, COL_CARD_BG);
            fillRect(mat, quads, cx + 1, cy + 1, 2.5f, cardH - 2, 0.50f, col);

            // Mini glowing sparkline whenever card has enough vertical room!
            if (cardH >= 34 && s.candles() != null && s.candles().size() >= 2) {
                int spX = cx + 6;
                int spY = cy + (cardH >= 52 ? 25 : 20);
                int spW = cardW - 10;
                int spH = Math.max(8, cy + cardH - 4 - spY);
                drawSparkline(mat, quads, s.candles(), spX, spY, spW, spH, col);
            }
        }

        // FX Strip Background
        if (showFxStrip) {
            int fy = y + gridH + 2;
            fillRect(mat, quads, x, fy, w, fxStripH, 0.35f, COL_CARD_BORDER);
            fillRect(mat, quads, x + 1, fy + 1, w - 2, fxStripH - 2, 0.42f, 0xFF0C1726);
        }

        // Pass 2: Draw crisp glowing card typography
        for (int i = 0; i < count; i++) {
            ClientMarketData.StockEntry s = individuals.get(i);
            int c = i % cols;
            int r = i / cols;
            int cx = x + c * (cardW + gap);
            int cy = y + r * (cardH + gap);
            double pct = s.changePct() * 100.0;
            int col = Math.abs(pct) < 1e-4 ? COL_TEXT_BRIGHT : (pct > 0 ? upCol : downCol);
            boolean isHot = s.code().equals(hot);

            // Row 1: Ticker + optional localized short name + % badge
            String prefix = (isHot ? "★" : "") + (s.st() ? "*ST " : "") + s.code();
            String pctStr = String.format("%+.1f%%", pct);
            int pctW = font.width(pctStr);
            drawText(poseStack, bufferSource, pctStr, cx + cardW - pctW - 3, cy + 3, pctW + 2, col, 1.0f);

            int availNameW = cardW - pctW - 10;
            if (availNameW >= 54) {
                String locName = Component.translatable("stock.mc_stock_market." + s.code().toLowerCase() + ".name").getString();
                drawText(poseStack, bufferSource, prefix + " " + locName, cx + 6, cy + 3, availNameW,
                        isHot ? COL_GOLD : COL_TEXT_BRIGHT, 1.0f);
            } else {
                drawText(poseStack, bufferSource, prefix, cx + 6, cy + 3, availNameW,
                        isHot ? COL_GOLD : COL_TEXT_BRIGHT, 1.0f);
            }

            // Row 2: Live Price (slightly bigger on tall cards!)
            float priceScale = cardH >= 54 && cardW >= 86 ? 1.15f : 1.0f;
            String priceStr = String.format("%.2f CR", s.price());
            int priceY = cy + (cardH >= 52 ? 13 : 12);
            drawText(poseStack, bufferSource, priceStr, cx + 6, priceY, (int) ((cardW - 10) / priceScale),
                    COL_TEXT_BRIGHT, priceScale);
        }

        // FX Strip Text
        if (showFxStrip) {
            int fy = y + gridH + 2;
            int segW = w / Math.max(1, fxPools.size());
            for (int i = 0; i < fxPools.size(); i++) {
                ClientMarketData.FxEntry fx = fxPools.get(i);
                double chg = fx.change24h() * 100.0;
                int fCol = Math.abs(chg) < 1e-4 ? COL_ACCENT_CYAN : (chg > 0 ? upCol : downCol);
                String txt = String.format("%s %.1f (%+.1f%%)", fx.code(), fx.spot(), chg);
                drawText(poseStack, bufferSource, txt, x + 5 + i * segW, fy + 4, segW - 8, fCol, 1.0f);
            }
        }
    }

    // ==================== MODE 1: SINGLE-STOCK BIG K-LINE WALL ====================

    private void renderBigKlineMode(StockLedBoardBlockEntity be, PoseStack poseStack, MultiBufferSource bufferSource,
                                    List<ClientMarketData.StockEntry> stocks,
                                    List<ClientMarketData.FxEntry> fxPools,
                                    int x, int y, int w, int h, int upCol, int downCol) {
        String target = be.getBoundTarget();
        ClientMarketData.StockEntry stock = findStock(stocks, target);
        ClientMarketData.FxEntry fx = stock == null ? findFx(fxPools, target) : null;
        if (stock == null && fx == null && !stocks.isEmpty()) {
            stock = findStock(stocks, "ETF");
            if (stock == null) stock = stocks.get(0);
        }

        String symCode;
        String symName;
        double price;
        double pct;
        List<ClientMarketData.CandlePoint> candles;
        if (stock != null) {
            symCode = (stock.st() ? "*ST " : "") + stock.code();
            symName = Component.translatable("stock.mc_stock_market." + stock.code().toLowerCase() + ".name").getString();
            price = stock.price();
            pct = stock.changePct() * 100.0;
            candles = stock.candles();
        } else if (fx != null) {
            symCode = fx.code();
            symName = fx.alias();
            price = fx.spot();
            pct = fx.change24h() * 100.0;
            candles = fx.candles();
        } else {
            return;
        }

        int changeCol = Math.abs(pct) < 1e-4 ? COL_TEXT_BRIGHT : (pct > 0 ? upCol : downCol);
        int subHdrH = h >= 130 ? 18 : 13;
        int chartX = x + 1;
        int chartY = y + subHdrH + 2;
        int chartW = w - 2;
        int chartH = Math.max(24, h - subHdrH - 3);

        // Compute Y range from candles
        double minP = price;
        double maxP = price;
        int maxBars = Math.max(12, Math.min(48, (chartW - 34) / 4));
        int startIdx = candles != null ? Math.max(0, candles.size() - maxBars) : 0;
        if (candles != null && !candles.isEmpty()) {
            for (int i = startIdx; i < candles.size(); i++) {
                ClientMarketData.CandlePoint k = candles.get(i);
                minP = Math.min(minP, k.low());
                maxP = Math.max(maxP, k.high());
            }
        }
        double pad = Math.max(0.5, (maxP - minP) * 0.12);
        minP = Math.max(0.01, minP - pad);
        maxP = maxP + pad;
        double range = Math.max(0.1, maxP - minP);

        int axisW = w >= 140 ? 32 : 24;
        int plotX = chartX + 3;
        int plotY = chartY + 3;
        int plotW = Math.max(20, chartW - axisW - 6);
        int plotH = Math.max(16, chartH - 6);

        // Pass 1: Draw Chart Backdrop, Horizontal Gridlines, Candlesticks, Live Price Line, Alert Threshold Line
        VertexConsumer quads = bufferSource.getBuffer(RenderType.textBackground());
        Matrix4f mat = poseStack.last().pose();

        fillRect(mat, quads, chartX, chartY, chartW, chartH, 0.35f, COL_CARD_BORDER);
        fillRect(mat, quads, chartX + 1, chartY + 1, chartW - 2, chartH - 2, 0.42f, COL_CHART_BG);

        // 4 horizontal gridlines
        for (int g = 0; g <= 3; g++) {
            float gy = plotY + (plotH * g) / 3.0f;
            fillRect(mat, quads, plotX, gy, plotW, 0.7f, 0.48f, COL_GRID);
        }

        // Candlestick bars
        if (candles != null && !candles.isEmpty()) {
            int barCount = candles.size() - startIdx;
            float slotW = plotW / (float) Math.max(1, barCount);
            float bodyW = Math.max(1.6f, Math.min(7.5f, slotW * 0.68f));
            float wickW = Math.max(0.75f, bodyW * 0.22f);

            for (int i = 0; i < barCount; i++) {
                ClientMarketData.CandlePoint k = candles.get(startIdx + i);
                boolean up = k.close() >= k.open();
                int barCol = up ? upCol : downCol;

                float centerX = plotX + i * slotW + slotW * 0.5f;
                float yHigh = plotY + (float) ((maxP - k.high()) / range * plotH);
                float yLow  = plotY + (float) ((maxP - k.low()) / range * plotH);
                float yOpen = plotY + (float) ((maxP - k.open()) / range * plotH);
                float yClose = plotY + (float) ((maxP - k.close()) / range * plotH);

                // Wick
                fillRect(mat, quads, centerX - wickW * 0.5f, yHigh, wickW, Math.max(1.0f, yLow - yHigh), 0.62f, barCol);
                // Body
                float bTop = Math.min(yOpen, yClose);
                float bH = Math.max(1.3f, Math.abs(yClose - yOpen));
                fillRect(mat, quads, centerX - bodyW * 0.5f, bTop, bodyW, bH, 0.72f, barCol);
            }
        }

        // Live Current Price horizontal reference line
        float curY = plotY + (float) ((maxP - price) / range * plotH);
        curY = Math.max(plotY, Math.min(plotY + plotH - 1, curY));
        fillRect(mat, quads, plotX, curY, plotW, 0.9f, 0.78f, (changeCol & 0x00FFFFFF) | 0xAA000000);

        // Redstone Alert Threshold glowing amber line (if BELOW or ABOVE mode active & in view)
        if (be.getAlertMode() == 1 || be.getAlertMode() == 2) {
            double thr = be.getThresholdPrice();
            if (thr >= minP && thr <= maxP) {
                float thrY = plotY + (float) ((maxP - thr) / range * plotH);
                fillRect(mat, quads, plotX, thrY, plotW, 1.0f, 0.80f, COL_GOLD);
            }
        }

        // Pass 2: Sub-header & Y-Axis Labels
        float hdrScale = subHdrH >= 17 && w >= 180 ? 1.15f : 1.0f;
        String leftHdr = w >= 165 ? (symCode + " " + symName) : symCode;
        drawText(poseStack, bufferSource, leftHdr, x + 2, y + 2, (int) ((w * 0.48) / hdrScale), COL_GOLD, hdrScale);

        String rightHdr = String.format("%.2f CR  %+.2f%%", price, pct);
        int rw = (int) (font.width(rightHdr) * hdrScale);
        drawText(poseStack, bufferSource, rightHdr, Math.max(x + w / 2, x + w - rw - 3), y + 2,
                (int) ((w * 0.52) / hdrScale), changeCol, hdrScale);

        // Y-Axis High / Mid / Low Labels
        int axisX = plotX + plotW + 3;
        drawText(poseStack, bufferSource, formatAxis(maxP), axisX, plotY, axisW - 2, COL_TEXT_DIM, 0.85f);
        drawText(poseStack, bufferSource, formatAxis((maxP + minP) * 0.5), axisX, plotY + plotH / 2 - 3, axisW - 2, COL_TEXT_DIM, 0.85f);
        drawText(poseStack, bufferSource, formatAxis(minP), axisX, plotY + plotH - 7, axisW - 2, COL_TEXT_DIM, 0.85f);
    }

    // ==================== MODE 2: CENTRAL BANK FX WALL ====================

    private void renderFxWallMode(PoseStack poseStack, MultiBufferSource bufferSource,
                                  List<ClientMarketData.FxEntry> fxPools,
                                  int x, int y, int w, int h, int upCol, int downCol) {
        if (fxPools.isEmpty()) return;
        boolean sideBySide = w >= 190;
        int n = fxPools.size();
        int gap = 3;

        VertexConsumer quads = bufferSource.getBuffer(RenderType.textBackground());
        Matrix4f mat = poseStack.last().pose();

        // Pass 1: Panel Cards + Live FX Sparklines
        for (int i = 0; i < n; i++) {
            ClientMarketData.FxEntry fx = fxPools.get(i);
            int px = sideBySide ? x + i * ((w - gap * (n - 1)) / n + gap) : x;
            int py = sideBySide ? y : y + i * ((h - gap * (n - 1)) / n + gap);
            int pw = sideBySide ? (w - gap * (n - 1)) / n : w;
            int ph = sideBySide ? h : (h - gap * (n - 1)) / n;

            double chg = fx.change24h() * 100.0;
            int col = Math.abs(chg) < 1e-4 ? COL_ACCENT_CYAN : (chg > 0 ? upCol : downCol);

            fillRect(mat, quads, px, py, pw, ph, 0.35f, COL_CARD_BORDER);
            fillRect(mat, quads, px + 1, py + 1, pw - 2, ph - 2, 0.42f, COL_CARD_BG);
            fillRect(mat, quads, px + 1, py + 1, pw - 2, 2.0f, 0.50f, col);

            if (ph >= 46 && fx.candles() != null && fx.candles().size() >= 2) {
                int spX = px + 5;
                int spY = py + (ph >= 80 ? 38 : 26);
                int spW = pw - 10;
                int spH = Math.max(12, py + ph - 5 - spY);
                fillRect(mat, quads, spX - 1, spY - 1, spW + 2, spH + 2, 0.48f, COL_CHART_BG);
                drawSparkline(mat, quads, fx.candles(), spX, spY, spW, spH, col);
            }
        }

        // Pass 2: FX Quotes Text
        for (int i = 0; i < n; i++) {
            ClientMarketData.FxEntry fx = fxPools.get(i);
            int px = sideBySide ? x + i * ((w - gap * (n - 1)) / n + gap) : x;
            int py = sideBySide ? y : y + i * ((h - gap * (n - 1)) / n + gap);
            int pw = sideBySide ? (w - gap * (n - 1)) / n : w;
            int ph = sideBySide ? h : (h - gap * (n - 1)) / n;

            double chg = fx.change24h() * 100.0;
            int col = Math.abs(chg) < 1e-4 ? COL_ACCENT_CYAN : (chg > 0 ? upCol : downCol);

            String pctStr = String.format("%+.1f%%", chg);
            int pctW = font.width(pctStr);
            drawText(poseStack, bufferSource, fx.code(), px + 5, py + 5, pw - pctW - 10, COL_GOLD, 1.0f);
            drawText(poseStack, bufferSource, pctStr, px + pw - pctW - 4, py + 5, pctW + 2, col, 1.0f);

            float spotScale = ph >= 80 && pw >= 80 ? 1.15f : 1.0f;
            String spotStr = String.format("%.2f CR", fx.spot());
            drawText(poseStack, bufferSource, spotStr, px + 5, py + 15, (int) ((pw - 10) / spotScale), COL_TEXT_BRIGHT, spotScale);

            if (ph >= 34) {
                String ba = String.format("B:%.1f  A:%.1f", fx.bid(), fx.ask());
                drawText(poseStack, bufferSource, ba, px + 5, py + (ph >= 80 ? 27 : 24), pw - 10, COL_TEXT_DIM, 0.9f);
            }
        }
    }

    // ==================== FOOTER MARQUEE ====================

    private void renderFooterMarquee(StockLedBoardBlockEntity be, boolean powered,
                                     PoseStack poseStack, MultiBufferSource bufferSource,
                                     int x, int y, int maxW, long gameTime, float partialTick) {
        String badge = String.format("[%s:%s]%s", be.getBoundTarget(), be.alertModeLabel(), powered ? "!" : "");
        int badgeW = font.width(badge);
        int badgeCol = powered ? 0xFFEF4444 : COL_ACCENT_CYAN;
        drawText(poseStack, bufferSource, badge, x, y, Math.min(maxW, badgeW + 2), badgeCol, 1.0f);

        int marqueeX = x + badgeW + 6;
        int marqueeW = maxW - badgeW - 6;
        if (marqueeW < 24) return;

        List<String> lines = ClientMarketData.headlines();
        String fullFeed;
        if (lines.isEmpty()) {
            fullFeed = Component.translatable("led.mc_stock_market.marquee_idle").getString();
        } else {
            fullFeed = String.join("   ◆   ", lines) + "   ◆   ";
        }

        if (font.width(fullFeed) <= marqueeW) {
            drawText(poseStack, bufferSource, fullFeed, marqueeX, y, marqueeW, COL_GOLD, 1.0f);
        } else {
            // Smooth character-stepped circular scroll (~6 chars/sec)
            int len = fullFeed.length();
            int shift = (int) (((gameTime + partialTick) * 0.25f) % len);
            String doubled = fullFeed + fullFeed;
            String scrolled = doubled.substring(shift);
            drawText(poseStack, bufferSource, scrolled, marqueeX, y, marqueeW, COL_GOLD, 1.0f);
        }
    }

    // ==================== 3D QUAD & SPARKLINE PRIMITIVES ====================

    private void drawSparkline(Matrix4f mat, VertexConsumer quads,
                               List<ClientMarketData.CandlePoint> candles,
                               int x, int y, int w, int h, int color) {
        int take = Math.min(24, candles.size());
        int start = candles.size() - take;
        if (take < 2 || w < 8 || h < 6) return;

        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        for (int i = start; i < candles.size(); i++) {
            double c = candles.get(i).close();
            if (c < min) min = c;
            if (c > max) max = c;
        }
        double span = Math.max(0.05, max - min);

        // Subtle midline
        fillRect(mat, quads, x, y + h * 0.5f, w, 0.6f, 0.55f, COL_GRID);

        int areaCol = blendOpaque(COL_CARD_BG, color, 0.24f);
        float bottomY = y + h - 1.0f;
        float prevX = 0;
        float prevY = 0;
        for (int i = 0; i < take; i++) {
            double c = candles.get(start + i).close();
            float px = x + (i / (float) (take - 1)) * (w - 2);
            float py = y + (float) ((max - c) / span * (h - 2)) + 1.0f;
            if (i > 0) {
                float midTop = Math.min(prevY, py);
                if (bottomY > midTop) {
                    fillRect(mat, quads, Math.min(prevX, px), midTop, Math.max(0.8f, Math.abs(px - prevX)),
                            bottomY - midTop, 0.62f, areaCol);
                }
                drawSegment(mat, quads, prevX, prevY, px, py, 0.72f, 1.85f, color);
            }
            prevX = px;
            prevY = py;
        }
        // Bright glowing endpoint dot
        fillRect(mat, quads, prevX - 1.5f, prevY - 1.5f, 3.0f, 3.0f, 0.80f, COL_TEXT_BRIGHT);
    }

    private static int blendOpaque(int bgArgb, int fgArgb, float alpha) {
        int br = (bgArgb >>> 16) & 0xFF, bg = (bgArgb >>> 8) & 0xFF, bb = bgArgb & 0xFF;
        int fr = (fgArgb >>> 16) & 0xFF, fg = (fgArgb >>> 8) & 0xFF, fb = fgArgb & 0xFF;
        int r = Math.min(255, Math.round(br * (1f - alpha) + fr * alpha));
        int g = Math.min(255, Math.round(bg * (1f - alpha) + fg * alpha));
        int b = Math.min(255, Math.round(bb * (1f - alpha) + fb * alpha));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private void drawSegment(Matrix4f mat, VertexConsumer vc,
                             float x1, float y1, float x2, float y2,
                             float z, float thickness, int argb) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 0.001f) return;
        float nx = (-dy / len) * (thickness * 0.5f);
        float ny = (dx / len) * (thickness * 0.5f);

        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;

        // Match fillRect CCW winding under flipped-Y pose so OpenGL NEVER backface-culls the line!
        vc.addVertex(mat, x1 - nx, y1 - ny, z).setColor(r, g, b, a).setLight(FULL_BRIGHT);
        vc.addVertex(mat, x1 + nx, y1 + ny, z).setColor(r, g, b, a).setLight(FULL_BRIGHT);
        vc.addVertex(mat, x2 + nx, y2 + ny, z).setColor(r, g, b, a).setLight(FULL_BRIGHT);
        vc.addVertex(mat, x2 - nx, y2 - ny, z).setColor(r, g, b, a).setLight(FULL_BRIGHT);
    }

    private void fillRect(Matrix4f mat, VertexConsumer vc,
                          float x, float y, float w, float h, float z, int argb) {
        if (w <= 0f || h <= 0f) return;
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;

        vc.addVertex(mat, x, y, z).setColor(r, g, b, a).setLight(FULL_BRIGHT);
        vc.addVertex(mat, x, y + h, z).setColor(r, g, b, a).setLight(FULL_BRIGHT);
        vc.addVertex(mat, x + w, y + h, z).setColor(r, g, b, a).setLight(FULL_BRIGHT);
        vc.addVertex(mat, x + w, y, z).setColor(r, g, b, a).setLight(FULL_BRIGHT);
    }

    private void drawText(PoseStack poseStack, MultiBufferSource buffer, String text,
                          float x, float y, int maxW, int color, float textScale) {
        if (text == null || text.isEmpty() || maxW <= 4) return;
        String clipped = this.font.plainSubstrByWidth(text, Math.max(8, maxW));
        poseStack.pushPose();
        poseStack.translate(x, y, 1.1f);
        if (Math.abs(textScale - 1.0f) > 0.01f) {
            poseStack.scale(textScale, textScale, 1.0f);
        }
        this.font.drawInBatch(clipped, 0, 0, color, false, poseStack.last().pose(),
                buffer, Font.DisplayMode.NORMAL, 0, FULL_BRIGHT);
        poseStack.popPose();
    }

    // ==================== HELPERS ====================

    private static boolean isSameBoard(Level level, BlockPos pos, Direction facing) {
        BlockState s = level.getBlockState(pos);
        return s.getBlock() instanceof StockLedBoardBlock && s.getValue(StockLedBoardBlock.FACING) == facing;
    }

    private static ClientMarketData.StockEntry findStock(List<ClientMarketData.StockEntry> list, String code) {
        if (code == null) return null;
        for (ClientMarketData.StockEntry s : list) {
            if (s.code().equalsIgnoreCase(code)) return s;
        }
        return null;
    }

    private static ClientMarketData.FxEntry findFx(List<ClientMarketData.FxEntry> list, String code) {
        if (code == null) return null;
        for (ClientMarketData.FxEntry f : list) {
            if (f.code().equalsIgnoreCase(code)) return f;
        }
        return null;
    }

    private static String formatAxis(double v) {
        return v >= 1000.0 ? String.format("%.0f", v) : String.format("%.1f", v);
    }

    @Override
    public AABB getRenderBoundingBox(StockLedBoardBlockEntity blockEntity) {
        BlockPos pos = blockEntity.getBlockPos();
        return new AABB(pos).inflate(6.0, 4.0, 6.0);
    }

    @Override
    public boolean shouldRenderOffScreen(StockLedBoardBlockEntity blockEntity) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
