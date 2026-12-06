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
import com.mojang.authlib.Agent;
import com.mojang.authlib.ProfileLookupCallback;
import com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService;
import net.minecraft.util.HttpUtil;
import net.minecraft.util.ResourceLocation;

public class BotSkins {
    public record Skin(ResourceLocation texture, boolean slim) {
    }

    private static final Skin DEFAULT = new Skin(new ResourceLocation("minecraft", "textures/entity/steve.png"), false);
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
        Minecraft mc = Minecraft.getMinecraft();
        return CompletableFuture.supplyAsync(() -> {
            UUID uuid = uuid(name);
            if (uuid != null) return new GameProfile(uuid, null);
            CompletableFuture<GameProfile> result = new CompletableFuture<>();
            new YggdrasilAuthenticationService(mc.getProxy(), UUID.randomUUID().toString()).createProfileRepository()
                    .findProfilesByNames(new String[]{name}, Agent.MINECRAFT, new ProfileLookupCallback() {
                        @Override
                        public void onProfileLookupSucceeded(GameProfile profile) {
                            result.complete(profile);
                        }

                        @Override
                        public void onProfileLookupFailed(GameProfile profile, Exception error) {
                            result.completeExceptionally(error);
                        }
                    });
            return result.join();
        }, HttpUtil.DOWNLOADER_EXECUTOR).thenApplyAsync(profile -> mc.getSessionService().fillProfileProperties(profile, false), HttpUtil.DOWNLOADER_EXECUTOR);
    }

    private static CompletableFuture<Skin> texture(GameProfile profile) {
        Minecraft mc = Minecraft.getMinecraft();
        if (profile.getId() == null) return CompletableFuture.completedFuture(DEFAULT);
        return CompletableFuture.supplyAsync(() -> mc.getSkinManager().loadSkinFromCache(profile), HttpUtil.DOWNLOADER_EXECUTOR)
                .thenApplyAsync(textures -> {
                    var texture = textures.get(Type.SKIN);
                    return texture == null ? DEFAULT : new Skin(mc.getSkinManager().loadSkin(texture, Type.SKIN),
                            "slim".equals(texture.getMetadata("model")));
                }, mc::addScheduledTask);
    }
}
