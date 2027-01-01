package com.leif.mcstockmarket.client;

import com.leif.mcstockmarket.core.StockId;
import com.leif.mcstockmarket.item.StockCertificateItem;
import com.leif.mcstockmarket.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Locale;
import java.util.Random;

/**
 * 60 FPS 3-Stage Unsealing & Reveal Cinematic Screen for Ancient Bearer Certificates & Distressed Junk Bonds (v1.7.0).
 * Stage 1 (0.00s - 0.58s): Wax seal tremor, converging golden magic runes, and cracking crimson wax shards.
 * Stage 2 (0.58s - 1.18s): Radiant totem-style light burst, smooth 3D-like parchment flip & ticker roulette lock-in.
 * Stage 3 (1.18s+): Rarity-tiered reveal card (Common Azure / Rare Amethyst-Gold / Legendary Gold + Confetti Rain).
 * Items/CR are already safely granted server-side before opening, so skipping early NEVER loses rewards.
 */
public class CertificateUnsealScreen extends Screen {
    private static final float STAGE1_END = 0.58f;
    private static final float STAGE2_END = 1.18f;
    private static final String[] ROULETTE_CODES = {"DSM", "IGS", "BKC", "EEX", "VAG", "RST", "ETF"};

    private final boolean isBond;
    private final String stockCode;
    private final int shares;
    private final double valueCr;
    private final int rarityTier; // 0 = Common, 1 = Rare, 2 = Legendary

    private final long startNanos;
    private boolean playedSealBreak = false;
    private boolean playedRevealChime = false;
    private Button collectBtn;

    private final ItemStack sealedStack;
    private final ItemStack revealedStack;
    private final ItemStack badgeStack;

    // Deterministic visual particles for wax shards & celebratory confetti
    private static final int PARTICLE_COUNT = 44;
    private final float[] pAngle = new float[PARTICLE_COUNT];
    private final float[] pSpeed = new float[PARTICLE_COUNT];
    private final float[] pSize = new float[PARTICLE_COUNT];
    private final int[] pColor = new int[PARTICLE_COUNT];
    private final float[] pFallX = new float[PARTICLE_COUNT];
    private final float[] pFallPhase = new float[PARTICLE_COUNT];

    public CertificateUnsealScreen(boolean isBond, String stockCode, int shares, double valueCr, int rarityTier) {
        super(Component.translatable(isBond
                ? "gui.mc_stock_market.unseal.bond_title"
                : "gui.mc_stock_market.unseal.cert_title"));
        this.isBond = isBond;
        this.stockCode = stockCode != null ? stockCode : "DSM";
        this.shares = Math.max(1, shares);
        this.valueCr = Math.max(0.0, valueCr);
        this.rarityTier = Math.max(0, Math.min(2, rarityTier));
        this.startNanos = System.nanoTime();

        this.sealedStack = new ItemStack(isBond ? ModItems.DISTRESSED_JUNK_BOND.get() : ModItems.ANCIENT_STOCK_CERTIFICATE.get());
        if (isBond) {
            this.revealedStack = new ItemStack(rarityTier >= 2 ? Items.NETHER_STAR : (rarityTier == 1 ? Items.GOLD_BLOCK : Items.EMERALD));
            this.badgeStack = new ItemStack(Items.GOLD_INGOT);
        } else {
            StockId sid = StockId.fromCode(this.stockCode).orElse(StockId.DSM);
            this.revealedStack = StockCertificateItem.createCertificate(sid, this.shares);
            this.badgeStack = badgeForStock(this.stockCode);
        }

        Random rng = new Random(System.nanoTime() ^ (long) this.shares * 31L);
        int[] palette = rarityPalette(this.rarityTier);
        for (int i = 0; i < PARTICLE_COUNT; i++) {
            pAngle[i] = (float) (rng.nextDouble() * Math.PI * 2.0);
            pSpeed[i] = 45.0f + rng.nextFloat() * 135.0f;
            pSize[i] = 2.0f + rng.nextFloat() * 2.8f;
            pColor[i] = palette[rng.nextInt(palette.length)];
            pFallX[i] = (rng.nextFloat() - 0.5f) * 260.0f;
            pFallPhase[i] = rng.nextFloat();
        }
    }

    private static ItemStack badgeForStock(String code) {
        return switch (code.toUpperCase(Locale.ROOT)) {
            case "DSM" -> new ItemStack(Items.IRON_INGOT);
            case "IGS" -> new ItemStack(Items.IRON_SWORD);
            case "BKC" -> new ItemStack(Items.STONE_BRICKS);
            case "EEX" -> new ItemStack(Items.ENDER_PEARL);
            case "VAG" -> new ItemStack(Items.WHEAT);
            case "RST" -> new ItemStack(Items.REDSTONE_BLOCK);
            default -> new ItemStack(Items.EMERALD);
        };
    }

