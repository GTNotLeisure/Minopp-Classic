package com.hfstudio.minopp.config;

import dev.isxander.yacl3.config.v2.api.ConfigClassHandler;
import dev.isxander.yacl3.config.v2.api.serializer.GsonConfigSerializerBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.neoforged.fml.loading.FMLPaths;

public class PlatformConfig {

    private PlatformConfig() {
    }

    public static <T> ConfigClassHandler<T> handler(String name, Class<T> type) {
        return ConfigClassHandler.createBuilder(type)
                .id(Identifier.fromNamespaceAndPath("minopp", name))
                .serializer(handler -> GsonConfigSerializerBuilder.create(handler)
                        .setPath(FMLPaths.CONFIGDIR.get().resolve("minopp-" + name + ".json")).build())
                .build();
    }

    public static boolean operator(ServerPlayer player) {
        return player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    public static boolean debugger(ServerPlayer player) {
        return operator(player) || player.level().getServer().isSingleplayerOwner(player.nameAndId());
    }
}
