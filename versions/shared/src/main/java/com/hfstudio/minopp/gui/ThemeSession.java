package com.hfstudio.minopp.gui;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.regex.Pattern;

public class ThemeSession {
    private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+(?::[a-z0-9_./-]+)?");
    private final Map<UUID, String> players = new HashMap<>();
    private Object connection;
    private UUID local;
    private String sent;
    private long nextSend;

    public static boolean valid(String theme) {
        return theme != null && theme.length() <= 64 && ID.matcher(theme).matches();
    }

    public void tick(Object connection, UUID local, String selected, Consumer<String> send) {
        if (this.connection != connection) {
            this.connection = connection;
            players.clear();
            sent = null;
            nextSend = 0;
        }
        this.local = local;
        long now = System.currentTimeMillis();
        if (connection == null || selected.equals(sent) || now < nextSend) return;
        send.accept(selected);
        nextSend = now + 1100;
    }

    public void apply(boolean replace, Map<UUID, String> themes) {
        if (replace) players.clear();
        players.putAll(themes);
        if (local != null && themes.containsKey(local)) sent = themes.get(local);
    }

    public String theme(UUID owner, UUID local, boolean showOthers, String selected) {
        return owner == null || owner.equals(local) || !showOthers ? selected : players.getOrDefault(owner, selected);
    }
}
