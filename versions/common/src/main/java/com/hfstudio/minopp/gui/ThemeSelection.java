package com.hfstudio.minopp.gui;

import com.hfstudio.minopp.platform.PlatformEntityData;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.hfstudio.minopp.data.GameData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public record ThemeSelection(String theme) {
    private static final String THEME = "minoppTheme", CHANGED = "minoppThemeChanged";

    public static ThemeSelection read(FriendlyByteBuf input) {
        return new ThemeSelection(input.readUtf(64));
    }

    public void write(FriendlyByteBuf output) {
        output.writeUtf(theme, 64);
    }

    public void apply(ServerPlayer player) {
        if (!ThemeSession.valid(theme)) return;
        GameData stored = new GameData(PlatformEntityData.get(player));
        long now = System.currentTimeMillis();
        if (now - stored.getLong(CHANGED) < 1000) return;
        stored.putString(THEME, theme);
        stored.putLong(CHANGED, now);
        var online = player.level().getServer().getPlayerList().getPlayers();
        Map<UUID, String> current = new HashMap<>();
        for (ServerPlayer other : online) {
            String id = new GameData(PlatformEntityData.get(other)).getString(THEME);
            if (ThemeSession.valid(id)) current.put(other.getUUID(), id);
        }
        SettingsNetwork.send(player, new ThemeSnapshot(true, current));
        ThemeSnapshot change = new ThemeSnapshot(false, Map.of(player.getUUID(), theme));
        for (ServerPlayer other : online) if (other != player) SettingsNetwork.send(other, change);
    }
}
