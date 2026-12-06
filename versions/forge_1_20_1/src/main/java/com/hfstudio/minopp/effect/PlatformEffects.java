package com.hfstudio.minopp.effect;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.item.ItemStack;

public class PlatformEffects {

    private PlatformEffects() {
    }

    public static void give(ServerPlayer player, ItemStack stack) {
        boolean added = player.getInventory().add(stack);
        if (!added || !stack.isEmpty()) {
            ItemEntity drop = player.drop(stack, false);
            if (drop != null) {
                drop.setNoPickUpDelay();
                drop.setTarget(player.getUUID());
            }
        }
        player.inventoryMenu.broadcastChanges();
    }

    public static SoundEvent sound(String name) {
        return SoundEvent.createVariableRangeEvent(ResourceLocation.parse(name));
    }

    private static final ResourceKey<DamageType> COMBAT = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath("minopp", "combat"));

    public static void damage(ServerLevel level, Entity target, Entity source, int amount) {
        DamageSource damage = new CombatDamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(COMBAT), source);
        target.hurt(damage, amount);
    }
}
