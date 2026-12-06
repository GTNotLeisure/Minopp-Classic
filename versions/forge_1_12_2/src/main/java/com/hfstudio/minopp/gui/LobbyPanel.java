package com.hfstudio.minopp.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.IntConsumer;
import java.util.function.BiConsumer;
import java.util.function.IntFunction;

import com.hfstudio.minopp.game.Teams;
import com.hfstudio.minopp.gui.ui.UiDraw;
import com.hfstudio.minopp.gui.ui.LobbyAction;
import com.hfstudio.minopp.gui.ui.LobbyAction.Bounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.TextFormatting;
import org.lwjgl.input.Keyboard;

public class LobbyPanel extends Gui {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final FontRenderer font = mc.fontRenderer;
    private final SettingsCanvas canvas = new PlatformSettingsCanvas();
    private final IntFunction<ItemStack> stack;
    private final BiConsumer<Integer, Integer> activate;
    private long opened = System.currentTimeMillis();
    private final List<Bounds> seats = new ArrayList<>();
    private int width, height;
    private boolean teams;

    public LobbyPanel(IntFunction<ItemStack> stack, IntConsumer activate) {
        this(stack, (slot, button) -> activate.accept(slot));
    }

    public LobbyPanel(IntFunction<ItemStack> stack, BiConsumer<Integer, Integer> activate) {
        this.stack = stack;
        this.activate = activate;
    }

    public void init() {
        opened = System.currentTimeMillis();
    }

    private boolean canChangeTeam(int seat) {
        ItemStack item = stack.apply(seat);
        if (!teams || !enabled(seat)) return false;
        UUID id = item.getTagCompound().getUniqueId("player");
        if (id.equals(mc.player.getUniqueID())) return true;
        return mc.world.playerEntities.stream().noneMatch(player -> player.getUniqueID().equals(id));
    }

    private boolean enabled(int slot) {
        NBTTagCompound tag = stack.apply(slot).getTagCompound();
        return tag != null && tag.hasKey("view");
    }

    private void press(int slot) {
        press(slot, 0);
    }

