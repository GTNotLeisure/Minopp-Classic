package com.hfstudio.minopp.gui;

import java.util.Optional;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class SettingsNetwork {

    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(ResourceLocation.fromNamespaceAndPath("minopp", "settings"),
            () -> "1", "1"::equals, "1"::equals);

    private SettingsNetwork() {
    }

    public static void register() {
        CHANNEL.registerMessage(0, TableSettings.class, TableSettings::write, TableSettings::read, (message, supplier) -> {
            var context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer sender = context.getSender();
                if (sender != null) message.apply(sender);
            });
            context.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1, TableClick.class, TableClick::write, TableClick::read, (message, supplier) -> {
            var context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player != null) message.apply(player);
            });
            context.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void send(TableClick click) {
        CHANNEL.sendToServer(click);
    }

    public static void send(TableSettings settings) {
        CHANNEL.sendToServer(settings);
    }
}
