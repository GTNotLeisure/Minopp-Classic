package com.hfstudio.minopp.render;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.renderer.PlayerSkinRenderCache.RenderInfo;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import org.apache.logging.log4j.LogManager;

public class BotSkins {
    private static final PlayerSkin DEFAULT = PlayerSkin.insecure(new ClientAsset.ResourceTexture(
            Identifier.fromNamespaceAndPath("minecraft", "entity/player/wide/steve")), null, null, PlayerModelType.WIDE);
    private static final LoadingCache<String, CompletableFuture<PlayerSkin>> SKINS = CacheBuilder.newBuilder()
            .maximumSize(256).expireAfterAccess(5, TimeUnit.MINUTES).build(new CacheLoader<>() {
                @Override
                public CompletableFuture<PlayerSkin> load(String name) {
                    ResolvableProfile profile;
                    try {
                        profile = ResolvableProfile.createUnresolved(UUID.fromString(name));
                    } catch (IllegalArgumentException ignored) {
                        profile = ResolvableProfile.createUnresolved(name);
                    }
                    return Minecraft.getInstance().playerSkinRenderCache().lookup(profile).thenApply(result -> {
                        if (result.isEmpty()) return DEFAULT;
                        RenderInfo resolved = result.get();
                        PlayerSkin skin = resolved.playerSkin();
                        return skin.body().equals(DefaultPlayerSkin.get(resolved.gameProfile()).body()) ? DEFAULT : skin;
                    }).exceptionally(error -> {
                        LogManager.getLogger("minopp").warn("Unable to resolve bot skin {}", name, error);
                        return DEFAULT;
                    });
                }
            });

    private BotSkins() {
    }

    public static PlayerSkin get(String name) {
        return name.isEmpty() ? DEFAULT : SKINS.getUnchecked(name).getNow(DEFAULT);
    }
}
