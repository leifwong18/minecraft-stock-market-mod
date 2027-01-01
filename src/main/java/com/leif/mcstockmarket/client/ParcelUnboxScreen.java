package com.leif.mcstockmarket.client;

import com.leif.mcstockmarket.network.ParcelClaimPayload;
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
 * Crisp 60 FPS 3-Stage Animated Express Parcel Unboxing Screen (v1.8.0):
 * - Zero Gaussian blur (overrides renderBackground cleanly!)
 * - Stage 0 (0.00-0.55s): Parcel lands with smooth bounce & glowing packing tape peels open
 * - Stage 1 (0.55-1.05s): Flaps pop open with emerald & gold ribbon particle burst
 * - Stage 2 (1.05s+): Purchased item rises gracefully out of the box, revealing exact item,
 *   quantity, paid CR, hoverable tooltip, and a prominent [Claim to Inventory] button!
 */
public class ParcelUnboxScreen extends Screen {
    private static final float STAGE_TAPE_END = 0.55f;
    private static final float STAGE_BURST_END = 1.05f;

    private final int handOrdinal;
    private final String itemId;
    private final int count;
    private final double totalPaidCr;
    private final ItemStack previewStack;

    private long openedAtMs;
    private Button claimBtn;
    private Button closeBtn;

    private record Spark(float vx, float vy, float size, int color, float life) {}
    private final List<Spark> sparks = new ArrayList<>();

    public ParcelUnboxScreen(int handOrdinal, String itemId, int count, double totalPaidCr) {
        super(Component.translatable("gui.mc_stock_market.parcel.title"));
        this.handOrdinal = handOrdinal;
        this.itemId = itemId;
        this.count = Math.max(1, count);
        this.totalPaidCr = totalPaidCr;
        this.previewStack = resolveStack(itemId, count);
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
        for (int i = 0; i < 42; i++) {
            double ang = rng.nextDouble() * Math.PI * 2.0;
            float spd = 45.0f + rng.nextFloat() * 145.0f;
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
        }).bounds(cx - 102, cy + 72, 126, 20).build();
        claimBtn.visible = false;
        addRenderableWidget(claimBtn);

