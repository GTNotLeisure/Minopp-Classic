package com.hfstudio.minopp.effect;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Prediction;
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
            ItemEntity drop = player.drop(stack, false, Prediction.SERVER_ONLY);
            if (drop != null) {
                drop.setNoPickUpDelay();
                drop.setTarget(player.getUUID());
            }
        }
        player.inventoryMenu.broadcastChanges();
    }

    public static SoundEvent sound(String name) {
        return SoundEvent.createVariableRangeEvent(Identifier.parse(name));
    }

    private static final ResourceKey<DamageType> COMBAT = ResourceKey.create(Registries.DAMAGE_TYPE,
            Identifier.fromNamespaceAndPath("minopp", "combat"));

    public static void damage(ServerLevel level, Entity target, Entity source, int amount) {
        DamageSource damage = new CombatDamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(COMBAT), source);
        target.hurtServer(level, damage, amount);
    }
}
