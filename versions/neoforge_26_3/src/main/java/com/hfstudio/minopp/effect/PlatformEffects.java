package com.hfstudio.minopp.effect;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Prediction;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class PlatformEffects {

    private PlatformEffects() {
    }

    public static void give(ServerPlayer player, ItemStack stack) {
        player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
    }

    public static SoundEvent sound(String name) {
        return SoundEvent.createVariableRangeEvent(Identifier.parse(name));
    }

    public static void damage(ServerLevel level, LivingEntity target, LivingEntity source, int amount) {
        DamageSource damage = source instanceof Player player ? level.damageSources().playerAttack(player)
                : level.damageSources().mobAttack(source);
        target.hurtServer(level, damage, amount);
    }
}
