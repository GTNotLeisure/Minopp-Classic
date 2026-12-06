package com.hfstudio.minopp.render;

import com.hfstudio.minopp.gui.PlatformAudio;
import com.hfstudio.minopp.gui.RevealedTargets;
import com.hfstudio.minopp.gui.RevealedWorldTargets;
import com.hfstudio.minopp.gui.RevealedWorldTargets.Marker;
import com.hfstudio.minopp.game.CardPlayer;
import com.hfstudio.minopp.item.HandItem;
import com.hfstudio.minopp.gui.CardThemes;

import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.lang.ref.WeakReference;

import com.hfstudio.minopp.block.BlockEntityMinoTable;
import com.hfstudio.minopp.config.MinoConfig;
import com.hfstudio.minopp.util.Chat;
import com.hfstudio.minopp.render.TableWorldLayout.Point;
import com.hfstudio.minopp.render.TableWorldLayout.Scene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.entity.Entity;

public record TableWorldView(Scene scene, ITextComponent topLabel, ITextComponent turnLabel, int turnColor,
                             EffectScene effects, RevealedWorldTargets.Scene revealed) {
    private static final Map<BlockEntityMinoTable, Observation> STATES = new WeakHashMap<>();
    private static final Map<UUID, WeakReference<Entity>> ENTITIES = new HashMap<>();
    private static WorldClient entityWorld;
    private static long entityTick;
    public static final TableWorldView EMPTY = new TableWorldView(Scene.EMPTY, Chat.empty(), Chat.empty(), 0, EffectScene.EMPTY);

    public TableWorldView(Scene scene, ITextComponent topLabel, ITextComponent turnLabel, int turnColor, EffectScene effects) {
        this(scene, topLabel, turnLabel, turnColor, effects, RevealedWorldTargets.Scene.EMPTY);
    }

    public static void tick() {
        var world = Minecraft.getMinecraft().world;
        long now = System.currentTimeMillis();
        STATES.entrySet().removeIf(entry -> {
            var table = entry.getKey();
            if (world == null || table.getWorld() != world || table.isInvalid() || !world.isBlockLoaded(table.getPos())
                    || world.getTileEntity(table.getPos()) != table || !table.tableCards().active()) return true;
            entry.getValue().effects.expire(now, MinoConfig.display.tableEffects);
            return false;
        });
        if (STATES.isEmpty()) {
            ENTITIES.clear();
            entityWorld = null;
        }
    }

    public static TableTurnMotion motion(BlockEntityMinoTable table) {
        return STATES.computeIfAbsent(table, key -> new Observation()).motion;
    }

    public static TableWorldView capture(BlockEntityMinoTable table, float partialTick) {
        return capture(table, partialTick, false);
    }

    public static TableWorldView capture(BlockEntityMinoTable table, float partialTick, boolean handScreen) {
        TableCards cards = table.tableCards();
        if (!cards.active()) {
            STATES.remove(table);
            return EMPTY;
        }
        Observation state = STATES.computeIfAbsent(table, key -> new Observation());
        updateEntities();
        var frame = state.motion.update(cards, System.currentTimeMillis());
        Scene scene = TableWorldLayout.build(frame, seat -> position(table, cards, seat, partialTick), MinoConfig.display.tableEffects);
        ITextComponent top = cards.top().getDisplayName();
        if (cards.top().isWild() || cards.currentColor() != cards.top().color)
            top = top.createCopy().appendText(" → ").appendSibling(Chat.translatable(cards.currentColor().langKey()));
        var viewer = Minecraft.getMinecraft().player;
        ITextComponent label = Chat.translatable(state.motion.labelKey(cards.turn(), viewer == null ? null : viewer.getUniqueID()), cards.turn().name());
        var origin = table.getPos();
        EffectPoint balloon = null;
        double balloonGap = PlayerDecorations.balloonHeadGap(cards.turn().player().equals(cards.effects().balloonHolder()));
        WeakReference<Entity> holderReference = ENTITIES.get(cards.effects().balloonHolder());
        Entity holder = holderReference == null ? null : holderReference.get();
        if (holder != null && holder.isEntityAlive()) {
            double dx = holder.posX - origin.getX() - 1.5, dy = holder.posY - origin.getY(), dz = holder.posZ - origin.getZ() - 1.5;
            if (dx * dx + dy * dy + dz * dz < 64)
                balloon = new EffectPoint(holder.lastTickPosX + (holder.posX - holder.lastTickPosX) * partialTick - origin.getX(),
                        holder.lastTickPosY + (holder.posY - holder.lastTickPosY) * partialTick - origin.getY() + holder.height + balloonGap,
                        holder.lastTickPosZ + (holder.posZ - holder.lastTickPosZ) * partialTick - origin.getZ());
        }
        EffectFrame effectFrame = new EffectFrame(cards, System.currentTimeMillis(), TableEffectPlatform.camera(origin, partialTick),
                balloon, CardThemes.INSTANCE.selected().id(), TableCardArt.INSTANCE,
                (name, x, y, z, volume, pitch) -> PlatformAudio.world(name, origin.getX() + x, origin.getY() + y, origin.getZ() + z, volume, pitch));
        EffectScene effects = state.effects.update(effectFrame, MinoConfig.display.tableEffects, TableEffectPlatform.particles(origin));
        return new TableWorldView(scene, top, label, cards.turn().color(), effects, captureRevealed(table, partialTick, handScreen));
    }

    public record PlayerMarker(double x, double y, double z, Scene scene, ITextComponent label, int color) {
    }

    public static List<PlayerMarker> markers(float partialTick) {
        List<PlayerMarker> markers = new ArrayList<>();
        var viewer = Minecraft.getMinecraft().player;
        long now = System.currentTimeMillis();
        for (var entry : STATES.entrySet()) {
            BlockEntityMinoTable table = entry.getKey();
            TableCards cards = table.tableCards();
            if (!cards.active() || cards.turn().player() == null) continue;
            Observation state = entry.getValue();
            updateEntities();
            var frame = state.motion.update(cards, now);
            Scene scene = TableWorldLayout.marker(frame, position(table, cards, cards.turn().seat(), partialTick));
            if (scene.head() == null) continue;
            ITextComponent label = Chat.translatable(state.motion.labelKey(cards.turn(), viewer == null ? null : viewer.getUniqueID()), cards.turn().name());
            var origin = table.getPos();
            markers.add(new PlayerMarker(origin.getX(), origin.getY(), origin.getZ(), scene, label, cards.turn().color()));
        }
        return List.copyOf(markers);
    }

    private static void updateEntities() {
        WorldClient world = Minecraft.getMinecraft().world;
        long tick = world.getTotalWorldTime();
        if (world == entityWorld && tick == entityTick) return;
        ENTITIES.clear();
        for (Entity entity : world.loadedEntityList)
            if (entity.isEntityAlive()) ENTITIES.put(entity.getUniqueID(), new WeakReference<>(entity));
        entityWorld = world;
        entityTick = tick;
    }

    private static Point position(BlockEntityMinoTable table, TableCards cards, int seat, float partialTick) {
        var hand = cards.hands().players().stream().filter(value -> value.seat() == seat).findFirst().orElse(null);
        WeakReference<Entity> reference = hand == null ? null : ENTITIES.get(hand.player());
        Entity entity = reference == null ? null : reference.get();
        if (entity != null && entity.isEntityAlive()) {
            double px = entity.lastTickPosX + (entity.posX - entity.lastTickPosX) * partialTick;
            double py = entity.lastTickPosY + (entity.posY - entity.lastTickPosY) * partialTick;
            double pz = entity.lastTickPosZ + (entity.posZ - entity.lastTickPosZ) * partialTick;
            return new Point((float) (px - table.getPos().getX()), (float) (py - table.getPos().getY()),
                    (float) (pz - table.getPos().getZ()), entity.height);
        }
        double angle = seat * Math.PI * 2 / Math.max(1, cards.hands().seats());
        double x = Math.sin(angle), z = -Math.cos(angle), scale = 1.5 / Math.max(Math.abs(x), Math.abs(z));
        return new Point((float) (1.5 + x * scale), .94f, (float) (1.5 + z * scale), 0);
    }

    private static RevealedWorldTargets.Scene captureRevealed(BlockEntityMinoTable table,
                                                              float partialTick, boolean handScreen) {
        var mc = Minecraft.getMinecraft();
        if (!handScreen || mc.player == null || HandItem.displayTable(mc.player) != table || table.game() == null)
            return RevealedWorldTargets.Scene.EMPTY;
        var game = table.game();
        UUID viewer = mc.player.getUniqueID();
        var origin = table.getPos();
        var camera = TableEffectPlatform.camera(origin, partialTick);
        List<Marker> markers = new ArrayList<>();
        for (CardPlayer player : game.players) {
            if (!RevealedTargets.visible(game, viewer, player)) continue;
            WeakReference<Entity> reference = ENTITIES.get(player.uuid);
            Entity entity = reference == null ? null : reference.get();
            if (entity == null || !entity.isEntityAlive()) continue;
            double px = entity.lastTickPosX + (entity.posX - entity.lastTickPosX) * partialTick;
            double py = entity.lastTickPosY + (entity.posY - entity.lastTickPosY) * partialTick;
            double pz = entity.lastTickPosZ + (entity.posZ - entity.lastTickPosZ) * partialTick;
            var box = entity.getEntityBoundingBox().grow(.08, .04, .08).offset(px - entity.posX - origin.getX(),
                    py - entity.posY - origin.getY(), pz - entity.posZ - origin.getZ());
            double dx = entity.posX - origin.getX() - camera.x(), dy = entity.posY - origin.getY() - camera.y(),
                    dz = entity.posZ - origin.getZ() - camera.z();
            markers.add(new Marker(player.uuid, (float) box.minX, (float) box.minY, (float) box.minZ,
                    (float) box.maxX, (float) box.maxY, (float) box.maxZ, dx * dx + dy * dy + dz * dz));
        }
        return new RevealedWorldTargets.Scene(origin.toLong(), game.id, viewer, markers);
    }

    private static class Observation {
        private final TableTurnMotion motion = new TableTurnMotion();
        private final TableFx effects = new TableFx();
    }
}
