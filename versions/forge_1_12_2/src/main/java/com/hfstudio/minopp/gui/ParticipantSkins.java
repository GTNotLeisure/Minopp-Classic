package com.hfstudio.minopp.gui;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.hfstudio.minopp.entity.TableBot;
import net.minecraft.client.Minecraft;
import net.minecraft.world.World;
import net.minecraft.entity.Entity;

public class ParticipantSkins {
    private static final Map<UUID, WeakReference<TableBot>> BOTS = new HashMap<>();
    private static WeakReference<World> world = new WeakReference<>(null);
    private static long tick = Long.MIN_VALUE;

    private ParticipantSkins() {
    }

    public static String botSkin(UUID player) {
        World current = Minecraft.getMinecraft().world;
        if (current != world.get() || current != null && tick != current.getTotalWorldTime()) {
            BOTS.clear();
            world = new WeakReference<>(current);
            tick = current == null ? Long.MIN_VALUE : current.getTotalWorldTime();
            if (current != null) {
                for (Entity entity : current.loadedEntityList)
                    if (entity instanceof TableBot bot) BOTS.put(bot.getUniqueID(), new WeakReference<>(bot));
            }
        }
        WeakReference<TableBot> reference = BOTS.get(player);
        TableBot bot = reference == null ? null : reference.get();
        return bot != null && bot.isEntityAlive() && bot.world == current ? bot.getSkin() : null;
    }
}
