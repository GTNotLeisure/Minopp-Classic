package com.hfstudio.minopp.render;

import com.hfstudio.minopp.gui.PlatformAudio;
import com.hfstudio.minopp.gui.RevealedTargets;
import com.hfstudio.minopp.gui.RevealedWorldTargets;
import com.hfstudio.minopp.gui.RevealedWorldTargets.Marker;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.item.HandBinding;
import com.hfstudio.minopp.gui.SettingsThemes;

import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.lang.ref.WeakReference;

import com.hfstudio.minopp.block.TableEntity;
import com.hfstudio.minopp.render.TableWorldLayout.Point;
import com.hfstudio.minopp.render.TableWorldLayout.Scene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

public record TableWorldView(Scene scene, Component topLabel, Component turnLabel, int turnColor, EffectScene effects,
                             RevealedWorldTargets.Scene revealed) {
    private static final Map<TableEntity, Observation> STATES = new WeakHashMap<>();
    private static final Map<UUID, WeakReference<Entity>> ENTITIES = new HashMap<>();
    private static ClientLevel entityWorld;
    private static long entityTick;
    public static final TableWorldView EMPTY = new TableWorldView(Scene.EMPTY, Component.empty(), Component.empty(), 0, EffectScene.EMPTY);

    public TableWorldView(Scene scene, Component topLabel, Component turnLabel, int turnColor, EffectScene effects) {
        this(scene, topLabel, turnLabel, turnColor, effects, RevealedWorldTargets.Scene.EMPTY);
    }

    public static void tick() {
        var world = Minecraft.getInstance().level;
        long now = System.currentTimeMillis();
        STATES.entrySet().removeIf(entry -> {
            var table = entry.getKey();
            if (world == null || table.getLevel() != world || table.isRemoved() || !world.hasChunkAt(table.getBlockPos())
                    || world.getBlockEntity(table.getBlockPos()) != table || !table.tableCards().active()) return true;
            entry.getValue().effects.expire(now, DisplayConfig.FILE.instance().tableEffects);
            return false;
        });
        if (STATES.isEmpty()) {
            ENTITIES.clear();
            entityWorld = null;
        }
    }

    public static TableTurnMotion motion(TableEntity table) {
        return STATES.computeIfAbsent(table, key -> new Observation()).motion;
    }

    public static TableWorldView capture(TableEntity table, float partialTick) {
        return capture(table, partialTick, false);
    }

    public static TableWorldView capture(TableEntity table, float partialTick, boolean handScreen) {
        TableCards cards = table.tableCards();
        if (!cards.active()) {
            STATES.remove(table);
            return EMPTY;
        }
        Observation state = STATES.computeIfAbsent(table, key -> new Observation());
        updateEntities();
        var frame = state.motion.update(cards, System.currentTimeMillis());
        Scene scene = TableWorldLayout.build(frame, seat -> position(table, cards, seat, partialTick), DisplayConfig.FILE.instance().tableEffects);
        Component top = cards.top().getDisplayName();
        if (cards.top().isWild() || cards.currentColor() != cards.top().color)
            top = top.copy().append(" → ").append(Component.translatable(cards.currentColor().langKey()));
        var viewer = Minecraft.getInstance().player;
        Component label = Component.translatable(state.motion.labelKey(cards.turn(), viewer == null ? null : viewer.getUUID()), cards.turn().name());
        var origin = table.getBlockPos();
        EffectPoint balloon = null;
        double balloonGap = PlayerDecorations.balloonHeadGap(cards.turn().player().equals(cards.effects().balloonHolder()));
        WeakReference<Entity> holderReference = ENTITIES.get(cards.effects().balloonHolder());
        Entity holder = holderReference == null ? null : holderReference.get();
        if (holder != null && holder.isAlive()) {
            double dx = holder.getX() - origin.getX() - 1.5, dy = holder.getY() - origin.getY(), dz = holder.getZ() - origin.getZ() - 1.5;
            if (dx * dx + dy * dy + dz * dz < 64) {
                var position = holder.getPosition(partialTick);
                balloon = new EffectPoint(position.x - origin.getX(), position.y - origin.getY() + holder.getBbHeight() + balloonGap, position.z - origin.getZ());
            }
        }
        EffectFrame effectFrame = new EffectFrame(cards, System.currentTimeMillis(), TableEffectPlatform.camera(origin, partialTick),
                balloon, SettingsThemes.INSTANCE.selected().id(), TableCardArt.INSTANCE,
                (name, x, y, z, volume, pitch) -> PlatformAudio.world(name, origin.getX() + x, origin.getY() + y, origin.getZ() + z, volume, pitch));
        EffectScene effects = state.effects.update(effectFrame, DisplayConfig.FILE.instance().tableEffects, TableEffectPlatform.particles(origin));
        return new TableWorldView(scene, top, label, cards.turn().color(), effects, captureRevealed(table, partialTick, handScreen));
    }

    public record PlayerMarker(double x, double y, double z, Scene scene, Component label, int color) {
    }

    public static List<PlayerMarker> markers(float partialTick) {
        List<PlayerMarker> markers = new ArrayList<>();
        var viewer = Minecraft.getInstance().player;
        long now = System.currentTimeMillis();
        for (var entry : STATES.entrySet()) {
            TableEntity table = entry.getKey();
            TableCards cards = table.tableCards();
            if (!cards.active() || cards.turn().player() == null) continue;
            Observation state = entry.getValue();
            updateEntities();
            var frame = state.motion.update(cards, now);
            Scene scene = TableWorldLayout.marker(frame, position(table, cards, cards.turn().seat(), partialTick));
            if (scene.head() == null) continue;
            Component label = Component.translatable(state.motion.labelKey(cards.turn(), viewer == null ? null : viewer.getUUID()), cards.turn().name());
            var origin = table.getBlockPos();
            markers.add(new PlayerMarker(origin.getX(), origin.getY(), origin.getZ(), scene, label, cards.turn().color()));
        }
        return List.copyOf(markers);
    }

    private static void updateEntities() {
        ClientLevel world = Minecraft.getInstance().level;
        long tick = world.getGameTime();
        if (world == entityWorld && tick == entityTick) return;
        ENTITIES.clear();
        for (Entity entity : world.entitiesForRendering())
            if (entity.isAlive()) ENTITIES.put(entity.getUUID(), new WeakReference<>(entity));
        entityWorld = world;
        entityTick = tick;
    }

    private static Point position(TableEntity table, TableCards cards, int seat, float partialTick) {
        var hand = cards.hands().players().stream().filter(value -> value.seat() == seat).findFirst().orElse(null);
        WeakReference<Entity> reference = hand == null ? null : ENTITIES.get(hand.player());
        Entity entity = reference == null ? null : reference.get();
        if (entity != null && entity.isAlive()) {
            var at = entity.getPosition(partialTick);
            return new Point((float) (at.x - table.getBlockPos().getX()), (float) (at.y - table.getBlockPos().getY()),
                    (float) (at.z - table.getBlockPos().getZ()), entity.getBbHeight());
        }
        double angle = seat * Math.PI * 2 / Math.max(1, cards.hands().seats());
        double x = Math.sin(angle), z = -Math.cos(angle), scale = 1.5 / Math.max(Math.abs(x), Math.abs(z));
        return new Point((float) (1.5 + x * scale), .94f, (float) (1.5 + z * scale), 0);
    }

    private static RevealedWorldTargets.Scene captureRevealed(TableEntity table,
                                                              float partialTick, boolean handScreen) {
        var mc = Minecraft.getInstance();
        if (!handScreen || mc.player == null || HandBinding.displayTable(mc.player) != table || table.game() == null)
            return RevealedWorldTargets.Scene.EMPTY;
        var game = table.game();
        UUID viewer = mc.player.getUUID();
        var origin = table.getBlockPos();
        var camera = TableEffectPlatform.camera(origin, partialTick);
        List<Marker> markers = new ArrayList<>();
        for (CardPlayer player : game.players) {
            if (!RevealedTargets.visible(game, viewer, player)) continue;
            WeakReference<Entity> reference = ENTITIES.get(player.uuid);
            Entity entity = reference == null ? null : reference.get();
            if (entity == null || !entity.isAlive()) continue;
            var at = entity.getPosition(partialTick);
            var box = entity.getBoundingBox().inflate(.08, .04, .08).move(at.x - entity.getX() - origin.getX(),
                    at.y - entity.getY() - origin.getY(), at.z - entity.getZ() - origin.getZ());
            double dx = entity.getX() - origin.getX() - camera.x(), dy = entity.getY() - origin.getY() - camera.y(),
                    dz = entity.getZ() - origin.getZ() - camera.z();
            markers.add(new Marker(player.uuid, (float) box.minX, (float) box.minY, (float) box.minZ,
                    (float) box.maxX, (float) box.maxY, (float) box.maxZ, dx * dx + dy * dy + dz * dz));
        }
        return new RevealedWorldTargets.Scene(origin.asLong(), game.id, viewer, markers);
    }

    private static class Observation {
        private final TableTurnMotion motion = new TableTurnMotion();
        private final TableFx effects = new TableFx();
    }
}
