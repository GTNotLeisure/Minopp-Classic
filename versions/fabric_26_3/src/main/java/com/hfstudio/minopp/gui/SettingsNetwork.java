package com.hfstudio.minopp.gui;

import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public record SettingsNetwork(TableSettings settings) implements CustomPacketPayload {
    public record WorldAction(TableWorldAction action) implements CustomPacketPayload {
        private static final Type<WorldAction> ID = new Type<>(Identifier.fromNamespaceAndPath("minopp", "world_hand"));
        private static final StreamCodec<FriendlyByteBuf, WorldAction> CODEC = StreamCodec.of(
                (buffer, message) -> message.action.write(buffer), buffer -> new WorldAction(TableWorldAction.read(buffer)));

        @Override
        public Type<WorldAction> type() {
            return ID;
        }
    }

    public static void send(TableWorldAction action) {
        ClientPlayNetworking.send(new WorldAction(action));
    }

    public record ColorHover(TableColorHover hover) implements CustomPacketPayload {
        private static final Type<ColorHover> ID = new Type<>(Identifier.fromNamespaceAndPath("minopp", "color_hover"));
        private static final StreamCodec<FriendlyByteBuf, ColorHover> CODEC = StreamCodec.of(
                (buffer, message) -> message.hover.write(buffer), buffer -> new ColorHover(TableColorHover.read(buffer)));

        @Override
        public Type<ColorHover> type() {
            return ID;
        }
    }

    public static void send(TableColorHover hover) {
        ClientPlayNetworking.send(new ColorHover(hover));
    }

    public record Decision(TableDecision decision) implements CustomPacketPayload {
        private static final Type<Decision> ID = new Type<>(Identifier.fromNamespaceAndPath("minopp", "decision"));
        private static final StreamCodec<FriendlyByteBuf, Decision> CODEC = StreamCodec.of(
                (buffer, message) -> message.decision.write(buffer), buffer -> new Decision(TableDecision.read(buffer)));

        @Override
        public Type<Decision> type() {
            return ID;
        }
    }

    public static void send(TableDecision decision) {
        ClientPlayNetworking.send(new Decision(decision));
    }

    public record Theme(ThemeSelection selection) implements CustomPacketPayload {
        private static final Type<Theme> ID = new Type<>(Identifier.fromNamespaceAndPath("minopp", "theme"));
        private static final StreamCodec<FriendlyByteBuf, Theme> CODEC = StreamCodec.of(
                (buffer, message) -> message.selection.write(buffer), buffer -> new Theme(ThemeSelection.read(buffer)));

        @Override
        public Type<Theme> type() {
            return ID;
        }
    }

    public record Themes(ThemeSnapshot snapshot) implements CustomPacketPayload {
        private static final Type<Themes> ID = new Type<>(Identifier.fromNamespaceAndPath("minopp", "themes"));
        private static final StreamCodec<FriendlyByteBuf, Themes> CODEC = StreamCodec.of(
                (buffer, message) -> message.snapshot.write(buffer), buffer -> new Themes(ThemeSnapshot.read(buffer)));

        @Override
        public Type<Themes> type() {
            return ID;
        }
    }

    public static void send(ThemeSelection selection) {
        ClientPlayNetworking.send(new Theme(selection));
    }

    public static void send(ServerPlayer player, ThemeSnapshot snapshot) {
        ServerPlayNetworking.send(player, new Themes(snapshot));
    }

    public record Watch(TableWatch watch) implements CustomPacketPayload {
        private static final Type<Watch> ID = new Type<>(Identifier.fromNamespaceAndPath("minopp", "watch"));
        private static final StreamCodec<FriendlyByteBuf, Watch> CODEC = StreamCodec.of(
                (buffer, message) -> message.watch.write(buffer), buffer -> new Watch(TableWatch.read(buffer)));

        @Override
        public Type<Watch> type() {
            return ID;
        }
    }

    public record Snapshot(TableSnapshot snapshot) implements CustomPacketPayload {
        private static final Type<Snapshot> ID = new Type<>(Identifier.fromNamespaceAndPath("minopp", "snapshot"));
        private static final StreamCodec<FriendlyByteBuf, Snapshot> CODEC = StreamCodec.of(
                (buffer, message) -> message.snapshot.write(buffer), buffer -> new Snapshot(TableSnapshot.read(buffer)));

        @Override
        public Type<Snapshot> type() {
            return ID;
        }
    }

    public static void send(TableWatch watch) {
        ClientPlayNetworking.send(new Watch(watch));
    }

    public static void send(ServerPlayer player, TableSnapshot snapshot) {
        ServerPlayNetworking.send(player, new Snapshot(snapshot));
    }

    public record Doubt(TableDoubt doubt) implements CustomPacketPayload {
        private static final Type<Doubt> ID = new Type<>(Identifier.fromNamespaceAndPath("minopp", "doubt"));
        private static final StreamCodec<FriendlyByteBuf, Doubt> CODEC = StreamCodec.of(
                (buffer, message) -> message.doubt.write(buffer), buffer -> new Doubt(TableDoubt.read(buffer)));

        @Override
        public Type<Doubt> type() {
            return ID;
        }
    }

    public static void send(TableDoubt doubt) {
        ClientPlayNetworking.send(new Doubt(doubt));
    }

    public record Debug(TableDebug action) implements CustomPacketPayload {
        private static final Type<Debug> ID = new Type<>(Identifier.fromNamespaceAndPath("minopp", "debug"));
        private static final StreamCodec<FriendlyByteBuf, Debug> CODEC = StreamCodec.of(
                (buffer, message) -> message.action.write(buffer), buffer -> new Debug(TableDebug.read(buffer)));

        @Override
        public Type<Debug> type() {
            return ID;
        }
    }

    public static void send(TableDebug action) {
        ClientPlayNetworking.send(new Debug(action));
    }

    private static final Type<SettingsNetwork> TYPE = new Type<>(Identifier.fromNamespaceAndPath("minopp", "settings"));
    private static final StreamCodec<FriendlyByteBuf, SettingsNetwork> CODEC = StreamCodec.of(
            (buffer, message) -> message.settings.write(buffer), buffer -> new SettingsNetwork(TableSettings.read(buffer)));

    public record Selection(TableSelection selection) implements CustomPacketPayload {
        private static final Type<Selection> ID = new Type<>(Identifier.fromNamespaceAndPath("minopp", "selection"));
        private static final StreamCodec<FriendlyByteBuf, Selection> CODEC = StreamCodec.of(
                (buffer, message) -> message.selection.write(buffer), buffer -> new Selection(TableSelection.read(buffer)));

        @Override
        public Type<Selection> type() {
            return ID;
        }
    }

    public static void send(TableSelection selection) {
        ClientPlayNetworking.send(new Selection(selection));
    }

    public record Click(TableClick click) implements CustomPacketPayload {
        private static final Type<Click> ID = new Type<>(Identifier.fromNamespaceAndPath("minopp", "click"));
        private static final StreamCodec<FriendlyByteBuf, Click> CODEC = StreamCodec.of(
                (buffer, message) -> message.click.write(buffer), buffer -> new Click(TableClick.read(buffer)));

        @Override
        public Type<Click> type() {
            return ID;
        }
    }

    public static void send(TableClick click) {
        ClientPlayNetworking.send(new Click(click));
    }

    public record BotOpen(BotEditorOpen message) implements CustomPacketPayload {
        private static final Type<BotOpen> ID = new Type<>(Identifier.fromNamespaceAndPath("minopp", "bot_editor_open"));
        private static final StreamCodec<FriendlyByteBuf, BotOpen> CODEC = StreamCodec.of(
                (buffer, payload) -> payload.message.write(buffer), buffer -> new BotOpen(BotEditorOpen.read(buffer)));

        @Override
        public Type<BotOpen> type() {
            return ID;
        }
    }

    public record BotSave(BotEditorSave message) implements CustomPacketPayload {
        private static final Type<BotSave> ID = new Type<>(Identifier.fromNamespaceAndPath("minopp", "bot_editor_save"));
        private static final StreamCodec<FriendlyByteBuf, BotSave> CODEC = StreamCodec.of(
                (buffer, payload) -> payload.message.write(buffer), buffer -> new BotSave(BotEditorSave.read(buffer)));

        @Override
        public Type<BotSave> type() {
            return ID;
        }
    }

    public static void send(ServerPlayer player, BotEditorOpen message) {
        ServerPlayNetworking.send(player, new BotOpen(message));
    }

    public static void send(BotEditorSave message) {
        ClientPlayNetworking.send(new BotSave(message));
    }

    public record Bot(BotSettings settings) implements CustomPacketPayload {
        private static final Type<Bot> ID = new Type<>(Identifier.fromNamespaceAndPath("minopp", "bot"));
        private static final StreamCodec<FriendlyByteBuf, Bot> CODEC = StreamCodec.of(
                (buffer, message) -> message.settings.write(buffer), buffer -> new Bot(BotSettings.read(buffer)));

        @Override
        public Type<Bot> type() {
            return ID;
        }
    }

    public static void send(BotSettings settings) {
        ClientPlayNetworking.send(new Bot(settings));
    }

    public record Notice(TableNotice notice) implements CustomPacketPayload {
        private static final Type<Notice> ID = new Type<>(Identifier.fromNamespaceAndPath("minopp", "notice"));
        private static final StreamCodec<FriendlyByteBuf, Notice> CODEC = StreamCodec.of(
                (buffer, message) -> message.notice.write(buffer), buffer -> new Notice(TableNotice.read(buffer)));

        @Override
        public Type<Notice> type() {
            return ID;
        }
    }

    public static void send(ServerPlayer player, TableNotice notice) {
        ServerPlayNetworking.send(player, new Notice(notice));
    }

    public record Effects(TableEffectList effects) implements CustomPacketPayload {
        private static final Type<Effects> ID = new Type<>(Identifier.fromNamespaceAndPath("minopp", "effect_list"));
        private static final StreamCodec<FriendlyByteBuf, Effects> CODEC = StreamCodec.of(
                (buffer, message) -> message.effects.write(buffer), buffer -> new Effects(TableEffectList.read(buffer)));

        @Override
        public Type<Effects> type() {
            return ID;
        }
    }

    public static void send(ServerPlayer player, TableEffectList effects) {
        ServerPlayNetworking.send(player, new Effects(effects));
    }

    public record Open(TableOpen request) implements CustomPacketPayload {
        private static final Type<Open> ID = new Type<>(Identifier.fromNamespaceAndPath("minopp", "open_table"));
        private static final StreamCodec<FriendlyByteBuf, Open> CODEC = StreamCodec.of(
                (buffer, message) -> message.request.write(buffer), buffer -> new Open(TableOpen.read(buffer)));

        @Override
        public Type<Open> type() {
            return ID;
        }
    }

    public static void send(TableOpen request) {
        ClientPlayNetworking.send(new Open(request));
    }

    public record Close(SettingsClose request) implements CustomPacketPayload {
        private static final Type<Close> ID = new Type<>(Identifier.fromNamespaceAndPath("minopp", "settings_close"));
        private static final StreamCodec<FriendlyByteBuf, Close> CODEC = StreamCodec.of(
                (buffer, message) -> message.request.write(buffer), buffer -> new Close(SettingsClose.read(buffer)));

        @Override
        public Type<Close> type() {
            return ID;
        }
    }

    public static void send(SettingsClose request) {
        ClientPlayNetworking.send(new Close(request));
    }

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(BotSave.ID, BotSave.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(BotSave.ID, (message, context) -> message.message.apply(context.player()));
        PayloadTypeRegistry.serverboundPlay().register(Close.ID, Close.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Close.ID, (message, context) -> message.request.apply(context.player()));
        PayloadTypeRegistry.serverboundPlay().register(Open.ID, Open.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Open.ID, (message, context) -> message.request.apply(context.player()));
        PayloadTypeRegistry.serverboundPlay().register(WorldAction.ID, WorldAction.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(WorldAction.ID, (message, context) -> message.action.apply(context.player()));
        PayloadTypeRegistry.serverboundPlay().register(ColorHover.ID, ColorHover.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ColorHover.ID, (message, context) -> message.hover.apply(context.player()));
        PayloadTypeRegistry.serverboundPlay().register(Decision.ID, Decision.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Decision.ID, (message, context) -> message.decision.apply(context.player()));
        PayloadTypeRegistry.serverboundPlay().register(Theme.ID, Theme.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Theme.ID, (message, context) -> message.selection.apply(context.player()));
        PayloadTypeRegistry.serverboundPlay().register(Watch.ID, Watch.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Watch.ID, (message, context) -> message.watch.apply(context.player()));
        PayloadTypeRegistry.serverboundPlay().register(Doubt.ID, Doubt.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Doubt.ID, (message, context) -> message.doubt.apply(context.player()));
        PayloadTypeRegistry.serverboundPlay().register(Debug.ID, Debug.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Debug.ID, (message, context) -> message.action.apply(context.player()));
        PayloadTypeRegistry.serverboundPlay().register(Bot.ID, Bot.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Bot.ID, (message, context) -> message.settings.apply(context.player()));
        PayloadTypeRegistry.serverboundPlay().register(Selection.ID, Selection.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Selection.ID, (message, context) -> message.selection.apply(context.player()));
        PayloadTypeRegistry.serverboundPlay().register(Click.ID, Click.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Click.ID, (message, context) -> message.click.apply(context.player()));
        PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC);
        ServerPlayNetworking.registerGlobalReceiver(TYPE, (message, context) -> message.settings.apply(context.player()));
        PayloadTypeRegistry.clientboundPlay().register(BotOpen.ID, BotOpen.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Effects.ID, Effects.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Notice.ID, Notice.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Themes.ID, Themes.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Snapshot.ID, Snapshot.CODEC);
    }

    public static void registerClient() {
        ClientPlayNetworking.registerGlobalReceiver(BotOpen.ID, (message, context) -> BotEditorOpen.Client.apply(message.message));
        ClientPlayNetworking.registerGlobalReceiver(Effects.ID, (message, context) -> TableEffectClient.accept(message.effects));
        ClientPlayNetworking.registerGlobalReceiver(Notice.ID, (message, context) -> TableNotice.Client.apply(message.notice));
        ClientPlayNetworking.registerGlobalReceiver(Themes.ID, (message, context) -> ThemeSnapshot.Client.apply(message.snapshot));
        ClientPlayNetworking.registerGlobalReceiver(Snapshot.ID, (message, context) -> TableSnapshot.Client.apply(message.snapshot));
    }

    public static void send(TableSettings settings) {
        ClientPlayNetworking.send(new SettingsNetwork(settings));
    }

    @Override
    public Type<SettingsNetwork> type() {
        return TYPE;
    }
}
