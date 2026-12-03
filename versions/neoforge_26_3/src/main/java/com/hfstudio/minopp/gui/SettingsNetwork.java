package com.hfstudio.minopp.gui;

import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public record SettingsNetwork(TableSettings settings) implements CustomPacketPayload {

    private static final Type<SettingsNetwork> TYPE = new Type<>(Identifier.fromNamespaceAndPath("minopp", "settings"));
    private static final StreamCodec<FriendlyByteBuf, SettingsNetwork> CODEC = StreamCodec.of(
            (buffer, message) -> message.settings.write(buffer), buffer -> new SettingsNetwork(TableSettings.read(buffer)));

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

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(Click.ID, Click.CODEC, (message, context) -> {
            if (context.player() instanceof ServerPlayer player) message.click.apply(player);
        });
        event.registrar("1").playToServer(TYPE, CODEC, (message, context) -> {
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
