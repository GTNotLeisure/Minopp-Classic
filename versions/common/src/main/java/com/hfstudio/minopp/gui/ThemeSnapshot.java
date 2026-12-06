package com.hfstudio.minopp.gui;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.network.FriendlyByteBuf;

public record ThemeSnapshot(boolean replace, Map<UUID, String> themes) {
    public ThemeSnapshot {
        themes = Map.copyOf(themes);
    }

    public static ThemeSnapshot read(FriendlyByteBuf input) {
        boolean replace = input.readBoolean();
        int size = input.readVarInt();
        if (size < 0 || size > input.readableBytes() / 17)
            throw new IllegalArgumentException("Invalid theme snapshot size");
        Map<UUID, String> themes = new HashMap<>();
        for (int i = 0; i < size; i++) {
            UUID owner = input.readUUID();
            String theme = input.readUtf(64);
            if (ThemeSession.valid(theme)) themes.put(owner, theme);
        }
        return new ThemeSnapshot(replace, themes);
    }

    public void write(FriendlyByteBuf output) {
        output.writeBoolean(replace);
        output.writeVarInt(themes.size());
        themes.forEach((owner, theme) -> {
            output.writeUUID(owner);
            output.writeUtf(theme, 64);
        });
    }

    public static class Client {
        private Client() {
        }

        public static void apply(ThemeSnapshot snapshot) {
            SettingsThemes.INSTANCE.apply(snapshot);
        }
    }
}
