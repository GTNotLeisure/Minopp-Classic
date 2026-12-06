package com.hfstudio.minopp.effect;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.locale.Language;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public class CombatDamageSource extends DamageSource {
    public CombatDamageSource(Holder<DamageType> type, Entity attacker) {
        super(type, attacker);
    }

    @Override
    public Component getLocalizedDeathMessage(LivingEntity victim) {
        if (Language.getInstance().has("death.attack.minopp.combat.item"))
            return super.getLocalizedDeathMessage(victim);
        return Component.translatable("death.attack.minopp.combat", victim.getDisplayName(), getEntity().getDisplayName());
    }
}