    private void press(int slot, int button) {
        if (!enabled(slot)) return;
        activate.accept(slot, button);
        mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1));
    }

    public void draw(NBTTagCompound header, int width, int height, int mx, int my) {
        this.width = width;
        this.height = height;
        teams = header.getBoolean("teams");
        TableGraphics.backdrop(width, height, mx, my);
        outlined(I18n.format("gui.minopp.seats.title"), 10, 8, 2, 0xFFFFD43A, 0xFF3A0A08);
        int count = header.getInteger("seatCount");
        String summary = I18n.format("gui.minopp.play.seat_info", header.getInteger("occupied"), count, header.getInteger("deck"));
        if (header.getBoolean("activeGame"))
            summary = TextFormatting.YELLOW + I18n.format("gui.minopp.play.game_active");
        String host = header.getString("host");
        if (!host.isEmpty()) summary += "   " + TextFormatting.GOLD + I18n.format("gui.minopp.seats.host", host);
        if (teams && !header.getBoolean("activeGame"))
            summary += "   " + PlatformText.display(header.getString("teamSummary"))
                    + (header.getString("teamProblem").isEmpty() ? "§a  \u2714" : "");
        font.drawStringWithShadow(font.trimStringToWidth(summary, width - 24), 12, 30, -1);
        int right = width - 20 - Math.min(150, width / 3), bottom = height - 50;
        TableGraphics.roundRect(12, 47, right + 2, bottom + 3, 6, 0x40000000, 0x40000000);
        TableGraphics.roundRect(10, 44, right, bottom, 6, 0xC05A0C0C, 0xD0380606);
        int cx = (10 + right) / 2, cy = (44 + bottom) / 2;
        int rx = (right - 10) / 2 - 34, ry = (bottom - 44) / 2 - 20;
        GlStateManager.pushMatrix();
        GlStateManager.translate(cx, cy, 0);
        GlStateManager.scale((int) (rx * .62) / 40f, (int) (ry * .55) / 40f, 1);
        TableGraphics.roundRect(-42, -42, 42, 42, 40, 0xFF6A3A1A, 0xFF4A2410);
        TableGraphics.roundRect(-38, -38, 38, 38, 36, 0xFF3FA046, 0xFF1F6A28);
        GlStateManager.popMatrix();
        GlStateManager.enableBlend();
        ClientModels.drawBack(CardThemes.INSTANCE.selected(), cx - 9, cy - 14, 18, 28);
        String score = header.getString("scores");
        if (header.getInteger("scoreTarget") > 0 && !score.isEmpty())
            font.drawStringWithShadow(font.trimStringToWidth(I18n.format("gui.minopp.seats.points", header.getInteger("scoreTarget"))
                    + score, right - 22), 16, 49, 0xFFFFE0A0);
        float appear = .7f + .3f * Math.min(1f, (System.currentTimeMillis() - opened) / 300f);
        seats.clear();
        for (int i = 0; i < count; i++) {
            double a = 2 * Math.PI * i / count;
            seat(i, cx + (int) (Math.sin(a) * rx * appear), cy - (int) (Math.cos(a) * ry * appear), count, mx, my);
        }
        LobbyAction hover = null;
        for (LobbyAction action : LobbyAction.values()) {
            if (action == LobbyAction.TEAMS && !teams) continue;
            Bounds b = action.bounds(width, height, teams);
            button(action, b, mx, my);
            if (b.contains(mx, my)) hover = action;
        }
        if (!header.getString("teamProblem").isEmpty() && !header.getBoolean("activeGame"))
            font.drawStringWithShadow(font.trimStringToWidth(I18n.format("gui.minopp.seats.teams_unequal"), width - 40),
                    16, height - 49, 0xFFFF8080);
        if (hover != null && hover != LobbyAction.START) {
            String id = switch (hover) {
                case RESET -> "reset";
                case TEAMS -> "teams";
                case STOP -> "stop";
                default -> hover.label.substring("gui.minopp.seats.".length());
            };
            String desc = "gui.minopp.seats.tip." + id;
            List<String> tip = new ArrayList<>();
            tip.add(I18n.format(hover.label) + TextFormatting.GRAY + "  [" + hover.key + "]");
            if (I18n.hasKey(desc)) tip.add(TextFormatting.GRAY + I18n.format(desc));
            UiDraw.tooltip(font, tip, mx, my, width, height);
        }
        if (teams && !header.getBoolean("activeGame")) for (int i = 0; i < seats.size(); i++) {
            if (!seats.get(i).contains(mx, my) || stack.apply(i).isEmpty()) continue;
            NBTTagCompound seat = stack.apply(i).getTagCompound();
            UiDraw.tooltip(font, List.of(stack.apply(i).getDisplayName() + "  "
                            + Teams.name(Math.max(0, seat.getInteger("team"))).getFormattedText(),
                    TextFormatting.GRAY + I18n.format(canChangeTeam(i) ? "gui.minopp.seats.team_hint" : "gui.minopp.seats.team_locked")), mx, my, width, height);
            break;
        }
        String label = I18n.format("gui.minopp.settings.back");
        int pillWidth = UiDraw.pillWidth(font, "Esc", label);
        UiDraw.pill(font, width - 8 - pillWidth, height - 26, "Esc", label, false);
    }

    private void seat(int i, int cx, int cy, int count, int mx, int my) {
        ItemStack item = stack.apply(i);
        String name = item.isEmpty() ? "" : item.getDisplayName();
        int w = Math.max(34, Math.min(count > 10 ? 52 : 70, font.getStringWidth(name) + 22));
        int x = cx - w / 2, y = cy - 8;
        Bounds b = new Bounds(x, y, w, 16);
        seats.add(b);
        if (item.isEmpty()) {
            TableGraphics.roundRect(x, y, x + w, y + 16, 6, 0x50000000, 0x50000000);
            UiDraw.scaledCentered(font, Integer.toString(i + 1), cx, y + 4, 1, 0xFF888888);
            return;
        }
        NBTTagCompound tag = item.getTagCompound();
        UUID id = tag.getUniqueId("player");
        int team = tag.getInteger("team");
        int top = teams && team >= 0 ? 0xFF000000 | Teams.rgb(team) : 0xFF3A6AD0;
        int bottom = teams && team >= 0 ? 0xFF000000 | UiDraw.lerpColor(top, 0xFF000000, .45f) : 0xFF1A3A90;
        frame(x, y, w, 16, 6, 1, tag.getBoolean("current") || canChangeTeam(i) && b.contains(mx, my) ? 0xFFFFC21E : id.equals(mc.player.getUniqueID()) ? -1 : 0xFF2A2A2A, top, bottom);
        canvas.head(id, x + 3, y + 3, 10);
        UiDraw.marquee(font, name, x + 16, y + 4, w - 18, 1, -1);
        if (tag.getBoolean("activeGame")) {
            String cards = tag.getString("cards");
            int textWidth = font.getStringWidth(cards);
            int badgeWidth = Math.max(12, textWidth + 6), badgeLeft = x + w + 2 - badgeWidth / 2;
            TableGraphics.roundRect(badgeLeft, y + 8, badgeLeft + badgeWidth, y + 19, 3, -1, -1);
            font.drawString(cards, x + w + 2 - textWidth / 2, y + 10, 0xFF202020);
        }
    }

    private void button(LobbyAction a, Bounds b, int mx, int my) {
        boolean on = enabled(a.slot) || a == LobbyAction.ADD && enabled(LobbyAction.REMOVE_BOT_SLOT);
        boolean hover = on && b.contains(mx, my);
        frame(b.x(), b.y(), b.width(), b.height(), b.height() / 2, 2, hover ? 0xFFFFC21E : on ? 0xFF5A5A5A : 0xFF3A3A3A,
                on ? hover ? 0xFF4A4A4A : 0xFF2E2E2E : 0xFF242424, 0xFF141414);
        boolean key = a != LobbyAction.ADD && a != LobbyAction.FILL && a != LobbyAction.CLEAR;
        int kw = key ? font.getStringWidth(a.key) + 8 : 0;
        int mid = b.y() + b.height() / 2;
        if (key) {
            frame(b.x() + 6, mid - 7, kw, 14, 2, 1, 0xFF8A8A8A, 0xFF3A3A3A, 0xFF2A2A2A);
            font.drawString(a.key, b.x() + 10, mid - 3, 0xFFE0E0E0);
        }
        String label = I18n.format(a.label);
        int color = on ? -1 : 0xFF777777;
        if (a == LobbyAction.START) outlined(label, b.x() + 14 + kw, mid - 6, 1.5f, color, 0xFF000000);
        else {
            int room = b.width() - kw - (key ? 16 : 8);
            int left = key ? b.x() + 12 + kw : b.x() + (font.getStringWidth(label) <= room ? (b.width() - font.getStringWidth(label)) / 2 : 4);
            UiDraw.marquee(font, label, left, mid - 4, room, 1, color);
        }
    }

    private void outlined(String text, int x, int y, float scale, int color, int border) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(scale, scale, 1);
        String plain = TextFormatting.getTextWithoutFormattingCodes(text);
        for (int dx = -1; dx <= 1; dx++)
            for (int dy = -1; dy <= 1; dy++) {
                if (dx != 0 || dy != 0) font.drawString(plain, dx, dy, border);
            }
        font.drawString(plain, 1, 2, border);
        font.drawString(text, 0, 0, color);
        GlStateManager.popMatrix();
    }

    private void frame(int x, int y, int w, int h, int r, int line, int border, int top, int bottom) {
        TableGraphics.roundRect(x, y, x + w, y + h, r, border, border);
        TableGraphics.roundRect(x + line, y + line, x + w - line, y + h - line, Math.max(0, r - line), top, bottom);
    }

    public void click(int x, int y, int button) {
        for (LobbyAction a : LobbyAction.values()) {
            if (a == LobbyAction.TEAMS && !teams || !enabled(a.slot)
                    || !a.bounds(width, height, teams).contains(x, y)) continue;
            if (button == 0) {
                press(a.slot);
                return;
            }
            if (button == 1 && a == LobbyAction.ADD) {
                press(LobbyAction.REMOVE_BOT_SLOT);
                return;
            }
        }
        if (button == 0 || button == 1)
            for (int i = 0; i < seats.size(); i++)
                if (seats.get(i).contains(x, y) && !stack.apply(i).isEmpty()) {
                    if (canChangeTeam(i)) press(i, button);
                    return;
                }
    }

    public void key(int key, boolean shift) {
        for (LobbyAction a : LobbyAction.values()) {
            if (Keyboard.getKeyIndex(a.key) == key)
                press(a == LobbyAction.ADD && shift ? LobbyAction.REMOVE_BOT_SLOT : a.slot);
        }
    }
}
