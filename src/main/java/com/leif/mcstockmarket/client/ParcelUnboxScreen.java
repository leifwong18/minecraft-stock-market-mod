package com.leif.mcstockmarket.client;

import com.leif.mcstockmarket.network.ParcelClaimPayload;
import com.leif.mcstockmarket.registry.ModDataComponents;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Crisp 60 FPS 3-Stage Animated Multi-Item Express Parcel Unboxing Screen (v1.8.1):
 * - Zero Gaussian blur (crisp translucent backdrop)
 * - Supports BOTH single-item orders and same-day consolidated multi-item parcels!
 * - Shows combined-shipping refund badge when multiple same-day orders were bundled together,
 *   renders all revealed items with hover tooltips, and provides a 1-click [Claim All to Inventory] button!
 */
public class ParcelUnboxScreen extends Screen {
    private static final float STAGE_TAPE_END = 0.50f;
    private static final float STAGE_BURST_END = 1.00f;

    private final int handOrdinal;
    private final List<ModDataComponents.ParcelItemEntry> entries;
    private final List<ItemStack> previewStacks = new ArrayList<>();
    private final double totalPaidCr;
    private final double shippingRefundCr;

    private long openedAtMs;
    private Button claimBtn;
    private Button closeBtn;

    private record Spark(float vx, float vy, float size, int color, float life) {}
    private final List<Spark> sparks = new ArrayList<>();

    public ParcelUnboxScreen(int handOrdinal, List<ModDataComponents.ParcelItemEntry> entries,
                             double totalPaidCr, double shippingRefundCr) {
        super(Component.translatable("gui.mc_stock_market.parcel.title"));
        this.handOrdinal = handOrdinal;
        this.entries = entries != null ? entries : List.of();
        this.totalPaidCr = totalPaidCr;
        this.shippingRefundCr = shippingRefundCr;
        for (var e : this.entries) {
            previewStacks.add(resolveStack(e.itemId(), e.count()));
        }
    }

