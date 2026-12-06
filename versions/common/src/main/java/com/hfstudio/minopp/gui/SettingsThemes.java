package com.hfstudio.minopp.gui;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Objects;
import java.util.UUID;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.hfstudio.minopp.render.DisplayConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import org.apache.logging.log4j.LogManager;

public class SettingsThemes implements ResourceManagerReloadListener {
    public record Theme(String id, String name, String fallback, boolean tint) {
        public Theme {
            Objects.requireNonNull(name, "name");
            if (!ThemeSession.valid(id) || fallback != null && !ThemeSession.valid(fallback))
                throw new IllegalArgumentException("Invalid theme id or fallback: " + id);
        }
    }

    public static final SettingsThemes INSTANCE = new SettingsThemes();
    private final Map<String, Theme> themes = new LinkedHashMap<>();
    private final Map<String, Map<String, String>> textures = new HashMap<>();
    private ResourceManager resources;
    private final Map<String, Theme> registered = new LinkedHashMap<>();
    private final ThemeSession session = new ThemeSession();
    private long revision;

    private SettingsThemes() {
        themes.put("classic", new Theme("classic", "Classic", null, false));
    }

    private void refresh() {
        if (resources == null) {
            ResourceManager next = Minecraft.getInstance().getResourceManager();
            if (next != null) onResourceManagerReload(next);
        }
    }

    @Override
    public void onResourceManagerReload(ResourceManager next) {
        resources = next;
        revision++;
        themes.clear();
        textures.clear();
        themes.put("classic", new Theme("classic", "Classic", null, false));
        themes.putAll(registered);
        var domains = new ArrayList<>(resources.getNamespaces());
        domains.sort(String::compareTo);
        domains.remove("minopp");
        domains.add(0, "minopp");
        for (String domain : domains) {
            for (var resource : resources.getResourceStack(SettingsResources.id(domain + ":themes.json"))) {
                try (var reader = new InputStreamReader(resource.open(), StandardCharsets.UTF_8)) {
                    for (JsonElement element : JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("themes")) {
                        var json = element.getAsJsonObject();
                        String id = json.get("id").getAsString();
                        if (!domain.equals("minopp") && id.indexOf(':') < 0) id = domain + ":" + id;
                        themes.put(id, new Theme(id, json.has("name") ? json.get("name").getAsString() : id,
                                json.has("fallback") ? json.get("fallback").getAsString() : "classic",
                                json.has("tint") && json.get("tint").getAsBoolean()));
                    }
                } catch (IOException | RuntimeException e) {
                    LogManager.getLogger("minopp").warn("Invalid theme metadata in {}", domain, e);
                }
            }
        }
    }

    public void registerTheme(Theme theme) {
        Objects.requireNonNull(theme, "theme");
        refresh();
        if (themes.containsKey(theme.id())) throw new IllegalArgumentException("Duplicate theme id: " + theme.id());
        registered.put(theme.id(), theme);
        themes.put(theme.id(), theme);
        textures.clear();
        revision++;
    }

    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        session.tick(mc.getConnection() == null ? null : mc.player, mc.player == null ? null : mc.player.getUUID(), selected().id(), theme -> SettingsNetwork.send(new ThemeSelection(theme)));
    }

    public void apply(ThemeSnapshot snapshot) {
        session.apply(snapshot.replace(), snapshot.themes());
    }

    public String themeFor(UUID owner) {
        Minecraft mc = Minecraft.getInstance();
        String selected = selected().id();
        String id = session.theme(owner, mc.player == null ? null : mc.player.getUUID(),
                DisplayConfig.FILE.instance().showOthersThemes, selected);
        return themes.containsKey(id) ? id : selected;
    }

    public long resourceRevision() {
        refresh();
        return revision;
    }

    public Collection<Theme> all() {
        refresh();
        return new ArrayList<>(themes.values());
    }

    public Theme selected() {
        refresh();
        DisplayConfig config = DisplayConfig.FILE.instance();
        String id = config.themeId.isEmpty() ? config.cardTheme.name().toLowerCase(Locale.ROOT) : config.themeId;
        return themes.getOrDefault(id, themes.get("classic"));
    }

    public Theme get(String id) {
        refresh();
        return themes.getOrDefault(id, themes.get("classic"));
    }

    public void select(Theme theme) {
        DisplayConfig config = DisplayConfig.FILE.instance();
        config.themeId = theme.id();
        for (DisplayConfig.Theme builtin : DisplayConfig.Theme.values())
            if (builtin.name().equalsIgnoreCase(theme.id())) config.cardTheme = builtin;
        DisplayConfig.FILE.save();
    }

    public String texture(Theme theme, String layer) {
        refresh();
        theme = themes.getOrDefault(theme.id(), themes.get("classic"));
        Map<String, String> cache = textures.computeIfAbsent(theme.id(), key -> new HashMap<>());
        if (cache.containsKey(layer)) return cache.get(layer);
        Set<String> visited = new HashSet<>();
        String texture = null;
        String current = theme.id();
        while (current != null && visited.add(current)) {
            int colon = current.indexOf(':');
            String domain = colon < 0 ? "minopp" : current.substring(0, colon);
            String path = current.substring(colon + 1);
            int split = layer.indexOf(':');
            String location = (split < 0 ? domain : layer.substring(0, split)) + ":textures/cards/" + path + "/" + layer.substring(split + 1) + ".png";
            if (resources.getResource(SettingsResources.id(location)).isPresent()) {
                texture = location;
                break;
            }
            Theme info = themes.get(current);
            current = info == null ? current.equals("classic") ? null : "classic" : info.fallback();
        }
        if (texture == null && !visited.contains("classic")) texture = texture(themes.get("classic"), layer);
        cache.put(layer, texture);
        return texture;
    }
}
