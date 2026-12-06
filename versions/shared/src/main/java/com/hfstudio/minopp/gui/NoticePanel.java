package com.hfstudio.minopp.gui;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import com.hfstudio.minopp.gui.NoticeTimeline.Notice;
import com.hfstudio.minopp.gui.ui.SettingsDraw;

public class NoticePanel {
    private final SettingsFont font;
    private final SettingsDraw ui;
    private final Map<Notice, List<String>> wrappedMessages = new WeakHashMap<>();
    private int messageWidth;
    private long resourceRevision;

    public NoticePanel(SettingsCanvas canvas) {
        font = new SettingsFont(canvas);
        ui = new SettingsDraw(canvas);
    }

    public void draw(NoticeTimeline timeline, int x, int y, int width, int bottom) {
        long resources = font.resourceRevision();
        if (messageWidth != width || resourceRevision != resources) {
            wrappedMessages.clear();
            messageWidth = width;
            resourceRevision = resources;
        }
        long now = System.currentTimeMillis();
        int lineHeight = font.lineHeight();
        List<Notice> notices = timeline.entries();
        for (int i = notices.size() - 1; i >= 0; i--) {
            if (y + lineHeight > bottom) return;
            Notice notice = notices.get(i);
            int alpha = Math.max(5, Math.min(255, (int) (255 * (notice.until() - now) / 1000)));
            int color = alpha << 24 | (notice.type().equals("STATE") ? 0xAAAAAA : 0xFF0000);
            for (String line : wrappedMessages.computeIfAbsent(notice,
                    value -> font.listFormattedStringToWidth(PlatformText.display(value.text()), width))) {
                if (y + lineHeight > bottom) return;
                ui.drawStringWithBackdrop(font, line, x, y, color);
                y += lineHeight;
            }
        }
    }
}
