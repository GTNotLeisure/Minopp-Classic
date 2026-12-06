package com.hfstudio.minopp.gui;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.hfstudio.minopp.entity.TableBotBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;

public class ParticipantSkins {
    private static final Map<UUID, WeakReference<TableBotBase>> BOTS = new HashMap<>();
    private static WeakReference<ClientLevel> world = new WeakReference<>(null);
    private static long tick = Long.MIN_VALUE;

    private ParticipantSkins() {
    }

    public static String botSkin(UUID player) {
        ClientLevel current = Minecraft.getInstance().level;
        if (current != world.get() || current != null && tick != current.getGameTime()) {
            BOTS.clear();
            world = new WeakReference<>(current);
            tick = current == null ? Long.MIN_VALUE : current.getGameTime();
            if (current != null) {
                for (Entity entity : current.entitiesForRendering())
                    if (entity instanceof TableBotBase bot) BOTS.put(bot.getUUID(), new WeakReference<>(bot));
            }
        }
        WeakReference<TableBotBase> reference = BOTS.get(player);
        TableBotBase bot = reference == null ? null : reference.get();
        return bot != null && bot.isAlive() && bot.level() == current ? bot.getSkin() : null;
    }
}