    private static int[] rarityPalette(int tier) {
        return switch (tier) {
            case 2 -> new int[]{0xFFFFD84D, 0xFFFF9F1C, 0xFFFFF3B0, 0xFF4ADE80, 0xFFFF5E5E};
            case 1 -> new int[]{0xFFC084FC, 0xFFE879F9, 0xFFFFD84D, 0xFF93C5FD};
            default -> new int[]{0xFF38BDF8, 0xFF7DD3FC, 0xFF4ADE80, 0xFFE2E8F0};
        };
    }

    private int primaryRarityColor() {
        return switch (rarityTier) {
            case 2 -> 0xFFFFD84D;
            case 1 -> 0xFFC084FC;
            default -> 0xFF38BDF8;
        };
    }

    private int secondaryRarityColor() {
        return switch (rarityTier) {
            case 2 -> 0xFFFF9F1C;
            case 1 -> 0xFF7E22CE;
            default -> 0xFF0284C7;
        };
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        super.init();
        int btnW = 104;
        int btnH = 20;
        collectBtn = Button.builder(Component.translatable("gui.mc_stock_market.unseal.collect"), b -> onClose())
                .bounds((this.width - btnW) / 2, this.height / 2 + 64, btnW, btnH).build();
        collectBtn.visible = false;
        addRenderableWidget(collectBtn);
    }

    private float elapsedSeconds() {
        return (System.nanoTime() - startNanos) / 1_000_000_000.0f;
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
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        // Allow clicking anywhere outside button after Stage 1 to close swiftly
        if (elapsedSeconds() >= STAGE2_END) {
            onClose();
            return true;
        }
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Intentionally do NOT call super.renderBackground() so Minecraft 1.21.1's Gaussian blur shader
        // never fogs over the crisp 3-stage unsealing cinematic!
        float bgAlpha = Math.min(0.74f, elapsedSeconds() * 2.6f);
        g.fill(0, 0, this.width, this.height, withAlpha(0x060A10, bgAlpha));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        float t = elapsedSeconds();
        int cx = this.width / 2;
        int cy = this.height / 2 - 4;

        // Play audio cues cleanly once per stage transition
        if (!playedSealBreak && t >= STAGE1_END) {
            playedSealBreak = true;
            Minecraft.getInstance().getSoundManager().play(
                    SimpleSoundInstance.forUI(SoundEvents.AMETHYST_CLUSTER_BREAK, 1.15f, 0.7f));
        }
        if (!playedRevealChime && t >= STAGE2_END) {
            playedRevealChime = true;
            Minecraft.getInstance().getSoundManager().play(
                    SimpleSoundInstance.forUI(rarityTier >= 2 ? SoundEvents.PLAYER_LEVELUP : SoundEvents.EXPERIENCE_ORB_PICKUP,
                            rarityTier >= 2 ? 1.1f : 1.3f, 0.8f));
        }

        if (collectBtn != null) {
            collectBtn.visible = (t >= STAGE2_END);
        }

        // Draw crisp dark backdrop first (no blur), then the 3-stage animation, then buttons on top!
        renderBackground(g, mouseX, mouseY, partialTick);

        if (t < STAGE1_END) {
            renderStage1Tremor(g, cx, cy, t / STAGE1_END);
        } else if (t < STAGE2_END) {
            renderStage2FlipAndBurst(g, cx, cy, (t - STAGE1_END) / (STAGE2_END - STAGE1_END));
        } else {
            renderStage3Reveal(g, cx, cy, t - STAGE2_END);
        }

        for (var renderable : this.renderables) {
            renderable.render(g, mouseX, mouseY, partialTick);
        }
    }

