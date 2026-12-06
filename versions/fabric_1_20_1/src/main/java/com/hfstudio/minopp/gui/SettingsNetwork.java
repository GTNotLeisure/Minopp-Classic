package com.hfstudio.minopp.gui;

import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Consumer;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public class SettingsNetwork {
    private SettingsNetwork() {
    }

    private static ResourceLocation id(String name) {
        return new ResourceLocation("minopp", "v16/" + name);
    }

    private static <T> void server(String name, Function<FriendlyByteBuf, T> read, BiConsumer<T, ServerPlayer> apply) {
        ServerPlayNetworking.registerGlobalReceiver(id(name), (server, player, handler, buffer, response) -> {
            T message = read.apply(buffer);
            server.execute(() -> apply.accept(message, player));
        });
    }

    private static <T> void client(String name, Function<FriendlyByteBuf, T> read, Consumer<T> apply) {
        ClientPlayNetworking.registerGlobalReceiver(id(name), (client, handler, buffer, response) -> {
            T message = read.apply(buffer);
            client.execute(() -> apply.accept(message));
        });
    }

    public static void register() {
        server("boteditorsave", BotEditorSave::read, BotEditorSave::apply);
        server("settingsclose", SettingsClose::read, SettingsClose::apply);
        server("tableopen", TableOpen::read, TableOpen::apply);
        server("tableworldaction", TableWorldAction::read, TableWorldAction::apply);
        server("tablecolorhover", TableColorHover::read, TableColorHover::apply);
        server("tabledecision", TableDecision::read, TableDecision::apply);
        server("themeselection", ThemeSelection::read, ThemeSelection::apply);
        server("tablewatch", TableWatch::read, TableWatch::apply);
        server("tabledoubt", TableDoubt::read, TableDoubt::apply);
        server("tabledebug", TableDebug::read, TableDebug::apply);
        server("botsettings", BotSettings::read, BotSettings::apply);
        server("tableselection", TableSelection::read, TableSelection::apply);
        server("tableclick", TableClick::read, TableClick::apply);
        server("tablesettings", TableSettings::read, TableSettings::apply);
    }

    public static void registerClient() {
        client("boteditoropen", BotEditorOpen::read, message -> BotEditorOpen.Client.apply(message));
        client("tableeffectlist", TableEffectList::read, message -> TableEffectClient.accept(message));
        client("tablenotice", TableNotice::read, message -> TableNotice.Client.apply(message));
        client("themesnapshot", ThemeSnapshot::read, message -> ThemeSnapshot.Client.apply(message));
        client("tablesnapshot", TableSnapshot::read, message -> TableSnapshot.Client.apply(message));
    }

    public static void send(BotEditorSave message) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        message.write(buffer);
        ClientPlayNetworking.send(id("boteditorsave"), buffer);
    }

    public static void send(SettingsClose message) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        message.write(buffer);
        ClientPlayNetworking.send(id("settingsclose"), buffer);
    }

    public static void send(TableOpen message) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        message.write(buffer);
        ClientPlayNetworking.send(id("tableopen"), buffer);
    }

    public static void send(TableWorldAction message) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        message.write(buffer);
        ClientPlayNetworking.send(id("tableworldaction"), buffer);
    }

    public static void send(TableColorHover message) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        message.write(buffer);
        ClientPlayNetworking.send(id("tablecolorhover"), buffer);
    }

    public static void send(TableDecision message) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        message.write(buffer);
        ClientPlayNetworking.send(id("tabledecision"), buffer);
    }

    public static void send(ThemeSelection message) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        message.write(buffer);
        ClientPlayNetworking.send(id("themeselection"), buffer);
    }

    public static void send(TableWatch message) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        message.write(buffer);
        ClientPlayNetworking.send(id("tablewatch"), buffer);
    }

    public static void send(TableDoubt message) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        message.write(buffer);
        ClientPlayNetworking.send(id("tabledoubt"), buffer);
    }

    public static void send(TableDebug message) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        message.write(buffer);
        ClientPlayNetworking.send(id("tabledebug"), buffer);
    }

    public static void send(BotSettings message) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        message.write(buffer);
        ClientPlayNetworking.send(id("botsettings"), buffer);
    }

    public static void send(TableSelection message) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        message.write(buffer);
        ClientPlayNetworking.send(id("tableselection"), buffer);
    }

    public static void send(TableClick message) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        message.write(buffer);
        ClientPlayNetworking.send(id("tableclick"), buffer);
    }

    public static void send(TableSettings message) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        message.write(buffer);
        ClientPlayNetworking.send(id("tablesettings"), buffer);
    }

    public static void send(ServerPlayer player, BotEditorOpen message) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        message.write(buffer);
        ServerPlayNetworking.send(player, id("boteditoropen"), buffer);
    }

    public static void send(ServerPlayer player, TableEffectList message) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        message.write(buffer);
        ServerPlayNetworking.send(player, id("tableeffectlist"), buffer);
    }

    public static void send(ServerPlayer player, TableNotice message) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        message.write(buffer);
        ServerPlayNetworking.send(player, id("tablenotice"), buffer);
    }

    public static void send(ServerPlayer player, ThemeSnapshot message) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        message.write(buffer);
        ServerPlayNetworking.send(player, id("themesnapshot"), buffer);
    }

    public static void send(ServerPlayer player, TableSnapshot message) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        message.write(buffer);
        ServerPlayNetworking.send(player, id("tablesnapshot"), buffer);
    }
}