        closeBtn = Button.builder(Component.translatable("gui.mc_stock_market.parcel.later"), b -> onClose())
                .bounds(cx + 30, cy + 72, 72, 20).build();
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
        // Crisp dark overlay without MC 1.21.1 Gaussian menu blur
        g.fill(0, 0, this.width, this.height, 0xB8090D14);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g, mouseX, mouseY, partialTick);

        float elapsed = (System.currentTimeMillis() - openedAtMs) / 1000.0f;
        int cx = this.width / 2;
        int cy = this.height / 2 - 8;

        // Card window frame
        int cardW = 248;
        int cardH = 198;
        int x0 = cx - cardW / 2;
        int y0 = cy - cardH / 2 + 6;
        g.fill(x0 - 2, y0 - 2, x0 + cardW + 2, y0 + cardH + 2, 0xFF34D399);
        g.fill(x0, y0, x0 + cardW, y0 + cardH, 0xF0111827);
        g.fill(x0 + 4, y0 + 4, x0 + cardW - 4, y0 + 24, 0xFF1F2937);

        g.drawCenteredString(this.font, Component.translatable("gui.mc_stock_market.parcel.title"),
                cx, y0 + 10, 0xFFFACC15);

        // Draw expressive cardboard express parcel box in center
        int boxW = 76;
        int boxH = 54;
        float bounce = elapsed < 0.35f ? (float) Math.sin((elapsed / 0.35f) * Math.PI) * -10.0f : 0.0f;
        float shake = (elapsed >= 0.30f && elapsed < STAGE_TAPE_END)
                ? (float) Math.sin(elapsed * 55.0f) * 3.0f : 0.0f;
        int bx = Math.round(cx - boxW / 2.0f + shake);
        int by = Math.round(cy - 14 + bounce);

        // Box body (kraft cardboard brown with clean shading)
        g.fill(bx - 1, by - 1, bx + boxW + 1, by + boxH + 1, 0xFF3F2B1A);
        g.fill(bx, by, bx + boxW, by + boxH, 0xFFC08A4F);
        g.fill(bx, by, bx + boxW, by + 12, 0xFFD49D5F);
        g.fill(bx + 3, by + 12, bx + boxW - 3, by + boxH - 3, 0xFFB07B43);
        // Emerald shipping label sticker on front right
        g.fill(bx + boxW - 22, by + 22, bx + boxW - 6, by + 36, 0xFFF8FAFC);
        g.fill(bx + boxW - 20, by + 25, bx + boxW - 8, by + 27, 0xFF10B981);
        g.fill(bx + boxW - 20, by + 30, bx + boxW - 10, by + 32, 0xFF334155);

        if (elapsed < STAGE_TAPE_END) {
            // Stage 0: Tape ripping across the seam
            float p = Math.min(1.0f, elapsed / STAGE_TAPE_END);
            int tapeLeft = bx + (int) (boxW * p);
            g.fill(tapeLeft, by + 9, bx + boxW, by + 15, 0xFF34D399);
            // Glowing rip spark
            if (tapeLeft < bx + boxW) {
                g.fill(tapeLeft - 2, by + 7, tapeLeft + 3, by + 17, 0xFFFACC15);
            }
            g.drawCenteredString(this.font, Component.translatable("gui.mc_stock_market.parcel.unsealing"),
                    cx, cy + 54, 0xFF38BDF8);
        } else {
            // Stage 1 & 2: Flaps open + burst particles + item rising!
            float openT = Math.min(1.0f, (elapsed - STAGE_TAPE_END) / 0.35f);
            int flapH = (int) (16 * openT);
            // Dark open interior cavity
            g.fill(bx + 4, by + 2, bx + boxW - 4, by + 14, 0xFF1E140B);
            // Left & right popped flaps
            g.fill(bx - (int) (10 * openT), by - flapH, bx + boxW / 2 - 2, by + 2, 0xFFD49D5F);
            g.fill(bx + boxW / 2 + 2, by - flapH, bx + boxW + (int) (10 * openT), by + 2, 0xFFD49D5F);

            // Burst particles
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

            // Item floating up out of the open parcel!
            float riseT = Math.min(1.0f, (elapsed - STAGE_TAPE_END) / (STAGE_BURST_END - STAGE_TAPE_END));
            float smooth = 1.0f - (1.0f - riseT) * (1.0f - riseT);
            float floatBob = elapsed >= STAGE_BURST_END ? (float) Math.sin((elapsed - STAGE_BURST_END) * 3.5f) * 2.5f : 0.0f;
            float itemY = (by + 4) - 28.0f * smooth + floatBob;

            // Soft glowing emerald-gold halo behind item
            int haloR = (int) (20 * smooth);
            if (haloR > 2) {
                g.fill(cx - haloR, (int) itemY - haloR, cx + haloR, (int) itemY + haloR, 0x4434D399);
                g.fill(cx - haloR / 2, (int) itemY - haloR / 2, cx + haloR / 2, (int) itemY + haloR / 2, 0x55FACC15);
            }

            // Render item at crisp 2.0x scale
            PoseStack pose = g.pose();
            pose.pushPose();
            pose.translate(cx - 16.0f, itemY - 16.0f, 150.0f);
            pose.scale(2.0f, 2.0f, 1.0f);
            g.renderItem(previewStack, 0, 0);
            pose.popPose();

            if (elapsed >= STAGE_BURST_END) {
                claimBtn.visible = true;
                closeBtn.visible = true;

                Component itemTitle = Component.literal(previewStack.getHoverName().getString() + "  ×" + count);
                g.drawCenteredString(this.font, itemTitle, cx, cy + 44, 0xFFFACC15);
                g.drawCenteredString(this.font,
                        Component.translatable("gui.mc_stock_market.parcel.paid_info", String.format("%.2f", totalPaidCr)),
                        cx, cy + 56, 0xFF94A3B8);

                // Hover tooltip on the revealed item
                if (mouseX >= cx - 20 && mouseX <= cx + 20 && mouseY >= (int) itemY - 20 && mouseY <= (int) itemY + 20) {
                    g.renderTooltip(this.font, previewStack, mouseX, mouseY);
                }
            }
        }

        // Render buttons on top
        for (var r : this.renderables) {
            r.render(g, mouseX, mouseY, partialTick);
        }
    }
}
