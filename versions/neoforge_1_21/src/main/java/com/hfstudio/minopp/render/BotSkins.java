package com.hfstudio.minopp.render;

import java.util.UUID;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import org.apache.logging.log4j.LogManager;

public class BotSkins {
    public record Skin(ResourceLocation texture, boolean slim) {
    }

    private static final Skin DEFAULT = new Skin(ResourceLocation.fromNamespaceAndPath("minecraft", "textures/entity/player/wide/steve.png"), false);
    private static final LoadingCache<String, CompletableFuture<Skin>> SKINS = CacheBuilder.newBuilder()
            .maximumSize(256).expireAfterAccess(5, TimeUnit.MINUTES).build(new CacheLoader<>() {
                @Override
                public CompletableFuture<Skin> load(String name) {
                    Minecraft mc = Minecraft.getInstance();
                    return resolve(name).thenComposeAsync(profile -> {
                                if (profile.isEmpty()) return CompletableFuture.completedFuture(DEFAULT);
                                return mc.getSkinManager().getOrLoad(profile.get()).thenApply(skin -> {
                                    if (skin.textureUrl() == null) return DEFAULT;
                                    return new Skin(skin.texture(), skin.model() == PlayerSkin.Model.SLIM);
                                });
                            }, mc)
                            .exceptionally(error -> {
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

    private static CompletableFuture<Optional<GameProfile>> resolve(String name) {
        try {
            return SkullBlockEntity.fetchGameProfile(UUID.fromString(name));
        } catch (IllegalArgumentException ignored) {
            return SkullBlockEntity.fetchGameProfile(name);
        }
    }
}
