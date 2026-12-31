package com.leif.mcstockmarket.client;

import com.leif.mcstockmarket.MCStockMarket;
import com.leif.mcstockmarket.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Authentic Minecraft-native 10-chapter Illustrated & Scrollable Emerald Ledger Guide Book (v1.5.0).
 * Supports keyboard Left/Right paging, mouse-wheel scrolling for rich detailed chapters, and E/ESC close.
 */
public class StockGuideBookScreen extends Screen {
    public static final int TOTAL_PAGES = 11;

    private static final ResourceLocation BOOK_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MCStockMarket.MOD_ID, "textures/gui/stock_guide_book.png");

    private static final int TEX_BOOK_W = 248;
    private static final int TEX_BOOK_H = 180;

    private static final int INK_TITLE = 0xFF15472E;
    private static final int INK_CHAPTER = 0xFF2B1E12;
    private static final int INK_BODY = 0xFF33291E;
    private static final int INK_DIM = 0xFF6E5E4B;

    private int pageIndex = 0;
    private int scrollLine = 0;
    private int maxScrollLine = 0;
    private int bookX, bookY, bookW, bookH;

    public StockGuideBookScreen() {
        super(Component.translatable("guide.mc_stock_market.book_title"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        super.init();
        bookW = Math.min(this.width - 18, 352);
        bookH = Math.min(this.height - 32, 248);
        bookX = (this.width - bookW) / 2;
        bookY = (this.height - bookH) / 2 + 6;
        rebuildButtons();
    }

    private void playPageTurn() {
        Minecraft.getInstance().getSoundManager().play(
                SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
    }

    private void setPage(int newPage) {
        int clamped = Math.max(0, Math.min(TOTAL_PAGES - 1, newPage));
        if (clamped != pageIndex) {
            pageIndex = clamped;
            scrollLine = 0;
            playPageTurn();
            rebuildButtons();
        }
    }

    private void rebuildButtons() {
        this.clearWidgets();
        int navY = bookY + bookH - 27;

        PageArrowButton prevBtn = new PageArrowButton(bookX + 18, navY + 2, false, b -> setPage(pageIndex - 1));
        prevBtn.active = pageIndex > 0;
        addRenderableWidget(prevBtn);

        Button closeBtn = Button.builder(Component.translatable("guide.mc_stock_market.btn.close"), b -> onClose())
                .bounds(bookX + (bookW - 76) / 2, navY, 76, 18).build();
        addRenderableWidget(closeBtn);

        PageArrowButton nextBtn = new PageArrowButton(bookX + bookW - 41, navY + 2, true, b -> setPage(pageIndex + 1));
        nextBtn.active = pageIndex < TOTAL_PAGES - 1;
        addRenderableWidget(nextBtn);
    }

    private int tabWidth() {
        return Math.min(30, (bookW - 24) / TOTAL_PAGES);
    }

    private int tabStartX() {
        int totalW = tabWidth() * TOTAL_PAGES + (TOTAL_PAGES - 1) * 2;
        return bookX + (bookW - totalW) / 2;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (maxScrollLine > 0) {
            int delta = scrollY > 0 ? -2 : 2;
            scrollLine = Math.max(0, Math.min(maxScrollLine, scrollLine + delta));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int tw = tabWidth();
        int sx = tabStartX();
        int ty = bookY - 16;
        if (mouseY >= ty && mouseY <= bookY + 2) {
            for (int i = 0; i < TOTAL_PAGES; i++) {
                int x = sx + i * (tw + 2);
                if (mouseX >= x && mouseX < x + tw) {
                    setPage(i);
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.minecraft != null && this.minecraft.options.keyInventory.matches(keyCode, scanCode)) {
            this.onClose();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_LEFT && pageIndex > 0) {
            setPage(pageIndex - 1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT && pageIndex < TOTAL_PAGES - 1) {
            setPage(pageIndex + 1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_UP && scrollLine > 0) {
            scrollLine = Math.max(0, scrollLine - 2);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_DOWN && scrollLine < maxScrollLine) {
            scrollLine = Math.min(maxScrollLine, scrollLine + 2);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);

        int tw = tabWidth();
        int sx = tabStartX();
        for (int i = 0; i < TOTAL_PAGES; i++) {
            int tx = sx + i * (tw + 2);
            boolean active = (i == pageIndex);
            int ty = active ? bookY - 16 : bookY - 13;
            int th = active ? 18 : 14;
            boolean hovered = mouseX >= tx && mouseX < tx + tw && mouseY >= ty && mouseY <= bookY + 2;

            int border = 0xFF0E261C;
            int fill = active ? 0xFFF7ECD2 : (hovered ? 0xFF2B8A59 : 0xFF195E3C);
            int hi = active ? 0xFFFFF8E6 : 0xFF39B873;
            int sh = active ? 0xFFD4BE92 : 0xFF113D27;

            g.fill(tx + 1, ty, tx + tw - 1, ty + th, border);
            g.fill(tx, ty + 1, tx + tw, ty + th, border);
            g.fill(tx + 1, ty + 1, tx + tw - 1, ty + th, fill);
            g.fill(tx + 1, ty + 1, tx + tw - 1, ty + 2, hi);
            g.fill(tx + 1, ty + 1, tx + 2, ty + th, hi);
            g.fill(tx + tw - 2, ty + 2, tx + tw - 1, ty + th, sh);

            String num = String.valueOf(i + 1);
            int nx = tx + (tw - this.font.width(num)) / 2;
            int ny = ty + (active ? 5 : 4);
            g.drawString(this.font, num, nx, ny, active ? INK_TITLE : 0xFFFFF3C4, !active);
        }

        renderNineSliceBook(g, bookX, bookY, bookW, bookH);
    }

    private void renderNineSliceBook(GuiGraphics g, int x, int y, int w, int h) {
        int b = 14;
        int midTexW = TEX_BOOK_W - b * 2;
        int midTexH = TEX_BOOK_H - b * 2;
        int midW = Math.max(1, w - b * 2);
        int midH = Math.max(1, h - b * 2);

        g.blit(BOOK_TEXTURE, x, y, b, b, 0, 0, b, b, 256, 256);
        g.blit(BOOK_TEXTURE, x + w - b, y, b, b, TEX_BOOK_W - b, 0, b, b, 256, 256);
        g.blit(BOOK_TEXTURE, x, y + h - b, b, b, 0, TEX_BOOK_H - b, b, b, 256, 256);
        g.blit(BOOK_TEXTURE, x + w - b, y + h - b, b, b, TEX_BOOK_W - b, TEX_BOOK_H - b, b, b, 256, 256);

        g.blit(BOOK_TEXTURE, x + b, y, midW, b, b, 0, midTexW, b, 256, 256);
        g.blit(BOOK_TEXTURE, x + b, y + h - b, midW, b, b, TEX_BOOK_H - b, midTexW, b, 256, 256);
        g.blit(BOOK_TEXTURE, x, y + b, b, midH, 0, b, b, midTexH, 256, 256);
        g.blit(BOOK_TEXTURE, x + w - b, y + b, b, midH, TEX_BOOK_W - b, b, b, midTexH, 256, 256);

        g.blit(BOOK_TEXTURE, x + b, y + b, midW, midH, b, b, midTexW, midTexH, 256, 256);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        Component bookTitle = Component.translatable("guide.mc_stock_market.book_title");
        g.renderItem(new ItemStack(ModItems.STOCK_GUIDE_BOOK.get()), bookX + 14, bookY + 12);
        g.drawString(this.font, bookTitle, bookX + 34, bookY + 16, INK_TITLE, false);

        String pageIndicator = String.format("%d / %d", pageIndex + 1, TOTAL_PAGES);
        g.drawString(this.font, pageIndicator, bookX + bookW - 18 - this.font.width(pageIndicator), bookY + 16, INK_DIM, false);

        g.fill(bookX + 14, bookY + 31, bookX + bookW - 14, bookY + 32, 0xFFB8934A);
        g.fill(bookX + 14, bookY + 32, bookX + bookW - 14, bookY + 33, 0xFFFFF8E6);

        int chapterNum = pageIndex + 1;
        Component chapterTitle = Component.translatable("guide.mc_stock_market.p" + chapterNum + ".title");
        g.drawString(this.font, chapterTitle, bookX + 16, bookY + 40, INK_CHAPTER, false);

        ItemStack[] icons = chapterIcons(pageIndex);
        int iconRight = bookX + bookW - 16;
        for (int i = icons.length - 1; i >= 0; i--) {
            int ix = iconRight - 18 * (icons.length - i);
            int iy = bookY + 35;
            g.fill(ix - 1, iy - 1, ix + 17, iy + 17, 0xFF9E8458);
            g.fill(ix, iy, ix + 16, iy + 16, 0xFFE9DAB6);
            g.renderItem(icons[i], ix, iy);
        }

        g.fill(bookX + 16, bookY + 54, bookX + bookW - 16, bookY + 55, 0x554A3820);

        // Build all wrapped lines for smooth mouse-wheel scrolling!
        Component body = Component.translatable("guide.mc_stock_market.p" + chapterNum + ".body");
        int maxTextWidth = bookW - 42;
        List<FormattedCharSequence> allLines = new ArrayList<>();
        for (String para : body.getString().split("\n")) {
            if (para.isEmpty()) {
                allLines.add(FormattedCharSequence.EMPTY);
            } else {
                allLines.addAll(this.font.split(Component.literal(para), maxTextWidth));
            }
        }

        int topY = bookY + 59;
        int bottomY = bookY + bookH - 33;
        int lineHeight = 10;
        int visibleLines = Math.max(4, (bottomY - topY) / lineHeight);
        maxScrollLine = Math.max(0, allLines.size() - visibleLines);
        if (scrollLine > maxScrollLine) scrollLine = maxScrollLine;

        for (int i = 0; i < visibleLines && (scrollLine + i) < allLines.size(); i++) {
            FormattedCharSequence seq = allLines.get(scrollLine + i);
            if (seq != FormattedCharSequence.EMPTY) {
                g.drawString(this.font, seq, bookX + 17, topY + i * lineHeight, INK_BODY, false);
            }
        }

        // Draw crisp parchment scrollbar when chapter has extra lines!
        if (maxScrollLine > 0) {
            int trackX = bookX + bookW - 20;
            int trackH = Math.max(20, bottomY - topY);
            g.fill(trackX, topY, trackX + 4, topY + trackH, 0x448B7355);
            int thumbH = Math.max(14, (int) ((double) visibleLines / allLines.size() * trackH));
            int thumbY = topY + (int) ((double) scrollLine / maxScrollLine * (trackH - thumbH));
            g.fill(trackX, thumbY, trackX + 4, thumbY + thumbH, 0xFF7B5B32);

            String scrollHint = Component.translatable("guide.mc_stock_market.scroll_hint").getString();
            g.drawString(this.font, scrollHint, bookX + bookW - 22 - this.font.width(scrollHint), bottomY - 1, INK_DIM, false);
        }

        for (int i = icons.length - 1; i >= 0; i--) {
            int ix = iconRight - 18 * (icons.length - i);
            int iy = bookY + 35;
            if (mouseX >= ix && mouseX < ix + 16 && mouseY >= iy && mouseY < iy + 16) {
                g.renderTooltip(this.font, icons[i], mouseX, mouseY);
            }
        }
    }

    private static ItemStack[] chapterIcons(int page) {
        return switch (page) {
            case 0 -> new ItemStack[]{new ItemStack(ModItems.STOCK_PHONE.get()), new ItemStack(ModItems.STOCK_TERMINAL.get())};
            case 1 -> new ItemStack[]{new ItemStack(Items.COMPASS), new ItemStack(Items.CLOCK)};
            case 2 -> new ItemStack[]{new ItemStack(Items.DEEPSLATE_DIAMOND_ORE), new ItemStack(Items.IRON_BLOCK), new ItemStack(Items.BRICKS)};
            case 3 -> new ItemStack[]{new ItemStack(Items.ENDER_PEARL), new ItemStack(Items.GOLDEN_CARROT), new ItemStack(Items.REDSTONE_BLOCK)};
            case 4 -> new ItemStack[]{new ItemStack(ModItems.STOCK_CERTIFICATE.get()), new ItemStack(Items.DIAMOND_SWORD)};
            case 5 -> new ItemStack[]{new ItemStack(Items.EMERALD), new ItemStack(Items.DIAMOND), new ItemStack(Items.NETHERITE_INGOT)};
            case 6 -> new ItemStack[]{new ItemStack(Items.IRON_INGOT), new ItemStack(Items.NETHER_STAR)};
            case 7 -> new ItemStack[]{new ItemStack(Items.GOLD_INGOT), new ItemStack(Items.IRON_AXE)};
            case 8 -> new ItemStack[]{new ItemStack(Items.BELL), new ItemStack(Items.PAPER)};
            case 9 -> new ItemStack[]{new ItemStack(ModItems.STOCK_LED_BOARD.get()), new ItemStack(ModItems.STOCK_GUIDE_BOOK.get())};
            default -> new ItemStack[]{
                    new ItemStack(ModItems.ANCIENT_STOCK_CERTIFICATE.get()),
                    new ItemStack(ModItems.CR_VENDING_MACHINE.get()),
                    new ItemStack(ModItems.GOLDEN_ABACUS.get())
            };
        };
    }

    private static class PageArrowButton extends Button {
        private final boolean forward;

        PageArrowButton(int x, int y, boolean forward, OnPress onPress) {
            super(x, y, 23, 13, Component.empty(), onPress, DEFAULT_NARRATION);
            this.forward = forward;
        }

        @Override
        public void playDownSound(net.minecraft.client.sounds.SoundManager handler) {
            handler.play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            if (!this.active) return;
            int u = this.isHoveredOrFocused() ? 26 : 0;
            int v = this.forward ? 192 : 208;
            g.blit(BOOK_TEXTURE, this.getX(), this.getY(), u, v, 23, 13, 256, 256);
        }
    }
}
