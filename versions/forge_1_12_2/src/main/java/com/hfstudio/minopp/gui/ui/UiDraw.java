package com.hfstudio.minopp.gui.ui;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.BufferUtils;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import com.hfstudio.minopp.Mino;
import com.hfstudio.minopp.gui.TableGraphics;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;

import java.util.Locale;

import com.hfstudio.minopp.gui.CardThemes;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class UiDraw {

    private UiDraw() {
    }

    public static final int TITLE_YELLOW = 0xFFFFD43A;
    public static final int OUTLINE_DARK = 0xFF3A0A08;
    public static final int PANEL = 0xC05A0C0C;
    public static final int PANEL_DARK = 0xD0380606;
    public static final int TILE_TOP = 0xFFF0864A;
    public static final int TILE_BOTTOM = 0xFFD9472C;
    public static final int GLOW = 0xFFFFC21E;

    public static ResourceLocation ui(String name) {
        name = name.toLowerCase(Locale.ROOT);
        int colon = name.indexOf(':');
        return colon < 0 ? Mino.id("textures/gui/ui/" + name + ".png")
                : new ResourceLocation(name.substring(0, colon), "textures/gui/ui/" + name.substring(colon + 1) + ".png");
    }

    public static void roundRect(int x, int y, int right, int bottom, int r, int topColor, int bottomColor) {
        TableGraphics.roundRect(x, y, right, bottom, r, topColor, bottomColor);
    }

    public static void roundRect(int x1, int y1, int x2, int y2, int r, int color) {
        roundRect(x1, y1, x2, y2, r, color, color);
    }

    public static void roundFrame(int x1, int y1, int x2, int y2, int r, int border, int borderColor, int top,
                                  int bottom) {
        roundRect(x1, y1, x2, y2, r, borderColor);
        roundRect(x1 + border, y1 + border, x2 - border, y2 - border, Math.max(0, r - border), top, bottom);
    }

    public static int lerpColor(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int aa = a >>> 24, ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255;
        int ba = b >>> 24, br = b >> 16 & 255, bg = b >> 8 & 255, bb = b & 255;
        return (int) (aa + (ba - aa) * t) << 24 | (int) (ar + (br - ar) * t) << 16
                | (int) (ag + (bg - ag) * t) << 8
                | (int) (ab + (bb - ab) * t);
    }

    public static void panel(int x1, int y1, int x2, int y2) {
        roundRect(x1 + 2, y1 + 3, x2 + 2, y2 + 3, 6, 0x40000000);
        roundRect(x1, y1, x2, y2, 6, PANEL, PANEL_DARK);
    }

    public static void panelHeader(FontRenderer font, int x1, int y1, int x2, String caption) {
        roundRect(x1, y1, x2, y1 + 16, 6, 0xE0200404, 0xE0300606);
        font.drawStringWithShadow(caption, x1 + 8, y1 + 4, TITLE_YELLOW);
        GL11.glColor4f(1, 1, 1, 1);
    }

    public static void outlinedText(FontRenderer font, String text, float x, float y, float scale, int color,
                                    int outline) {
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, 0);
        GL11.glScalef(scale, scale, 1);
        String plain = TextFormatting.getTextWithoutFormattingCodes(text);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx != 0 || dy != 0) font.drawString(plain, dx, dy, outline);
            }
        }
        font.drawString(plain, 1, 2, outline);
        font.drawString(text, 0, 0, color);
        GL11.glPopMatrix();
        GL11.glColor4f(1, 1, 1, 1);
    }

    public static void scaledCentered(FontRenderer font, String text, float cx, float y, float scale, int color) {
        GL11.glPushMatrix();
        GL11.glTranslatef(cx, y, 0);
        GL11.glScalef(scale, scale, 1);
        // getStringWidth includes the spacing pixel after the last glyph
        GL11.glTranslatef(-(font.getStringWidth(text) - 1) / 2f, 0, 0);
        font.drawStringWithShadow(text, 0, 0, color);
        GL11.glPopMatrix();
        GL11.glColor4f(1, 1, 1, 1);
    }

    public static void fittedCentered(FontRenderer font, String text, float cx, float y, int maxWidth, int color) {
        int w = font.getStringWidth(text);
        float scale = w <= maxWidth ? 1f : Math.max(0.6f, maxWidth / (float) w);
        if (w * scale <= maxWidth) {
            scaledCentered(font, text, cx, y, scale, color);
        } else {
            marquee(font, text, cx - maxWidth / 2f, y, maxWidth, scale, color);
        }
    }

    public static void centeredHint(FontRenderer font, String text, int centerX, int top, int maxWidth, int color) {
        if (maxWidth <= 0) return;
        int width = Math.min(maxWidth, font.getStringWidth(text));
        int backgroundAlpha = (int) ((color >>> 24) * (144f / 255));
        roundRect(
                centerX - width / 2 - 4,
                top - 2,
                centerX + width / 2 + 3,
                top + font.FONT_HEIGHT + 2,
                3,
                backgroundAlpha << 24);
        fittedCentered(font, text, centerX, top, maxWidth, color);
    }

    private static final IntBuffer SCISSOR_BOX = BufferUtils.createIntBuffer(16);
    private static final FloatBuffer MODELVIEW = BufferUtils.createFloatBuffer(16);
    private static final long MARQUEE_PAUSE = 1200;
    private static final float MARQUEE_SPEED = 0.022f;

    public static void marquee(FontRenderer font, String text, float x, float y, float maxWidth, float scale,
                               int color) {
        float w = font.getStringWidth(text) * scale;
        if (w <= maxWidth) {
            drawScaled(font, text, x, y, scale, color);
            return;
        }
        float overflow = w - maxWidth;
        long travel = (long) (overflow / MARQUEE_SPEED);
        long cycle = 2 * travel + 2 * MARQUEE_PAUSE;
        long t = System.currentTimeMillis() % cycle;
        float offset;
        if (t < MARQUEE_PAUSE) offset = 0;
        else if (t < MARQUEE_PAUSE + travel) offset = overflow * (t - MARQUEE_PAUSE) / travel;
        else if (t < 2 * MARQUEE_PAUSE + travel) offset = overflow;
        else offset = overflow * (1 - (t - 2 * MARQUEE_PAUSE - travel) / (float) travel);
        boolean hadScissor = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        SCISSOR_BOX.clear();
        GL11.glGetInteger(GL11.GL_SCISSOR_BOX, SCISSOR_BOX);
        int px = SCISSOR_BOX.get(0), py = SCISSOR_BOX.get(1), pw = SCISSOR_BOX.get(2), ph = SCISSOR_BOX.get(3);
        clipTo(x, y - 1, maxWidth, 9 * scale + 2, hadScissor, px, py, pw, ph);
        drawScaled(font, text, x - offset, y, scale, color);
        if (hadScissor) GL11.glScissor(px, py, pw, ph);
        else GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    private static void drawScaled(FontRenderer font, String text, float x, float y, float scale, int color) {
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, 0);
        GL11.glScalef(scale, scale, 1);
        font.drawStringWithShadow(text, 0, 0, color);
        GL11.glPopMatrix();
    }

    private static void clipTo(float x, float y, float w, float h, boolean intersect, int px, int py, int pw, int ph) {
        Minecraft mc = Minecraft.getMinecraft();
        ScaledResolution res = new ScaledResolution(mc);
        int f = res.getScaleFactor();
        MODELVIEW.clear();
        GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, MODELVIEW);
        float sx = MODELVIEW.get(0), sy = MODELVIEW.get(5), tx = MODELVIEW.get(12), ty = MODELVIEW.get(13);
        int x1 = (int) Math.floor((x * sx + tx) * f), x2 = (int) Math.ceil(((x + w) * sx + tx) * f);
        int yTop = (int) Math.floor((y * sy + ty) * f), yBottom = (int) Math.ceil(((y + h) * sy + ty) * f);
        int bx = x1, by = mc.displayHeight - yBottom, bw = x2 - x1, bh = yBottom - yTop;
        if (intersect) {
            int ix1 = Math.max(bx, px), iy1 = Math.max(by, py);
            int ix2 = Math.min(bx + bw, px + pw), iy2 = Math.min(by + bh, py + ph);
            bx = ix1;
            by = iy1;
            bw = Math.max(0, ix2 - ix1);
            bh = Math.max(0, iy2 - iy1);
        }
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(bx, by, bw, bh);
    }

    public static void count(FontRenderer font, String text, int right, int bottom) {
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        font.drawStringWithShadow(text, right - font.getStringWidth(text), bottom - 8, 0xFFFFFFFF);
        GL11.glColor4f(1, 1, 1, 1);
    }

    public static void image(String name, float x, float y, float w, float h) {
        GL11.glColor4f(1, 1, 1, 1);
        Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(ui(name));
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GlStateManager.enableBlend();
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(w, h, 1);
        Gui.drawModalRectWithCustomSizedTexture(0, 0, 0, 0, 1, 1, 1, 1);
        GlStateManager.popMatrix();
    }

    /**
     * Draws any texture, such as an icon another mod registered.
     */
    public static void texture(ResourceLocation tex, float x, float y, float w, float h) {
        GL11.glColor4f(1, 1, 1, 1);
        Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(tex);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GlStateManager.enableBlend();
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(w, h, 1);
        Gui.drawModalRectWithCustomSizedTexture(0, 0, 0, 0, 1, 1, 1, 1);
        GlStateManager.popMatrix();
    }

    public static void icon(String id, float x, float y, float size) {
        texture(iconTexture(id, size), x, y, size, size);
    }

    public static ResourceLocation iconTexture(String id, float size) {
        int colon = id.indexOf(':');
        String name = id.substring(0, colon + 1) + "icon_" + id.substring(colon + 1);
        return ui(name + (size <= 24 ? "_s" : ""));
    }

    public static void background(int width, int height) {
        Minecraft mc = Minecraft.getMinecraft();
        TableGraphics.backdrop(width, height, Mouse.getX() * width / mc.displayWidth, height - 1 - Mouse.getY() * height / mc.displayHeight);
    }

    private record TooltipLayout(List<String> source, List<String> wrapped, List<Boolean> titles, int width,
                                 int maxWidth, FontRenderer font, long revision) {
    }

    private static TooltipLayout tooltipLayout;

    public static void tooltip(FontRenderer font, List<String> lines, int mouseX, int mouseY, int screenW,
                               int screenH) {
        if (lines.isEmpty()) return;
        int maxW = Math.max(80, Math.min(240, screenW - 24));
        long revision = CardThemes.INSTANCE.resourceRevision();
        TooltipLayout layout = tooltipLayout;
        if (layout == null || layout.font != font
                || layout.maxWidth != maxW
                || layout.revision != revision
                || !layout.source.equals(lines)) {
            List<String> wrapped = new ArrayList<>();
            List<Boolean> title = new ArrayList<>();
            for (int i = 0; i < lines.size(); i++) {
                for (String text : font.listFormattedStringToWidth(lines.get(i), maxW)) {
                    wrapped.add(text);
                    title.add(i == 0);
                }
            }
            int width = 0;
            for (String text : wrapped) width = Math.max(width, font.getStringWidth(text));
            layout = new TooltipLayout(new ArrayList<>(lines), wrapped, title, width, maxW, font, revision);
            tooltipLayout = layout;
        }
        List<String> wrapped = layout.wrapped;
        List<Boolean> title = layout.titles;
        int w = layout.width;
        int h = wrapped.size() * 10 - 2;
        int x = mouseX + 12, y = mouseY - 12;
        if (x + w + 4 > screenW) x = mouseX - 16 - w;
        x = Math.max(4, Math.min(x, screenW - w - 4));
        y = Math.max(4, Math.min(y, screenH - h - 6));
        GL11.glPushMatrix();
        GL11.glTranslatef(0, 0, 400);
        roundFrame(x - 4, y - 4, x + w + 4, y + h + 4, 4, 1, GLOW, 0xF0300808, 0xF0180404);
        for (int i = 0; i < wrapped.size(); i++) {
            font.drawStringWithShadow(wrapped.get(i), x, y + i * 10, title.get(i) ? TITLE_YELLOW : 0xFFE8E8E8);
        }
        GL11.glPopMatrix();
        GL11.glColor4f(1, 1, 1, 1);
    }

    public static void scissor(int x, int y, int w, int h) {
        Minecraft mc = Minecraft.getMinecraft();
        ScaledResolution res = new ScaledResolution(mc);
        int f = res.getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(x * f, mc.displayHeight - (y + h) * f, Math.max(0, w * f), Math.max(0, h * f));
    }

    public static void endScissor() {
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    public static int pill(FontRenderer font, int x, int y, String key, String label, boolean hover) {
        int kw = font.getStringWidth(key) + 8;
        int w = kw + font.getStringWidth(label) + 14;
        roundFrame(x, y, x + w, y + 18, 8, 1, hover ? GLOW : 0xFF5A5A5A, hover ? 0xFF4A4A4A : 0xFF2E2E2E, 0xFF1A1A1A);
        roundFrame(x + 4, y + 3, x + 4 + kw, y + 15, 2, 1, 0xFF8A8A8A, 0xFF3A3A3A, 0xFF2A2A2A);
        font.drawString(key, x + 8, y + 5, 0xFFE0E0E0);
        font.drawStringWithShadow(label, x + kw + 9, y + 5, 0xFFFFFFFF);
        GL11.glColor4f(1, 1, 1, 1);
        return w;
    }

    public static int pillWidth(FontRenderer font, String key, String label) {
        return font.getStringWidth(key) + 8 + font.getStringWidth(label) + 14;
    }
}
