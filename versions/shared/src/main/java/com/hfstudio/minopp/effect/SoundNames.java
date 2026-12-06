package com.hfstudio.minopp.effect;

import java.util.HashMap;
import java.util.Map;

public class SoundNames {
    private record Names(String legacy, String modern, String category) {
    }

    private static final Map<String, Names> NAMES = new HashMap<>();

    static {
        add("step.wood", "block.wood.step", "block.wood.step", "NEUTRAL");
        add("note.snare", "block.note.snare", "block.note_block.snare", "RECORDS");
        add("note.harp", "block.note.harp", "block.note_block.harp", "RECORDS");
        add("note.hat", "block.note.hat", "block.note_block.hat", "RECORDS");
        add("note.pling", "block.note.pling", "block.note_block.pling", "RECORDS");
        add("note.bass", "block.note.bass", "block.note_block.bass", "RECORDS");
        add("note.bassattack", "block.note.bass", "block.note_block.bass", "RECORDS");
        add("note.bd", "block.note.basedrum", "block.note_block.basedrum", "RECORDS");
        add("random.bow", "entity.arrow.shoot", "entity.arrow.shoot", "NEUTRAL");
        add("random.bowhit", "entity.arrow.hit_player", "entity.arrow.hit_player", "NEUTRAL");
        add("random.successful_hit", "entity.arrow.hit_player", "entity.arrow.hit_player", "PLAYERS");
        add("mob.enderdragon.wings", "entity.enderdragon.flap", "entity.ender_dragon.flap", "HOSTILE");
        add("mob.endermen.portal", "entity.endermen.teleport", "entity.enderman.teleport", "HOSTILE");
        add("random.orb", "entity.experience_orb.pickup", "entity.experience_orb.pickup", "PLAYERS");
        add("random.levelup", "entity.player.levelup", "entity.player.levelup", "PLAYERS");
        add("fireworks.blast", "entity.firework.blast", "entity.firework_rocket.blast", "AMBIENT");
        add("fireworks.largeBlast", "entity.firework.large_blast", "entity.firework_rocket.large_blast", "AMBIENT");
        add("random.explode", "entity.generic.explode", "entity.generic.explode", "BLOCKS");
        add("random.fuse", "entity.tnt.primed", "entity.tnt.primed", "BLOCKS");
        add("random.pop", "entity.item.pickup", "entity.item.pickup", "PLAYERS");
        add("random.click", "ui.button.click", "ui.button.click", "BLOCKS");
        add("random.fizz", "block.fire.extinguish", "block.fire.extinguish", "BLOCKS");
        add("random.anvil_land", "block.anvil.land", "block.anvil.land", "BLOCKS");
        add("dig.cloth", "block.cloth.break", "block.wool.break", "BLOCKS");
        add("random.wood_click", "block.wood_button.click_on", "block.wooden_button.click_on", "BLOCKS");
        add("random.chestopen", "block.chest.open", "block.chest.open", "BLOCKS");
        add("random.door_close", "block.wooden_door.close", "block.wooden_door.close", "BLOCKS");
        add("mob.villager.yes", "entity.villager.yes", "entity.villager.yes", "NEUTRAL");
        add("mob.villager.no", "entity.villager.no", "entity.villager.no", "NEUTRAL");
        for (String event : new String[]{"play", "draw", "draw_multi", "pass", "turn_notice", "turn_notice_again", "turn_notice_continuous", "win", "mino_shout", "mino_shout_invalid", "doubt_success", "hand_change"}) {
            String id = "minopp:game." + event;
            NAMES.put(id, new Names(id, id, "PLAYERS"));
        }
    }

    private SoundNames() {
    }

    private static void add(String classic, String legacy, String modern, String category) {
        Names names = new Names(legacy, modern, category);
        NAMES.put(classic, names);
        NAMES.put(legacy, names);
        NAMES.put(modern, names);
    }

    public static String category(String name) {
        Names names = NAMES.get(name.startsWith("minecraft:") ? name.substring(10) : name);
        return names == null ? "BLOCKS" : names.category();
    }

    public static String modern(String name) {
        return resolve(name, false);
    }

    public static String legacy(String name) {
        return resolve(name, true);
    }

    private static String resolve(String name, boolean legacy) {
        if (name.contains(":") && !name.startsWith("minecraft:")) return name;
        String path = name.startsWith("minecraft:") ? name.substring(10) : name;
        Names names = NAMES.get(path);
        return "minecraft:" + (names == null ? path : legacy ? names.legacy() : names.modern());
    }
}
