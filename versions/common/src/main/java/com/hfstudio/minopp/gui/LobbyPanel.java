package com.hfstudio.minopp.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.IntConsumer;
import java.util.function.BiConsumer;
import java.util.function.IntFunction;

import com.hfstudio.minopp.game.Teams;
import com.hfstudio.minopp.gui.ui.LobbyAction;
import com.hfstudio.minopp.gui.ui.LobbyAction.Bounds;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.InputConstants;
import com.hfstudio.minopp.gui.ui.SettingsDraw;
import com.hfstudio.minopp.data.GameData;
import com.hfstudio.minopp.data.StackData;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.locale.Language;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.ChatFormatting;

public class LobbyPanel {
    private final Minecraft mc = Minecraft.getInstance();
    private final SettingsFont font;
    private final SettingsCanvas canvas;
    private final SettingsDraw ui;
    private final Runnable back;
    private final IntFunction<ItemStack> stack;
    private final BiConsumer<Integer, Integer> activate;
    private long opened = System.currentTimeMillis();
    private final List<Bounds> seats = new ArrayList<>();
    private int width, height;
    private boolean teams;

    public LobbyPanel(SettingsCanvas canvas, IntFunction<ItemStack> stack, IntConsumer activate, Runnable back) {
        this(canvas, stack, (slot, button) -> activate.accept(slot), back);
    }

    public LobbyPanel(SettingsCanvas canvas, IntFunction<ItemStack> stack, BiConsumer<Integer, Integer> activate, Runnable back) {
        this.canvas = canvas;
        this.ui = new SettingsDraw(canvas);
        this.font = new SettingsFont(canvas);
        this.back = back;
        this.stack = stack;
        this.activate = activate;
    }

    public void init() {
        opened = System.currentTimeMillis();
    }

    private boolean canChangeTeam(int seat) {
        ItemStack item = stack.apply(seat);
        if (!teams || !enabled(seat)) return false;
        GameData data = new GameData((CompoundTag) StackData.get(item, "seat"));
        UUID id = UUID.fromString(data.getString("player"));
        if (id.equals(mc.player.getUUID())) return true;
        return mc.level.players().stream().noneMatch(player -> player.getUUID().equals(id));
    }

    private boolean enabled(int slot) {
        return StackData.get(stack.apply(slot), "view") != null;
    }

    private void press(int slot) {
        press(slot, 0);
    }

    private void press(int slot, int button) {
        if (!enabled(slot)) return;
        activate.accept(slot, button);
        canvas.sound("minecraft:ui.button.click", 1, .25f);
    }

