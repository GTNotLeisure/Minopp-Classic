package com.hfstudio.minopp.gui.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.util.text.TextFormatting;
import com.hfstudio.minopp.gui.SettingsCanvas;
import com.hfstudio.minopp.gui.TextureRegion;
import com.hfstudio.minopp.gui.SettingsFont;
import com.hfstudio.minopp.gui.CardThemes;
import net.minecraft.util.ResourceLocation;
import com.hfstudio.minopp.game.CardFace;
import com.hfstudio.minopp.render.CardRenderRegistry;

public class SettingsDraw {
    private final SettingsCanvas canvas;
    private static final TextureRegion CORNER_CROP = new TextureRegion(5, 14, 22, 22, 32, 50);

    public SettingsDraw(SettingsCanvas canvas) {
        this.canvas = canvas;
    }

    public final int TITLE_YELLOW = 0xFFFFD43A;
    public final int OUTLINE_DARK = 0xFF3A0A08;
    public final int PANEL = 0xC05A0C0C;
    public final int PANEL_DARK = 0xD0380606;
    public final int TILE_TOP = 0xFFF0864A;
    public final int TILE_BOTTOM = 0xFFD9472C;
    public final int GLOW = 0xFFFFC21E;

    public String ui(String name) {
        int colon = name.indexOf(':');
        return (colon < 0 ? "minopp:" : name.substring(0, colon + 1)) + "textures/gui/ui/" + name.substring(colon + 1).toLowerCase(Locale.ROOT) + ".png";
    }

    public void roundRect(int x, int y, int right, int bottom, int r, int topColor, int bottomColor) {
        canvas.roundRect(x, y, right, bottom, r, topColor, bottomColor);
    }

    public void roundRect(int x1, int y1, int x2, int y2, int r, int color) {
        roundRect(x1, y1, x2, y2, r, color, color);
    }

    public void drawStringWithBackdrop(SettingsFont font, String text, int x, int y, int color) {
        int alpha = (int) ((color >>> 24) * .4f);
        roundRect(x - 2, y, x + font.getStringWidth(text) + 2, y + font.lineHeight(), 0, alpha << 24);
        font.drawStringWithShadow(text, x, y, color);
    }

    public void roundFrame(int x1, int y1, int x2, int y2, int r, int border, int borderColor, int top,
                           int bottom) {
        roundRect(x1, y1, x2, y2, r, borderColor);
        roundRect(x1 + border, y1 + border, x2 - border, y2 - border, Math.max(0, r - border), top, bottom);
    }

    public int lerpColor(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int aa = a >>> 24, ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255;
        int ba = b >>> 24, br = b >> 16 & 255, bg = b >> 8 & 255, bb = b & 255;
        return (int) (aa + (ba - aa) * t) << 24 | (int) (ar + (br - ar) * t) << 16
                | (int) (ag + (bg - ag) * t) << 8
                | (int) (ab + (bb - ab) * t);
    }

    public void panel(int x1, int y1, int x2, int y2) {
        roundRect(x1 + 2, y1 + 3, x2 + 2, y2 + 3, 6, 0x40000000);
        roundRect(x1, y1, x2, y2, 6, PANEL, PANEL_DARK);
    }

    public void panelHeader(SettingsFont font, int x1, int y1, int x2, String caption) {
        roundRect(x1, y1, x2, y1 + 16, 6, 0xE0200404, 0xE0300606);
        font.drawStringWithShadow(caption, x1 + 8, y1 + 4, TITLE_YELLOW);
    }

