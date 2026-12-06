package com.hfstudio.minopp.gui;

import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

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
        ClientPacketDistributor.sendToServer(new WorldAction(action));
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
        ClientPacketDistributor.sendToServer(new ColorHover(hover));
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
        ClientPacketDistributor.sendToServer(new Decision(decision));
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
        ClientPacketDistributor.sendToServer(new Theme(selection));
    }

    public static void send(ServerPlayer player, ThemeSnapshot snapshot) {
        PacketDistributor.sendToPlayer(player, new Themes(snapshot));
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
        ClientPacketDistributor.sendToServer(new Watch(watch));
    }

    public static void send(ServerPlayer player, TableSnapshot snapshot) {
        PacketDistributor.sendToPlayer(player, new Snapshot(snapshot));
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
        ClientPacketDistributor.sendToServer(new Doubt(doubt));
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
        ClientPacketDistributor.sendToServer(new Debug(action));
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
        ClientPacketDistributor.sendToServer(new Selection(selection));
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
        ClientPacketDistributor.sendToServer(new Click(click));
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
        PacketDistributor.sendToPlayer(player, new BotOpen(message));
    }

    public static void send(BotEditorSave message) {
        ClientPacketDistributor.sendToServer(new BotSave(message));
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
        ClientPacketDistributor.sendToServer(new Bot(settings));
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
        PacketDistributor.sendToPlayer(player, new Notice(notice));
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
        PacketDistributor.sendToPlayer(player, new Effects(effects));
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
        ClientPacketDistributor.sendToServer(new Open(request));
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
        ClientPacketDistributor.sendToServer(new Close(request));
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("16");
        registrar.playToClient(BotOpen.ID, BotOpen.CODEC, (message, context) ->
                BotEditorOpen.Client.apply(message.message));
        registrar.playToServer(BotSave.ID, BotSave.CODEC, (message, context) -> {
            if (context.player() instanceof ServerPlayer player) message.message.apply(player);
        });
        registrar.playToServer(Close.ID, Close.CODEC, (message, context) -> {
            if (context.player() instanceof ServerPlayer player) message.request.apply(player);
        });
        registrar.playToServer(Open.ID, Open.CODEC, (message, context) -> {
            if (context.player() instanceof ServerPlayer player) message.request.apply(player);
        });
        registrar.playToClient(Effects.ID, Effects.CODEC, (message, context) ->
                TableEffectClient.accept(message.effects));
        registrar.playToClient(Notice.ID, Notice.CODEC, (message, context) ->
                TableNotice.Client.apply(message.notice));
        registrar.playToServer(WorldAction.ID, WorldAction.CODEC, (message, context) -> {
            if (context.player() instanceof ServerPlayer player) message.action.apply(player);
        });
        registrar.playToServer(ColorHover.ID, ColorHover.CODEC, (message, context) -> {
            if (context.player() instanceof ServerPlayer player) message.hover.apply(player);
        });
        registrar.playToServer(Decision.ID, Decision.CODEC, (message, context) -> {
            if (context.player() instanceof ServerPlayer player) message.decision.apply(player);
        });
        registrar.playToServer(Theme.ID, Theme.CODEC, (message, context) -> {
            if (context.player() instanceof ServerPlayer player) message.selection.apply(player);
        });
        registrar.playToClient(Themes.ID, Themes.CODEC, (message, context) ->
                ThemeSnapshot.Client.apply(message.snapshot));
        registrar.playToServer(Watch.ID, Watch.CODEC, (message, context) -> {
            if (context.player() instanceof ServerPlayer player) message.watch.apply(player);
        });
        registrar.playToClient(Snapshot.ID, Snapshot.CODEC, (message, context) ->
                TableSnapshot.Client.apply(message.snapshot));
        registrar.playToServer(Doubt.ID, Doubt.CODEC, (message, context) -> {
            if (context.player() instanceof ServerPlayer player) message.doubt.apply(player);
        });
        registrar.playToServer(Debug.ID, Debug.CODEC, (message, context) -> {
            if (context.player() instanceof ServerPlayer player) message.action.apply(player);
        });
        registrar.playToServer(Bot.ID, Bot.CODEC, (message, context) -> {
            if (context.player() instanceof ServerPlayer player) message.settings.apply(player);
        });

        registrar.playToServer(Selection.ID, Selection.CODEC, (message, context) -> {
            if (context.player() instanceof ServerPlayer player) message.selection.apply(player);
        });
        registrar.playToServer(Click.ID, Click.CODEC, (message, context) -> {
            if (context.player() instanceof ServerPlayer player) message.click.apply(player);
        });
        registrar.playToServer(TYPE, CODEC, (message, context) -> {
            if (context.player() instanceof ServerPlayer player) message.settings.apply(player);
        });
    }

    public static void send(TableSettings settings) {
        ClientPacketDistributor.sendToServer(new SettingsNetwork(settings));
    }

    @Override
    public Type<SettingsNetwork> type() {
        return TYPE;
    }
}
