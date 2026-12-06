package com.hfstudio.minopp.gui;

import java.util.Optional;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.network.PacketDistributor;

public class SettingsNetwork {

    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(ResourceLocation.fromNamespaceAndPath("minopp", "settings"),
            () -> "16", "16"::equals, "16"::equals);

    public static void send(TableOpen request) {
        CHANNEL.sendToServer(request);
    }

    public static void send(TableWorldAction action) {
        CHANNEL.sendToServer(action);
    }

    private SettingsNetwork() {
    }

    public static void register() {
        CHANNEL.registerMessage(18, BotEditorOpen.class, BotEditorOpen::write, BotEditorOpen::read, (message, supplier) -> {
            var context = supplier.get();
            context.enqueueWork(() -> BotEditorOpen.Client.apply(message));
            context.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(19, BotEditorSave.class, BotEditorSave::write, BotEditorSave::read, (message, supplier) -> {
            var context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player != null) message.apply(player);
            });
            context.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(17, SettingsClose.class, SettingsClose::write, SettingsClose::read, (message, supplier) -> {
            var context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player != null) message.apply(player);
            });
            context.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(16, TableOpen.class, TableOpen::write, TableOpen::read, (message, supplier) -> {
            var context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player != null) message.apply(player);
            });
            context.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(15, TableEffectList.class, TableEffectList::write, TableEffectList::read, (message, supplier) -> {
            var context = supplier.get();
            context.enqueueWork(() -> TableEffectClient.accept(message));
            context.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(14, TableNotice.class, TableNotice::write, TableNotice::read, (message, supplier) -> {
            var context = supplier.get();
            context.enqueueWork(() -> TableNotice.Client.apply(message));
            context.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(12, TableWorldAction.class, TableWorldAction::write, TableWorldAction::read, (message, supplier) -> {
            var context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player != null) message.apply(player);
            });
            context.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(11, TableColorHover.class, TableColorHover::write, TableColorHover::read, (message, supplier) -> {
            var context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player != null) message.apply(player);
            });
            context.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(10, TableDecision.class, TableDecision::write, TableDecision::read, (message, supplier) -> {
            var context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player != null) message.apply(player);
            });
            context.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(8, ThemeSelection.class, ThemeSelection::write, ThemeSelection::read, (message, supplier) -> {
            var context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player != null) message.apply(player);
            });
            context.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(9, ThemeSnapshot.class, ThemeSnapshot::write, ThemeSnapshot::read, (message, supplier) -> {
            var context = supplier.get();
            context.enqueueWork(() -> ThemeSnapshot.Client.apply(message));
            context.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(6, TableWatch.class, TableWatch::write, TableWatch::read, (message, supplier) -> {
            var context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player != null) message.apply(player);
            });
            context.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(7, TableSnapshot.class, TableSnapshot::write, TableSnapshot::read, (message, supplier) -> {
            var context = supplier.get();
            context.enqueueWork(() -> TableSnapshot.Client.apply(message));
            context.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(5, TableDoubt.class, TableDoubt::write, TableDoubt::read, (message, supplier) -> {
            var context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player != null) message.apply(player);
            });
            context.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(4, TableDebug.class, TableDebug::write, TableDebug::read, (message, supplier) -> {
            var context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player != null) message.apply(player);
            });
            context.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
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
        CHANNEL.registerMessage(2, BotSettings.class, BotSettings::write, BotSettings::read, (message, supplier) -> {
            var context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player != null) message.apply(player);
            });
            context.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(3, TableSelection.class, TableSelection::write, TableSelection::read, (message, supplier) -> {
            var context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player != null) message.apply(player);
            });
            context.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void send(TableColorHover hover) {
        CHANNEL.sendToServer(hover);
    }

    public static void send(TableDecision decision) {
        CHANNEL.sendToServer(decision);
    }

    public static void send(ThemeSelection selection) {
        CHANNEL.sendToServer(selection);
    }

    public static void send(ServerPlayer player, ThemeSnapshot snapshot) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), snapshot);
    }

    public static void send(TableSelection selection) {
        CHANNEL.sendToServer(selection);
    }

    public static void send(TableDebug action) {
        CHANNEL.sendToServer(action);
    }

    public static void send(TableDoubt doubt) {
        CHANNEL.sendToServer(doubt);
    }

    public static void send(TableWatch watch) {
        CHANNEL.sendToServer(watch);
    }

    public static void send(ServerPlayer player, TableEffectList effects) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), effects);
    }

    public static void send(ServerPlayer player, TableNotice notice) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), notice);
    }

    public static void send(ServerPlayer player, TableSnapshot snapshot) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), snapshot);
    }

    public static void send(TableClick click) {
        CHANNEL.sendToServer(click);
    }

    public static void send(TableSettings settings) {
        CHANNEL.sendToServer(settings);
    }

    public static void send(SettingsClose request) {
        CHANNEL.sendToServer(request);
    }

    public static void send(ServerPlayer player, BotEditorOpen message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    public static void send(BotEditorSave message) {
        CHANNEL.sendToServer(message);
    }

    public static void send(BotSettings settings) {
        CHANNEL.sendToServer(settings);
    }
}
