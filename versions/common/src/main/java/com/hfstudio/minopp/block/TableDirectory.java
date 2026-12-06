package com.hfstudio.minopp.block;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

public class TableDirectory {
    private static final Map<Level, Set<TableEntity>> TABLES = Collections.synchronizedMap(new WeakHashMap<>());

    private TableDirectory() {
    }

    public static void register(TableEntity table) {
        Level level = table.getLevel();
        if (level != null)
            TABLES.computeIfAbsent(level, key -> Collections.newSetFromMap(new WeakHashMap<>())).add(table);
    }

    public static void remove(TableEntity table) {
        Set<TableEntity> tables = TABLES.get(table.getLevel());
        if (tables != null) tables.remove(table);
    }

    public static List<TableEntity> loaded(Level level) {
        Set<TableEntity> tables = TABLES.get(level);
        return tables == null ? List.of() : tables.stream().filter(table -> !table.isRemoved()).toList();
    }

    public static TableEntity nearest(ServerPlayer player) {
        Set<TableEntity> tables = TABLES.get(player.level());
        if (tables == null) return null;
        TableEntity best = null;
        double closest = 12 * 12;
        for (TableEntity table : tables) {
            if (table.isRemoved()) continue;
            if (table.lobby().occupied().stream().anyMatch(seat -> seat.player().equals(player.getUUID())))
                return table;
            double distance = player.distanceToSqr(table.getBlockPos().getX() + 1.5, table.getBlockPos().getY(), table.getBlockPos().getZ() + 1.5);
            if (distance < closest) {
                best = table;
                closest = distance;
            }
        }
        return best;
    }
}
