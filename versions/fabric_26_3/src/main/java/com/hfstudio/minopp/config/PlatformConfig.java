package com.hfstudio.minopp.config;

import dev.isxander.yacl3.config.v2.api.ConfigClassHandler;
import dev.isxander.yacl3.config.v2.api.serializer.GsonConfigSerializerBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.permissions.Permissions;

public class PlatformConfig {

    private PlatformConfig() {
    }

    public static <T> ConfigClassHandler<T> handler(String name, Class<T> type) {
        return ConfigClassHandler.createBuilder(type)
                .id(Identifier.fromNamespaceAndPath("minopp", name))
                .serializer(handler -> GsonConfigSerializerBuilder.create(handler)
                        .setPath(FabricLoader.getInstance().getConfigDir().resolve("minopp-" + name + ".json")).build())
                .build();
    }

    public static boolean operator(ServerPlayer player) {
        return player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    public static boolean debugger(ServerPlayer player) {
        return operator(player) || player.level().getServer().isSingleplayerOwner(player.nameAndId());
    }
}