    private static ItemStack resolveStack(String id, int cnt) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl != null) {
            Item item = BuiltInRegistries.ITEM.get(rl);
            if (item != Items.AIR) {
                return new ItemStack(item, Math.max(1, Math.min(64, cnt)));
            }
        }
        return new ItemStack(Items.CHEST, 1);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        super.init();
        this.openedAtMs = System.currentTimeMillis();
        sparks.clear();
        Random rng = new Random(openedAtMs);
        int[] palette = {0xFF34D399, 0xFFFACC15, 0xFF38BDF8, 0xFFFFFFFF, 0xFF4ADE80};
        for (int i = 0; i < 48; i++) {
            double ang = rng.nextDouble() * Math.PI * 2.0;
            float spd = 45.0f + rng.nextFloat() * 155.0f;
            sparks.add(new Spark(
                    (float) Math.cos(ang) * spd,
                    (float) Math.sin(ang) * spd - 35.0f,
                    2.0f + rng.nextFloat() * 3.0f,
                    palette[rng.nextInt(palette.length)],
                    0.55f + rng.nextFloat() * 0.65f
            ));
        }

        int cx = this.width / 2;
        int cy = this.height / 2;
        claimBtn = Button.builder(Component.translatable("gui.mc_stock_market.parcel.claim"), b -> {
            PacketDistributor.sendToServer(new ParcelClaimPayload(handOrdinal));
            onClose();
        }).bounds(cx - 108, cy + 84, 134, 20).build();
        claimBtn.visible = false;
        addRenderableWidget(claimBtn);

        closeBtn = Button.builder(Component.translatable("gui.mc_stock_market.parcel.later"), b -> onClose())
                .bounds(cx + 32, cy + 84, 76, 20).build();
        closeBtn.visible = false;
        addRenderableWidget(closeBtn);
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
        g.fill(0, 0, this.width, this.height, 0xB8090D14);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g, mouseX, mouseY, partialTick);

        float elapsed = (System.currentTimeMillis() - openedAtMs) / 1000.0f;
        int cx = this.width / 2;
        int cy = this.height / 2 - 4;

        int cardW = 286;
        int cardH = 224;
        int x0 = cx - cardW / 2;
        int y0 = cy - cardH / 2 + 4;
        g.fill(x0 - 2, y0 - 2, x0 + cardW + 2, y0 + cardH + 2, 0xFF34D399);
        g.fill(x0, y0, x0 + cardW, y0 + cardH, 0xF0111827);
        g.fill(x0 + 4, y0 + 4, x0 + cardW - 4, y0 + 24, 0xFF1F2937);

        g.drawCenteredString(this.font, Component.translatable("gui.mc_stock_market.parcel.title"),
                cx, y0 + 10, 0xFFFACC15);

        ItemStack hovered = ItemStack.EMPTY;

        if (elapsed < STAGE_BURST_END) {
            // Animated cardboard parcel box in center during Stages 0 & 1
            int boxW = 76;
            int boxH = 54;
            float bounce = elapsed < 0.32f ? (float) Math.sin((elapsed / 0.32f) * Math.PI) * -10.0f : 0.0f;
            float shake = (elapsed >= 0.28f && elapsed < STAGE_TAPE_END)
                    ? (float) Math.sin(elapsed * 55.0f) * 3.0f : 0.0f;
            int bx = Math.round(cx - boxW / 2.0f + shake);
            int by = Math.round(cy - 18 + bounce);

            g.fill(bx - 1, by - 1, bx + boxW + 1, by + boxH + 1, 0xFF3F2B1A);
            g.fill(bx, by, bx + boxW, by + boxH, 0xFFC08A4F);
            g.fill(bx, by, bx + boxW, by + 12, 0xFFD49D5F);
            g.fill(bx + 3, by + 12, bx + boxW - 3, by + boxH - 3, 0xFFB07B43);
            g.fill(bx + boxW - 22, by + 22, bx + boxW - 6, by + 36, 0xFFF8FAFC);
            g.fill(bx + boxW - 20, by + 25, bx + boxW - 8, by + 27, 0xFF10B981);

            if (elapsed < STAGE_TAPE_END) {
                float p = Math.min(1.0f, elapsed / STAGE_TAPE_END);
                int tapeLeft = bx + (int) (boxW * p);
                g.fill(tapeLeft, by + 9, bx + boxW, by + 15, 0xFF34D399);
                if (tapeLeft < bx + boxW) {
                    g.fill(tapeLeft - 2, by + 7, tapeLeft + 3, by + 17, 0xFFFACC15);
                }
                g.drawCenteredString(this.font, Component.translatable("gui.mc_stock_market.parcel.unsealing"),
                        cx, cy + 52, 0xFF38BDF8);
            } else {
                float openT = Math.min(1.0f, (elapsed - STAGE_TAPE_END) / 0.35f);
                int flapH = (int) (16 * openT);
                g.fill(bx + 4, by + 2, bx + boxW - 4, by + 14, 0xFF1E140B);
                g.fill(bx - (int) (10 * openT), by - flapH, bx + boxW / 2 - 2, by + 2, 0xFFD49D5F);
                g.fill(bx + boxW / 2 + 2, by - flapH, bx + boxW + (int) (10 * openT), by + 2, 0xFFD49D5F);

                float bt = elapsed - STAGE_TAPE_END;
                for (Spark sp : sparks) {
                    if (bt < sp.life()) {
                        float a = 1.0f - (bt / sp.life());
                        int alpha = Math.max(0, Math.min(255, (int) (a * 255.0f)));
                        int col = (alpha << 24) | (sp.color() & 0x00FFFFFF);
                        int px = (int) (cx + sp.vx() * bt);
                        int py = (int) (cy - 6 + sp.vy() * bt + 65.0f * bt * bt);
                        int sz = Math.max(1, (int) (sp.size() * a));
                        g.fill(px - sz, py - sz, px + sz, py + sz, col);
                    }
                }
            }
        } else {
            // Stage 2: Crisp reveal of ALL items inside the parcel + shipping refund badge!
            claimBtn.visible = true;
            closeBtn.visible = true;

            int count = previewStacks.size();
            if (count == 1) {
                ItemStack st = previewStacks.get(0);
                var ent = entries.get(0);
                float floatBob = (float) Math.sin((elapsed - STAGE_BURST_END) * 3.5f) * 2.5f;
                int itemY = Math.round(cy - 22 + floatBob);
                g.fill(cx - 22, itemY - 22, cx + 22, itemY + 22, 0x4434D399);
                g.fill(cx - 12, itemY - 12, cx + 12, itemY + 12, 0x55FACC15);

                PoseStack pose = g.pose();
                pose.pushPose();
                pose.translate(cx - 16.0f, itemY - 16.0f, 150.0f);
                pose.scale(2.0f, 2.0f, 1.0f);
                g.renderItem(st, 0, 0);
                pose.popPose();

                if (mouseX >= cx - 22 && mouseX <= cx + 22 && mouseY >= itemY - 22 && mouseY <= itemY + 22) {
                    hovered = st;
                }
                g.drawCenteredString(this.font,
                        Component.literal(st.getHoverName().getString() + "  ×" + ent.count()),
                        cx, cy + 20, 0xFFFACC15);
            } else {
                // Multi-item consolidated parcel grid (up to 4 columns x 3 rows!)
                g.drawCenteredString(this.font,
                        Component.translatable("gui.mc_stock_market.parcel.bundle_hdr", count),
                        cx, y0 + 30, 0xFF34D399);

                int cols = Math.min(4, Math.max(2, count));
                int rows = Math.min(3, (count + cols - 1) / cols);
                int slotW = 58;
                int slotH = 32;
                int gapX = 6;
                int gapY = 6;
                int gridW = cols * slotW + (cols - 1) * gapX;
                int startX = cx - gridW / 2;
                int startY = y0 + 46;

                int maxShow = Math.min(12, count);
                for (int i = 0; i < maxShow; i++) {
                    int col = i % cols;
                    int row = i / cols;
                    int sx = startX + col * (slotW + gapX);
                    int sy = startY + row * (slotH + gapY);
                    ItemStack st = previewStacks.get(i);
                    var ent = entries.get(i);

                    g.fill(sx - 1, sy - 1, sx + slotW + 1, sy + slotH + 1, 0xFF334155);
                    g.fill(sx, sy, sx + slotW, sy + slotH, 0xFF1E293B);
                    g.renderItem(st, sx + 4, sy + 7);
                    g.drawString(this.font, "×" + ent.count(), sx + 24, sy + 11, 0xFFFACC15, true);

                    if (mouseX >= sx && mouseX <= sx + slotW && mouseY >= sy && mouseY <= sy + slotH) {
                        hovered = st;
                    }
                }
            }

            // Summary footer: Paid CR + Consolidated Shipping Refund badge!
            int infoY = y0 + cardH - 54;
            if (shippingRefundCr > 0.01) {
                g.drawCenteredString(this.font,
                        Component.translatable("gui.mc_stock_market.parcel.ship_refund_banner",
                                String.format("%.2f", shippingRefundCr)),
                        cx, infoY - 12, 0xFF4ADE80);
            }
            g.drawCenteredString(this.font,
                    Component.translatable("gui.mc_stock_market.parcel.paid_info", String.format("%.2f", totalPaidCr)),
                    cx, infoY + 2, 0xFF94A3B8);
        }

        for (var r : this.renderables) {
            r.render(g, mouseX, mouseY, partialTick);
        }

        if (!hovered.isEmpty()) {
            g.renderTooltip(this.font, hovered, mouseX, mouseY);
        }
    }
}