    public void outlinedText(SettingsFont font, String text, float x, float y, float scale, int color,
                             int outline) {
        canvas.push();
        canvas.translate(x, y, 0);
        canvas.scale(scale, scale, 1);
        String plain = TextFormatting.getTextWithoutFormattingCodes(text);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx != 0 || dy != 0) font.drawString(plain, dx, dy, outline);
            }
        }
        font.drawString(plain, 1, 2, outline);
        font.drawString(text, 0, 0, color);
        canvas.pop();
    }

    public void scaledCentered(SettingsFont font, String text, float cx, float y, float scale, int color) {
        canvas.push();
        canvas.translate(cx, y, 0);
        canvas.scale(scale, scale, 1);
        // getStringWidth includes the spacing pixel after the last glyph
        canvas.translate(-(font.getStringWidth(text) - 1) / 2f, 0, 0);
        font.drawStringWithShadow(text, 0, 0, color);
        canvas.pop();
    }

    public void fittedCentered(SettingsFont font, String text, float cx, float y, int maxWidth, int color) {
        int w = font.getStringWidth(text);
        float scale = w <= maxWidth ? 1f : Math.max(0.6f, maxWidth / (float) w);
        if (w * scale <= maxWidth) {
            scaledCentered(font, text, cx, y, scale, color);
        } else {
            marquee(font, text, cx - maxWidth / 2f, y, maxWidth, scale, color);
        }
    }

    public void centeredHint(SettingsFont font, String text, int centerX, int top, int maxWidth, int color) {
        if (maxWidth <= 0) return;
        int width = Math.min(maxWidth, font.getStringWidth(text));
        int backgroundAlpha = (int) ((color >>> 24) * (144f / 255));
        roundRect(
                centerX - width / 2 - 4,
                top - 2,
                centerX + width / 2 + 3,
                top + font.lineHeight() + 2,
                3,
                backgroundAlpha << 24);
        fittedCentered(font, text, centerX, top, maxWidth, color);
    }

    private final long MARQUEE_PAUSE = 1200;
    private final float MARQUEE_SPEED = 0.022f;

    public void marquee(SettingsFont font, String text, float x, float y, float maxWidth, float scale,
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
        canvas.scissor(x, y - 1, x + maxWidth, y + 9 * scale + 1);
        drawScaled(font, text, x - offset, y, scale, color);
        canvas.endScissor();
    }

    private void drawScaled(SettingsFont font, String text, float x, float y, float scale, int color) {
        canvas.push();
        canvas.translate(x, y, 0);
        canvas.scale(scale, scale, 1);
        font.drawStringWithShadow(text, 0, 0, color);
        canvas.pop();
    }

    public void image(String name, float x, float y, float w, float h) {
        texture(ui(name), x, y, w, h);
    }

    public void texture(String texture, float x, float y, float w, float h) {
        canvas.texture(texture.toString(), x, y, w, h, -1);
    }

    public void face(CardFace face, String theme, float x, float y, float w, float h) {
        face(face, theme, x, y, w, h, -1);
    }

    public void face(CardFace face, String theme, float x, float y, float w, float h, int color) {
        CardThemes.Theme selected = CardThemes.INSTANCE.get(theme);
        for (String layer : CardRenderRegistry.layers(face)) {
            ResourceLocation texture = CardThemes.INSTANCE.texture(selected, layer);
            if (texture == null) continue;
            int tint = CardRenderRegistry.layerTint(face, selected.tint(), texture.getPath());
            int mixed = color & 0xFF000000 | ((color >> 16 & 255) * (tint >> 16 & 255) / 255) << 16
                    | ((color >> 8 & 255) * (tint >> 8 & 255) / 255) << 8 | (color & 255) * (tint & 255) / 255;
            canvas.texture(texture.toString(), x, y, w, h, mixed);
        }
    }

    public void corner(CardFace face, String theme, float x, float y, float size) {
        String layer = CardRenderRegistry.symbol(face);
        int split = layer.indexOf(':');
        String corner = split < 0 ? "corner_" + layer : layer.substring(0, split + 1) + "corner_" + layer.substring(split + 1);
        var selected = CardThemes.INSTANCE.get(theme);
        ResourceLocation texture = CardThemes.INSTANCE.texture(selected, corner);
        if (texture != null) canvas.texture(texture.toString(), x, y, size, size, -1);
        else {
            texture = CardThemes.INSTANCE.texture(selected, layer);
            if (texture != null) canvas.texture(texture.toString(), x, y, size, size, CORNER_CROP, -1);
        }
    }

    public void back(String theme, boolean dark, float x, float y, float w, float h) {
        back(theme, dark, x, y, w, h, -1);
    }

    public void back(String theme, boolean dark, float x, float y, float w, float h, int color) {
        ResourceLocation texture = CardThemes.INSTANCE.texture(CardThemes.INSTANCE.get(theme), dark ? "back_dark" : "back");
        if (texture != null) canvas.texture(texture.toString(), x, y, w, h, color);
    }

    public void icon(String id, float x, float y, float size) {
        texture(iconTexture(id, size), x, y, size, size);
    }

    public String iconTexture(String id, float size) {
        int colon = id.indexOf(':');
        String name = id.substring(0, colon + 1) + "icon_" + id.substring(colon + 1);
        return ui(name + (size <= 24 ? "_s" : ""));
    }

    public void background(int width, int height, int mouseX, int mouseY) {
        canvas.backdrop(width, height, mouseX, mouseY);
    }

    private record TooltipLayout(List<String> source, List<String> wrapped, List<Boolean> titles, int width,
                                 int maxWidth, SettingsFont font, long revision) {
    }

    private TooltipLayout tooltipLayout;

    public void tooltip(SettingsFont font, List<String> lines, int mouseX, int mouseY, int screenW,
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
        canvas.push();
        canvas.translate(0, 0, 400);
        roundFrame(x - 4, y - 4, x + w + 4, y + h + 4, 4, 1, GLOW, 0xF0300808, 0xF0180404);
        for (int i = 0; i < wrapped.size(); i++) {
            font.drawStringWithShadow(wrapped.get(i), x, y + i * 10, title.get(i) ? TITLE_YELLOW : 0xFFE8E8E8);
        }
        canvas.pop();
    }

    public void scissor(int x, int y, int w, int h) {
        canvas.scissor(x, y, x + w, y + h);
    }

    public void endScissor() {
        canvas.endScissor();
    }

    public int pill(SettingsFont font, int x, int y, String key, String label, boolean hover) {
        int kw = font.getStringWidth(key) + 8;
        int w = kw + font.getStringWidth(label) + 14;
        roundFrame(x, y, x + w, y + 18, 8, 1, hover ? GLOW : 0xFF5A5A5A, hover ? 0xFF4A4A4A : 0xFF2E2E2E, 0xFF1A1A1A);
        roundFrame(x + 4, y + 3, x + 4 + kw, y + 15, 2, 1, 0xFF8A8A8A, 0xFF3A3A3A, 0xFF2A2A2A);
        font.drawString(key, x + 8, y + 5, 0xFFE0E0E0);
        font.drawStringWithShadow(label, x + kw + 9, y + 5, 0xFFFFFFFF);
        return w;
    }

    public int pillWidth(SettingsFont font, String key, String label) {
        return font.getStringWidth(key) + 8 + font.getStringWidth(label) + 14;
    }
}