    private void renderStage1Tremor(GuiGraphics g, int cx, int cy, float p) {
        // Accelerating tremor + converging golden rune ring
        float intensity = 1.5f + p * p * 7.0f;
        float shakeX = (float) Math.sin(p * 62.0f) * intensity;
        float shakeY = (float) Math.cos(p * 74.0f) * intensity * 0.7f;

        // Converging magic ring particles pulling toward the wax seal
        float ringRadius = 78.0f * (1.0f - p * 0.72f);
        for (int i = 0; i < 16; i++) {
            float ang = (float) (i * (Math.PI * 2.0 / 16.0) + p * 3.8);
            int px = Math.round(cx + (float) Math.cos(ang) * ringRadius);
            int py = Math.round(cy + (float) Math.sin(ang) * ringRadius);
            int col = (i % 2 == 0) ? withAlpha(0xFFD84D, 0.45f + p * 0.5f) : withAlpha(primaryRarityColor(), 0.4f + p * 0.55f);
            g.fill(px - 2, py - 2, px + 2, py + 2, col);
        }

        // Subtle growing parchment card aura
        int cardW = 148;
        int cardH = 92;
        int x = Math.round(cx - cardW / 2.0f + shakeX);
        int y = Math.round(cy - cardH / 2.0f + shakeY);
        g.fill(x - 2, y - 2, x + cardW + 2, y + cardH + 2, withAlpha(0xC9A24D, 0.35f + p * 0.45f));
        g.fill(x, y, x + cardW, y + cardH, 0xE8221A14);
        drawBorder(g, x, y, cardW, cardH, 0xFFD4AF37);

        // Centered zoomed sealed item
        float scale = 3.0f + p * 0.55f;
        drawScaledItem(g, sealedStack, cx + shakeX, cy - 6 + shakeY, scale);

        // Crimson wax seal fracture crack lines appearing near end of stage 1
        if (p > 0.45f) {
            float crack = (p - 0.45f) / 0.55f;
            int len = Math.round(14 * crack);
            int glow = withAlpha(0xFF4D4D, 0.7f + 0.3f * crack);
            g.fill(cx - len, cy - 6, cx + len, cy - 5, glow);
            g.fill(cx, cy - 6 - len, cx + 1, cy - 6 + len, glow);
        }

        Component status = Component.translatable("gui.mc_stock_market.unseal.breaking");
        g.drawCenteredString(this.font, status, cx, cy + 56, 0xFFFFD84D);
    }

    private void renderStage2FlipAndBurst(GuiGraphics g, int cx, int cy, float p) {
        int primary = primaryRarityColor();

        // Radial burst rays & wax shards flying outward
        float flashAlpha = Math.max(0.0f, 1.0f - p * 1.45f);
        if (flashAlpha > 0.01f) {
            int r = Math.round(35 + p * 150);
            g.fill(cx - r, cy - r / 2, cx + r, cy + r / 2, withAlpha(primary, flashAlpha * 0.35f));
            g.fill(cx - r / 2, cy - r, cx + r / 2, cy + r, withAlpha(0xFFFFFF, flashAlpha * 0.28f));
        }

        for (int i = 0; i < PARTICLE_COUNT; i++) {
            float dist = p * pSpeed[i];
            int px = Math.round(cx + (float) Math.cos(pAngle[i]) * dist);
            int py = Math.round(cy + (float) Math.sin(pAngle[i]) * dist);
            int sz = Math.max(1, Math.round(pSize[i] * (1.0f - p * 0.45f)));
            g.fill(px - sz, py - sz, px + sz, py + sz, withAlpha(pColor[i], Math.max(0.0f, 1.0f - p * 0.75f)));
        }

        // Smooth 3D-style horizontal flip (width compresses to 0 at p=0.5, then expands as revealed certificate!)
        float flipCos = (float) Math.abs(Math.cos(p * Math.PI));
        float scaleX = Math.max(0.08f, flipCos);
        boolean flipped = p >= 0.5f;

        int cardW = Math.max(10, Math.round(210 * scaleX));
        int cardH = 112;
        int x = cx - cardW / 2;
        int y = cy - cardH / 2;
        g.fill(x - 3, y - 3, x + cardW + 3, y + cardH + 3, withAlpha(primary, 0.55f));
        g.fill(x, y, x + cardW, y + cardH, 0xF0111824);
        drawBorder(g, x, y, cardW, cardH, primary);

        // Scaled flipping icon
        var pose = g.pose();
        pose.pushPose();
        pose.translate(cx, cy - 12, 100);
        pose.scale(3.4f * scaleX, 3.4f, 1.0f);
        g.renderItem(flipped ? revealedStack : sealedStack, -8, -8);
        pose.popPose();

        // Ticker roulette spinning fast and decelerating into final code
        if (!isBond && flipped) {
            int spinIdx = (int) (p * 32.0f) % ROULETTE_CODES.length;
            String displayCode = p > 0.85f ? stockCode : ROULETTE_CODES[spinIdx];
            int displayShares = p > 0.85f ? shares : (5 + (spinIdx * 7) % 40);
            g.drawCenteredString(this.font, Component.literal(displayCode + "  ×  " + displayShares),
                    cx, cy + 28, primary);
        } else if (isBond && flipped) {
            double rollingCr = valueCr * (0.25 + 0.75 * ((p - 0.5f) * 2.0f));
            g.drawCenteredString(this.font, Component.literal(String.format("+%.1f CR", rollingCr)),
                    cx, cy + 28, primary);
        }
    }

