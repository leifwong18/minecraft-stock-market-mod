package com.leif.mcstockmarket.client;

import com.leif.mcstockmarket.block.ProfitCurveFrameBlock;
import com.leif.mcstockmarket.block.ProfitCurveFrameBlockEntity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

import java.util.List;

/**
 * EXPERIMENTAL SHOWCASE RENDERER: Renders a crisp 2x1 gold-framed Personal Net Worth Curve Board in-world!
 */
public class ProfitCurveFrameRenderer implements BlockEntityRenderer<ProfitCurveFrameBlockEntity> {
    private final Font font;

    public ProfitCurveFrameRenderer(BlockEntityRendererProvider.Context ctx) {
        this.font = ctx.getFont();
    }

    @Override
    public AABB getRenderBoundingBox(ProfitCurveFrameBlockEntity be) {
        return new AABB(be.getBlockPos()).inflate(2.0);
    }

    @Override
    public void render(ProfitCurveFrameBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        Direction facing = be.getBlockState().getValue(ProfitCurveFrameBlock.FACING);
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
        poseStack.translate(0.0, 0.0, -0.36);

        // Scale to 2 blocks wide x 1 block tall crisp 2D canvas (240 x 120 virtual pixels)
        float scale = 1.0f / 128.0f;
        poseStack.scale(scale, -scale, scale);

        int fullBright = 0xF000F0;
        int w = 236;
        int h = 114;
        int x0 = -w / 2;
        int y0 = -h / 2;

        // Gold outer frame + obsidian inner canvas
        fillRect(poseStack, buffer, x0 - 4, y0 - 4, w + 8, h + 8, 0xFFD97706, 0.0f);
        fillRect(poseStack, buffer, x0, y0, w, h, 0xFF0E131D, 0.12f);
        fillRect(poseStack, buffer, x0, y0, w, 20, 0xFF172033, 0.18f);

        String owner = be.getOwnerName();
        String rankTxt = Component.translatable(be.getRankKey()).getString();
        drawText(poseStack, buffer, owner + " [" + rankTxt + "]", x0 + 6, y0 + 6, 0xFFFACC15, fullBright);

        String statTxt;
        if (be.isPrivacyMode()) {
            statTxt = Component.translatable("gui.mc_stock_market.showcase.privacy_badge").getString();
        } else {
            statTxt = String.format("%.1f CR (%+.1f)", be.getNetWorth(), be.getRealizedPnl());
        }
        int statColor = be.getRealizedPnl() >= 0.0 ? 0xFF4ADE80 : 0xFFF87171;
        drawText(poseStack, buffer, statTxt, x0 + w - font.width(statTxt) - 6, y0 + 6, statColor, fullBright);

        // Plot personal net worth curve
        List<Double> pts = be.getSamples();
        int gx = x0 + 8;
        int gy = y0 + 26;
        int gw = w - 16;
        int gh = h - 34;
        fillRect(poseStack, buffer, gx, gy, gw, gh, 0xFF0A0F18, 0.18f);

        if (pts.size() >= 2) {
            double minV = Double.MAX_VALUE;
            double maxV = -Double.MAX_VALUE;
            for (double v : pts) {
                if (v < minV) minV = v;
                if (v > maxV) maxV = v;
            }
            double span = Math.max(1.0, maxV - minV);
            boolean up = pts.get(pts.size() - 1) >= pts.get(0);
            int lineCol = up ? 0xFF22C55E : 0xFFEF4444;

            for (int i = 0; i < pts.size() - 1; i++) {
                float px1 = gx + (float) i / (pts.size() - 1) * (gw - 4) + 2;
                float px2 = gx + (float) (i + 1) / (pts.size() - 1) * (gw - 4) + 2;
                float py1 = gy + gh - 4 - (float) ((pts.get(i) - minV) / span) * (gh - 8);
                float py2 = gy + gh - 4 - (float) ((pts.get(i + 1) - minV) / span) * (gh - 8);
                int steps = Math.max(2, (int) Math.ceil(Math.hypot(px2 - px1, py2 - py1) / 2.0));
                for (int s = 0; s <= steps; s++) {
                    float t = (float) s / steps;
                    float sx = px1 + (px2 - px1) * t;
                    float sy = py1 + (py2 - py1) * t;
                    fillRect(poseStack, buffer, (int) sx - 1, (int) sy - 1, 3, 3, lineCol, 0.28f);
                }
            }
        }

        poseStack.popPose();
    }

    private void drawText(PoseStack poseStack, MultiBufferSource buffer, String text, int x, int y, int color, int light) {
        poseStack.pushPose();
        poseStack.translate(0.0, 0.0, 0.35);
        font.drawInBatch(text, x, y, color, false, poseStack.last().pose(), buffer, Font.DisplayMode.NORMAL, 0, light);
        poseStack.popPose();
    }

    private static void fillRect(PoseStack poseStack, MultiBufferSource buffer, int x, int y, int w, int h, int argb, float z) {
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        Matrix4f m = poseStack.last().pose();
        VertexConsumer vc = buffer.getBuffer(RenderType.gui());
        vc.addVertex(m, x, y + h, z).setColor(r, g, b, a);
        vc.addVertex(m, x + w, y + h, z).setColor(r, g, b, a);
        vc.addVertex(m, x + w, y, z).setColor(r, g, b, a);
        vc.addVertex(m, x, y, z).setColor(r, g, b, a);
    }
}
