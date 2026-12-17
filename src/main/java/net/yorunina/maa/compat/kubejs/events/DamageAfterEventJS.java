package net.yorunina.maa.compat.kubejs.events;

import dev.latvian.mods.kubejs.event.EventJS;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

public final class DamageAfterEventJS extends EventJS {
    private final LivingEntity entity;
    private final DamageSource source;
    private final float amount;
    private final float healthBefore;
    private final float healthAfter;

    public DamageAfterEventJS(LivingEntity entity, DamageSource source, float amount, float healthBefore, float healthAfter) {
        this.entity = entity;
        this.source = source;
        this.amount = amount;
        this.healthBefore = healthBefore;
        this.healthAfter = healthAfter;
    }

    public LivingEntity getEntity() {
        return entity;
    }

    public DamageSource getSource() {
        return source;
    }

    public float getAmount() {
        return amount;
    }

    public float getHealthBefore() {
        return healthBefore;
    }

    public float getHealthAfter() {
        return healthAfter;
    }

    public float getHealthLost() {
        return healthBefore - healthAfter;
    }
}
