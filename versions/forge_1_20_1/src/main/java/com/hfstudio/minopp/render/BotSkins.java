package com.hfstudio.minopp.render;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture.Type;
import net.minecraft.client.Minecraft;
import org.apache.logging.log4j.LogManager;
import net.minecraft.Util;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.SkullBlockEntity;

public class BotSkins {
    public record Skin(ResourceLocation texture, boolean slim) {
    }

    private static final Skin DEFAULT = new Skin(ResourceLocation.fromNamespaceAndPath("minecraft", "textures/entity/player/wide/steve.png"), false);
    private static final LoadingCache<String, CompletableFuture<Skin>> SKINS = CacheBuilder.newBuilder()
            .maximumSize(256).expireAfterAccess(5, TimeUnit.MINUTES).build(new CacheLoader<>() {
                @Override
                public CompletableFuture<Skin> load(String name) {
                    return resolve(name).thenCompose(BotSkins::texture).exceptionally(error -> {
                        LogManager.getLogger("minopp").warn("Unable to resolve bot skin {}", name, error);
                        return DEFAULT;
                    });
                }
            });

    private BotSkins() {
    }

    public static Skin get(String name) {
        return name.isEmpty() ? DEFAULT : SKINS.getUnchecked(name).getNow(DEFAULT);
    }

    private static UUID uuid(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static CompletableFuture<GameProfile> resolve(String name) {
        Minecraft mc = Minecraft.getInstance();
        UUID uuid = uuid(name);
        if (uuid != null) return CompletableFuture.supplyAsync(() ->
                mc.getMinecraftSessionService().fillProfileProperties(new GameProfile(uuid, null), false), Util.backgroundExecutor());
        CompletableFuture<GameProfile> result = new CompletableFuture<>();
        SkullBlockEntity.updateGameprofile(new GameProfile(null, name), result::complete);
        return result;
    }

    private static CompletableFuture<Skin> texture(GameProfile profile) {
        Minecraft mc = Minecraft.getInstance();
        if (profile.getId() == null) return CompletableFuture.completedFuture(DEFAULT);
        return CompletableFuture.supplyAsync(() -> mc.getSkinManager().getInsecureSkinInformation(profile), Util.backgroundExecutor())
                .thenApplyAsync(textures -> {
                    var texture = textures.get(Type.SKIN);
                    return texture == null ? DEFAULT : new Skin(mc.getSkinManager().registerTexture(texture, Type.SKIN),
                            "slim".equals(texture.getMetadata("model")));
                }, mc);
    }
}