    public void draw(GameData header, int width, int height, int mx, int my) {
        this.width = width;
        this.height = height;
        teams = header.getBoolean("teams");
        canvas.backdrop(width, height, mx, my);
        outlined(I18n.get("gui.minopp.seats.title"), 10, 8, 2, 0xFFFFD43A, 0xFF3A0A08);
        int count = header.getInt("seatCount");
        String summary = I18n.get("gui.minopp.play.seat_info", header.getInt("occupied"), count, header.getInt("deck"));
        if (header.getBoolean("activeGame")) summary = ChatFormatting.YELLOW + I18n.get("gui.minopp.play.game_active");
        String host = header.getString("host");
        if (!host.isEmpty()) summary += "   " + ChatFormatting.GOLD + I18n.get("gui.minopp.seats.host", host);
        if (teams && !header.getBoolean("activeGame"))
            summary += "   " + PlatformText.display(header.getString("teamSummary"))
                    + (header.getString("teamProblem").isEmpty() ? "§a  \u2714" : "");
        font.drawStringWithShadow(font.trimStringToWidth(summary, width - 24), 12, 30, -1);
        int right = width - 20 - Math.min(150, width / 3), bottom = height - 50;
        canvas.roundRect(12, 47, right + 2, bottom + 3, 6, 0x40000000, 0x40000000);
        canvas.roundRect(10, 44, right, bottom, 6, 0xC05A0C0C, 0xD0380606);
        int cx = (10 + right) / 2, cy = (44 + bottom) / 2;
        int rx = (right - 10) / 2 - 34, ry = (bottom - 44) / 2 - 20;
        canvas.push();
        canvas.translate(cx, cy, 0);
        canvas.scale((int) (rx * .62) / 40f, (int) (ry * .55) / 40f, 1);
        canvas.roundRect(-42, -42, 42, 42, 40, 0xFF6A3A1A, 0xFF4A2410);
        canvas.roundRect(-38, -38, 38, 38, 36, 0xFF3FA046, 0xFF1F6A28);
        canvas.pop();
        ui.back(SettingsThemes.INSTANCE.selected().id(), false, cx - 9, cy - 14, 18, 28);
        String score = header.getString("scores");
        if (header.getInt("scoreTarget") > 0 && !score.isEmpty())
            font.drawStringWithShadow(font.trimStringToWidth(I18n.get("gui.minopp.seats.points", header.getInt("scoreTarget"))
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
        String problem = header.getString("teamProblem");
        if (!problem.isEmpty() && !header.getBoolean("activeGame"))
            font.drawStringWithShadow(font.trimStringToWidth(I18n.get("gui.minopp.seats.teams_unequal"), width - 40),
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
            tip.add(I18n.get(hover.label) + ChatFormatting.GRAY + "  [" + hover.key + "]");
            if (Language.getInstance().has(desc)) tip.add(ChatFormatting.GRAY + I18n.get(desc));
            ui.tooltip(font, tip, mx, my, width, height);
        }
        if (teams && !header.getBoolean("activeGame")) for (int i = 0; i < seats.size(); i++) {
            if (!seats.get(i).contains(mx, my) || stack.apply(i).isEmpty()) continue;
            GameData seat = new GameData((CompoundTag) StackData.get(stack.apply(i), "seat"));
            ui.tooltip(font, List.of(stack.apply(i).getHoverName().getString() + "  "
                                    + PlatformText.formatted(Teams.name(Math.max(0, seat.getInt("team")))),
                            ChatFormatting.GRAY + I18n.get(canChangeTeam(i) ? "gui.minopp.seats.team_hint" : "gui.minopp.seats.team_locked")),
                    mx, my, width, height);
            break;
        }
        String label = I18n.get("gui.minopp.settings.back");
        int pillWidth = ui.pillWidth(font, "Esc", label);
        ui.pill(font, width - 8 - pillWidth, height - 26, "Esc", label, false);
    }

    private void seat(int i, int cx, int cy, int count, int mx, int my) {
        ItemStack item = stack.apply(i);
        String name = item.isEmpty() ? "" : item.getHoverName().getString();
        int w = Math.max(34, Math.min(count > 10 ? 52 : 70, font.getStringWidth(name) + 22));
        int x = cx - w / 2, y = cy - 8;
        Bounds b = new Bounds(x, y, w, 16);
        seats.add(b);
        if (item.isEmpty()) {
            canvas.roundRect(x, y, x + w, y + 16, 6, 0x50000000, 0x50000000);
            ui.scaledCentered(font, Integer.toString(i + 1), cx, y + 4, 1, 0xFF888888);
            return;
        }
        GameData tag = new GameData((CompoundTag) StackData.get(item, "seat"));
        UUID id = UUID.fromString(tag.getString("player"));
        int team = tag.getInt("team");
        int top = teams && team >= 0 ? 0xFF000000 | Teams.rgb(team) : 0xFF3A6AD0;
        int bottom = teams && team >= 0 ? 0xFF000000 | ui.lerpColor(top, 0xFF000000, .45f) : 0xFF1A3A90;
        frame(x, y, w, 16, 6, 1, tag.getBoolean("current") || canChangeTeam(i) && b.contains(mx, my) ? 0xFFFFC21E : id.equals(mc.player.getUUID()) ? -1 : 0xFF2A2A2A, top, bottom);
        canvas.head(id, x + 3, y + 3, 10);
        ui.marquee(font, name, x + 16, y + 4, w - 18, 1, -1);
        if (tag.getBoolean("activeGame")) {
            String cards = tag.getString("cards");
            int textWidth = font.getStringWidth(cards);
            int badgeWidth = Math.max(12, textWidth + 6), badgeLeft = x + w + 2 - badgeWidth / 2;
            canvas.roundRect(badgeLeft, y + 8, badgeLeft + badgeWidth, y + 19, 3, -1, -1);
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
        String label = I18n.get(a.label);
        int color = on ? -1 : 0xFF777777;
        if (a == LobbyAction.START) outlined(label, b.x() + 14 + kw, mid - 6, 1.5f, color, 0xFF000000);
        else {
            int room = b.width() - kw - (key ? 16 : 8);
            int left = key ? b.x() + 12 + kw : b.x() + (font.getStringWidth(label) <= room ? (b.width() - font.getStringWidth(label)) / 2 : 4);
            ui.marquee(font, label, left, mid - 4, room, 1, color);
        }
    }

    private void outlined(String text, int x, int y, float scale, int color, int border) {
        canvas.push();
        canvas.translate(x, y, 0);
        canvas.scale(scale, scale, 1);
        String plain = ChatFormatting.stripFormatting(text);
        for (int dx = -1; dx <= 1; dx++)
            for (int dy = -1; dy <= 1; dy++) {
                if (dx != 0 || dy != 0) font.drawString(plain, dx, dy, border);
            }
        font.drawString(plain, 1, 2, border);
        font.drawString(text, 0, 0, color);
        canvas.pop();
    }

    private void frame(int x, int y, int w, int h, int r, int line, int border, int top, int bottom) {
        canvas.roundRect(x, y, x + w, y + h, r, border, border);
        canvas.roundRect(x + line, y + line, x + w - line, y + h - line, Math.max(0, r - line), top, bottom);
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
        LobbyAction action = switch (key) {
            case InputConstants.KEY_Z -> LobbyAction.SETTINGS;
            case InputConstants.KEY_C -> LobbyAction.STYLE;
            case InputConstants.KEY_V -> LobbyAction.DESIGNS;
            case InputConstants.KEY_R -> LobbyAction.RESET;
            case InputConstants.KEY_L -> LobbyAction.LEAVE;
            case InputConstants.KEY_S -> LobbyAction.STOP;
            case InputConstants.KEY_T -> LobbyAction.TEAMS;
            case InputConstants.KEY_B -> LobbyAction.ADD;
            case InputConstants.KEY_F -> LobbyAction.FILL;
            case InputConstants.KEY_K -> LobbyAction.CLEAR;
            case InputConstants.KEY_X -> LobbyAction.START;
            default -> null;
        };
        if (action != null) press(action == LobbyAction.ADD && shift ? LobbyAction.REMOVE_BOT_SLOT : action.slot);
        else if (key == InputConstants.KEY_ESCAPE) back.run();
    }
}
