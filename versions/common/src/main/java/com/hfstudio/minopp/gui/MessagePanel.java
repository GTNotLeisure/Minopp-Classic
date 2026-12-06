package com.hfstudio.minopp.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.hfstudio.minopp.gui.ui.SettingsDraw;
import com.hfstudio.minopp.gui.ui.SmoothScroll;
import net.minecraft.client.resources.language.I18n;

public class MessagePanel {
    private final SettingsCanvas canvas;
    private final SettingsDraw ui;
    private final SettingsFont font;
    private final SmoothScroll scroll = new SmoothScroll();
    private final List<Line> lines = new ArrayList<>();
    private long revision = -1, resources = -1;
    private NoticeTimeline shownTimeline;
    private int wrapWidth, lineHeight;
    private boolean visible;
    private String emptyText;
    private boolean followLatest = true;
    private int x, y, width, height;

    private record Line(long sequence, String text, int color) {
    }

    public MessagePanel(SettingsCanvas canvas) {
        this.canvas = canvas;
        ui = new SettingsDraw(canvas);
        font = new SettingsFont(canvas);
    }

    public void update(NoticeTimeline timeline, int width) {
        String translatedEmpty = I18n.get("gui.minopp.hand.messages_empty");
        long nextResources = font.resourceRevision();
        int nextLineHeight = font.lineHeight() + 2;
        if (shownTimeline == timeline && revision == timeline.revision() && wrapWidth == width && resources == nextResources
                && lineHeight == nextLineHeight && Objects.equals(emptyText, translatedEmpty)) return;
        long sequence = -1;
        int part = 0;
        float withinLine = lineHeight == 0 ? 0 : scroll.offset() % lineHeight;
        if (!lines.isEmpty()) {
            int anchor = Math.min(lines.size() - 1, (int) (scroll.offset() / lineHeight));
            sequence = lines.get(anchor).sequence();
            while (anchor > 0 && lines.get(anchor - 1).sequence() == sequence) {
                anchor--;
                part++;
            }
        }
        lines.clear();
        for (NoticeTimeline.Event entry : timeline.history()) {
            int color = switch (entry.type()) {
                case "FAIL" -> 0xFFFF7070;
                case "MESSAGE_ALL" -> 0xFFFFD070;
                default -> 0xFFE8E8E8;
            };
            for (String paragraph : PlatformText.display(entry.text()).split("\n", -1))
                for (String text : font.listFormattedStringToWidth(paragraph, width - 10))
                    lines.add(new Line(entry.sequence(), text, color));
        }
        shownTimeline = timeline;
        revision = timeline.revision();
        resources = nextResources;
        wrapWidth = width;
        emptyText = translatedEmpty;
        lineHeight = nextLineHeight;
        scroll.setBounds(lines.size() * lineHeight, height);
        if (followLatest) scroll.jumpTo(scroll.max());
        else {
            int anchor = 0;
            for (int i = 0; i < lines.size(); i++) {
                if (lines.get(i).sequence() != sequence) continue;
                anchor = i;
                while (part > 0 && anchor + 1 < lines.size() && lines.get(anchor + 1).sequence() == sequence) {
                    anchor++;
                    part--;
                }
                break;
            }
            scroll.jumpTo(anchor * lineHeight + withinLine);
        }
    }

    public void draw(int left, int top, int width, int height, int mouseX, int mouseY) {
        draw(left, top, width, height, mouseX, mouseY, 0);
    }

    public void draw(int left, int top, int width, int height, int mouseX, int mouseY, int titleOffset) {
        if (layout(left, top, width, height, titleOffset)) drawContents(mouseX, mouseY);
    }

    public void draw(NoticeTimeline timeline, int left, int top, int width, int height, int mouseX, int mouseY, int titleOffset) {
        if (!layout(left, top, width, height, titleOffset)) return;
        update(timeline, width);
        drawContents(mouseX, mouseY);
    }

    private boolean layout(int left, int top, int width, int height, int titleOffset) {
        visible = width > 12 && height > 36;
        if (!visible) return false;
        int titleY = top + titleOffset;
        this.x = left;
        this.y = titleY + font.lineHeight() + 5;
        this.width = width;
        this.height = Math.max(1, top + height - y);
        return true;
    }

    private void drawContents(int mouseX, int mouseY) {
        int titleY = y - font.lineHeight() - 5;
        scroll.setBounds(lines.size() * lineHeight, this.height);
        if (followLatest) scroll.scrollTo(scroll.max());
        float offset = scroll.update();
        ui.fittedCentered(font, I18n.get("gui.minopp.hand.messages"), x + width / 2, titleY, width, 0xFFFFD070);
        ui.roundRect(x - 2, y - 2, x + width + 2, y + this.height + 2, 0, 0x48000000);
        canvas.scissor(x - 2, y, x + width + 2, y + this.height);
        if (lines.isEmpty()) {
            int textY = y;
            for (String text : font.listFormattedStringToWidth(emptyText, width - 10)) {
                ui.drawStringWithBackdrop(font, text, x, textY, 0xFFAAAAAA);
                textY += lineHeight;
            }
        } else {
            int first = Math.max(0, (int) (offset / lineHeight));
            int last = Math.min(lines.size(), (int) Math.ceil((offset + this.height) / lineHeight));
            for (int i = first; i < last; i++) {
                Line line = lines.get(i);
                ui.drawStringWithBackdrop(font, line.text(), x, y + Math.round(i * lineHeight - offset), line.color());
            }
        }
        canvas.endScissor();
        scroll.drawBar(ui, x + width - 4, y, this.height, contains(mouseX, mouseY));
    }

    public boolean contains(int mouseX, int mouseY) {
        return visible && mouseX >= x - 2 && mouseX < x + width + 2 && mouseY >= y && mouseY < y + height;
    }

    public boolean scroll(int mouseX, int mouseY, int direction) {
        if (!contains(mouseX, mouseY)) return false;
        scroll.scrollBy(direction * lineHeight * 3f);
        followLatest = scroll.target() >= scroll.max() - 1;
        return true;
    }

    public boolean press(int mouseX, int mouseY, int button) {
        if (!contains(mouseX, mouseY)) return false;
        if (button == 0 && scroll.mousePressed(mouseX, mouseY, x + width - 4, y, height)) {
            followLatest = scroll.target() >= scroll.max() - 1;
        }
        return true;
    }

    public void drag(int mouseY) {
        if (!scroll.isDragging()) return;
        scroll.mouseDragged(mouseY, y, height);
        followLatest = scroll.target() >= scroll.max() - 1;
    }

    public void release() {
        scroll.mouseReleased();
    }
}
