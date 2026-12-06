package com.hfstudio.minopp.gui;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.Objects;
import java.util.UUID;

import com.hfstudio.minopp.Mino;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.hfstudio.minopp.config.MinoConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import org.apache.logging.log4j.LogManager;

public class CardThemes implements IResourceManagerReloadListener {
    public record Theme(String id, String name, String fallback, boolean tint) {
        public Theme {
            Objects.requireNonNull(name, "name");
            if (!ThemeSession.valid(id) || fallback != null && !ThemeSession.valid(fallback))
                throw new IllegalArgumentException("Invalid theme id or fallback: " + id);
        }
    }

    public static final CardThemes INSTANCE = new CardThemes();
    private final Map<String, Theme> themes = new LinkedHashMap<>();
    private final Map<String, Map<String, ResourceLocation>> textures = new HashMap<>();
    private long revision;
    private final Map<String, Theme> registered = new LinkedHashMap<>();
    private final ThemeSession session = new ThemeSession();

    private CardThemes() {
        themes.put("classic", new Theme("classic", "Classic", null, false));
    }

    @Override
    public void onResourceManagerReload(IResourceManager resources) {
        revision++;
        themes.clear();
        textures.clear();
        themes.put("classic", new Theme("classic", "Classic", null, false));
        themes.putAll(registered);
        var domains = new ArrayList<>(resources.getResourceDomains());
        domains.sort(String::compareTo);
        domains.remove("minopp");
        domains.add(0, "minopp");
        for (String domain : domains) {
            try {
                for (IResource resource : resources.getAllResources(new ResourceLocation(domain, "themes.json"))) {
                    try (resource; var reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
                        for (JsonElement element : new JsonParser().parse(reader).getAsJsonObject().getAsJsonArray("themes")) {
                            var json = element.getAsJsonObject();
                            String id = json.get("id").getAsString();
                            if (!domain.equals("minopp") && id.indexOf(':') < 0) id = domain + ":" + id;
                            themes.put(id, new Theme(id, json.has("name") ? json.get("name").getAsString() : id,
                                    json.has("fallback") ? json.get("fallback").getAsString() : "classic",
                                    json.has("tint") && json.get("tint").getAsBoolean()));
                        }
                    } catch (RuntimeException e) {
                        LogManager.getLogger("minopp").warn("Invalid theme metadata in {}", domain, e);
                    }
                }
            } catch (IOException ignored) { /* Resource domains may omit themes.json. */ }
        }
    }

    public void registerTheme(Theme theme) {
        Objects.requireNonNull(theme, "theme");
        if (themes.containsKey(theme.id())) throw new IllegalArgumentException("Duplicate theme id: " + theme.id());
        registered.put(theme.id(), theme);
        themes.put(theme.id(), theme);
        textures.clear();
        revision++;
    }

    public void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        session.tick(mc.getConnection() == null ? null : mc.player, mc.player == null ? null : mc.player.getUniqueID(), selected().id(), theme -> Mino.NETWORK.sendToServer(new ThemeSelection(theme)));
    }

    public void apply(ThemeSnapshot snapshot) {
        session.apply(snapshot.replace(), snapshot.themes());
    }

    public String themeFor(UUID owner) {
        Minecraft mc = Minecraft.getMinecraft();
        String selected = selected().id();
        String id = session.theme(owner, mc.player == null ? null : mc.player.getUniqueID(),
                MinoConfig.display.showOthersThemes, selected);
        return themes.containsKey(id) ? id : selected;
    }

    public long resourceRevision() {
        return revision;
    }

    public Theme get(String id) {
        return themes.getOrDefault(id, selected());
    }

    public Collection<Theme> all() {
        return new ArrayList<>(themes.values());
    }

    public Theme selected() {
        return themes.getOrDefault(MinoConfig.display.cardTheme, themes.get("classic"));
    }

    public void select(Theme theme) {
        MinoConfig.display.cardTheme = theme.id();
        ConfigManager.sync("minopp", Config.Type.INSTANCE);
    }

    public ResourceLocation texture(Theme theme, String layer) {
        theme = themes.getOrDefault(theme.id(), themes.get("classic"));
        var cache = textures.computeIfAbsent(theme.id(), key -> new HashMap<>());
        if (cache.containsKey(layer)) return cache.get(layer);
        Set<String> visited = new HashSet<>();
        ResourceLocation texture = null;
        String current = theme.id();
        while (current != null && visited.add(current)) {
            var id = new ResourceLocation(current.contains(":") ? current : "minopp:" + current);
            var art = new ResourceLocation(layer.contains(":") ? layer : id.getNamespace() + ":" + layer);
            var location = new ResourceLocation(art.getNamespace(), "textures/cards/" + id.getPath() + "/" + art.getPath() + ".png");
            try (IResource resource = Minecraft.getMinecraft().getResourceManager().getResource(location)) {
                texture = location;
                break;
            } catch (IOException missing) {
                Theme info = themes.get(current);
                current = info == null ? current.equals("classic") ? null : "classic" : info.fallback();
            }
        }
        if (texture == null && !visited.contains("classic")) texture = texture(themes.get("classic"), layer);
        cache.put(layer, texture);
        return texture;
    }
}