    private void renderStage3Reveal(GuiGraphics g, int cx, int cy, float s3) {
        int primary = primaryRarityColor();
        int secondary = secondaryRarityColor();
        float pulse = 0.78f + 0.22f * (float) Math.sin(s3 * 5.2f);
        float popScale = 1.0f + Math.max(0.0f, 0.14f * (1.0f - Math.min(1.0f, s3 * 4.0f)));

        // Confetti & sparkle shower for Rare / Legendary reveals
        if (rarityTier >= 1) {
            int count = rarityTier >= 2 ? PARTICLE_COUNT : PARTICLE_COUNT / 2;
            for (int i = 0; i < count; i++) {
                float cycle = (s3 * 0.42f + pFallPhase[i]) % 1.0f;
                int px = Math.round(cx + pFallX[i] + (float) Math.sin(s3 * 3.0f + i) * 14.0f);
                int py = Math.round((cy - 95) + cycle * 210.0f);
                float alpha = (1.0f - Math.abs(cycle - 0.5f) * 2.0f) * 0.88f;
                int sz = Math.max(1, Math.round(pSize[i]));
                g.fill(px - sz, py - sz, px + sz, py + sz, withAlpha(pColor[i], Math.max(0.0f, alpha)));
            }
        }

        // Rotating glowing outer aura bars for Legendary tier
        int cardW = Math.round(236 * popScale);
        int cardH = Math.round(126 * popScale);
        int x = cx - cardW / 2;
        int y = cy - cardH / 2 - 4;

        if (rarityTier >= 2) {
            int auraPad = 7 + (int) (Math.sin(s3 * 6.0f) * 2.0f);
            g.fill(x - auraPad, y - auraPad, x + cardW + auraPad, y + cardH + auraPad, withAlpha(primary, 0.24f * pulse));
        }
        g.fill(x - 3, y - 3, x + cardW + 3, y + cardH + 3, withAlpha(primary, 0.65f * pulse));
        g.fill(x, y, x + cardW, y + cardH, 0xF5121A26);
        g.fill(x + 2, y + 2, x + cardW - 2, y + 22, withAlpha(secondary, 0.45f));
        drawBorder(g, x, y, cardW, cardH, primary);
        drawBorder(g, x + 2, y + 2, cardW - 4, cardH - 4, withAlpha(0xFFFFFF, 0.22f));

        // Rarity banner header
        String rarityKey = switch (rarityTier) {
            case 2 -> "gui.mc_stock_market.unseal.rarity_legendary";
            case 1 -> "gui.mc_stock_market.unseal.rarity_rare";
            default -> "gui.mc_stock_market.unseal.rarity_common";
        };
        g.drawCenteredString(this.font, Component.translatable(rarityKey), cx, y + 8, primary);

        // Enlarged glowing revealed item + sector badge floating smoothly
        float bob = (float) Math.sin(s3 * 3.8f) * 2.5f;
        drawScaledItem(g, revealedStack, cx, y + 52 + bob, 3.3f);
        drawScaledItem(g, badgeStack, cx + 26, y + 62 + bob * 0.6f, 1.35f);

        // Big crisp result typography
        if (isBond) {
            Component mainLine = Component.translatable("gui.mc_stock_market.unseal.bond_result",
                    String.format("%.1f", valueCr));
            g.drawCenteredString(this.font, mainLine, cx, y + 84, primary);
            Component subLine = Component.translatable(rarityTier >= 2
                    ? "gui.mc_stock_market.unseal.bond_jackpot_sub"
                    : "gui.mc_stock_market.unseal.bond_normal_sub");
            g.drawCenteredString(this.font, subLine, cx, y + 98, 0xFFE2E8F0);
        } else {
            Component mainLine = Component.translatable("gui.mc_stock_market.unseal.cert_result",
                    stockCode, shares);
            g.drawCenteredString(this.font, mainLine, cx, y + 84, primary);
            Component subLine = Component.translatable("gui.mc_stock_market.unseal.cert_value",
                    String.format("%.1f", valueCr));
            g.drawCenteredString(this.font, subLine, cx, y + 98, 0xFF4ADE80);
        }
    }

    private void drawScaledItem(GuiGraphics g, ItemStack stack, float centerX, float centerY, float scale) {
        var pose = g.pose();
        pose.pushPose();
        pose.translate(centerX, centerY, 100);
        pose.scale(scale, scale, 1.0f);
        g.renderItem(stack, -8, -8);
        pose.popPose();
    }

    private static void drawBorder(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    private static int withAlpha(int rgb, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255.0f)));
        return (a << 24) | (rgb & 0x00FFFFFF);
    }
}
