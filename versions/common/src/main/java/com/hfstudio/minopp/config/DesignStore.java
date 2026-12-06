package com.hfstudio.minopp.config;

import java.util.Map;

import dev.isxander.yacl3.config.v2.api.ConfigClassHandler;
import dev.isxander.yacl3.config.v2.api.SerialEntry;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.hfstudio.minopp.game.TableConfig;
import org.apache.logging.log4j.LogManager;


public class DesignStore {

    public static final int SLOTS = 8;

    public static class Design {

        public String name;
        public final TableConfig config;

        public Design(String name, TableConfig config) {
            this.name = name;
            this.config = config;
        }
    }

    private static final Design[] designs = new Design[SLOTS];
    private static boolean loaded = false;

    public DesignStore() {
    }

    public static final ConfigClassHandler<DesignStore> FILE = PlatformConfig.handler("designs", DesignStore.class);
    @SerialEntry
    public JsonArray saved = new JsonArray();

    public static Design get(int slot) {
        ensureLoaded();
        return slot >= 0 && slot < SLOTS ? designs[slot] : null;
    }

    public static void put(int slot, Design design) {
        ensureLoaded();
        designs[slot] = design;
        save();
    }

    public static void delete(int slot) {
        ensureLoaded();
        designs[slot] = null;
        save();
    }

    public static String nextName() {
        ensureLoaded();
        int n = 1;
        for (Design d : designs) if (d != null) n++;
        return "#" + n;
    }

    private static void ensureLoaded() {
        if (loaded) return;
        loaded = true;
        try {
            FILE.load();
            JsonArray arr = FILE.instance().saved;
            for (int i = 0; i < Math.min(SLOTS, arr.size()); i++) {
                JsonElement e = arr.get(i);
                if (e.isJsonNull()) continue;
                JsonObject o = e.getAsJsonObject();
                designs[i] = new Design(
                        o.get("name").getAsString(),
                        fromJson(o.getAsJsonObject("config")));
            }
        } catch (RuntimeException error) {
            LogManager.getLogger("minopp").warn("Failed to read Mino++ designs: {}", error.toString());
        }
    }

    private static void save() {
        JsonArray arr = new JsonArray();
        for (Design d : designs) {
            if (d == null) {
                arr.add(JsonNull.INSTANCE);
                continue;
            }
            JsonObject o = new JsonObject();
            o.addProperty("name", d.name);
            o.add("config", toJson(d.config));
            arr.add(o);
        }
        FILE.instance().saved = arr;
        FILE.save();
    }

    private static JsonObject toJson(TableConfig c) {
        JsonObject o = new JsonObject();
        JsonObject rules = new JsonObject();
        for (Map.Entry<String, Integer> e : c.rules.entrySet()) rules.addProperty(e.getKey(), e.getValue());
        o.add("rules", rules);
        JsonArray packs = new JsonArray();
        for (String p : c.packs) packs.add(new JsonPrimitive(p));
        o.add("packs", packs);
        JsonObject counts = new JsonObject();
        for (Map.Entry<String, Integer> e : c.counts.entrySet()) counts.addProperty(e.getKey(), e.getValue());
        o.add("counts", counts);
        return o;
    }

    private static TableConfig fromJson(JsonObject o) {
        TableConfig c = new TableConfig();
        c.packs.clear();
        for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("rules")
                .entrySet()) {
            c.rules.put(
                    e.getKey(),
                    e.getValue()
                            .getAsInt());
        }
        for (JsonElement e : o.getAsJsonArray("packs")) c.packs.add(e.getAsString());
        for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("counts")
                .entrySet()) {
            c.counts.put(
                    e.getKey(),
                    e.getValue()
                            .getAsInt());
        }
        return c;
    }
}
