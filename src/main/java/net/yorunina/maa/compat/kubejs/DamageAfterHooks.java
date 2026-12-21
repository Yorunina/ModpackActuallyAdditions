package net.yorunina.maa.compat.kubejs;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.latvian.mods.kubejs.script.ScriptType;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.yorunina.maa.compat.kubejs.events.DamageAfterEventJS;

public final class DamageAfterHooks {
    private static final ThreadLocal<DamageAfterHooks> CURRENT = new ThreadLocal<>();
    private final LivingEntity target;
    private DamageAfterEventJS event;

    private DamageAfterHooks(LivingEntity target) {
        this.target = target;
    }

    private static boolean hasExternalAttacker(LivingEntity target, DamageSource source) {
        return source.getEntity() instanceof LivingEntity attacker && !attacker.equals(target);
    }

    public static boolean hurt(LivingEntity target, DamageSource source, float amount, Operation<Boolean> original) {
        if (target.level().isClientSide() || !hasExternalAttacker(target, source) || !MAAEvents.DAMAGE_AFTER.hasListeners()) {
            return original.call(source, amount);
        }

        // Nested hits must not overwrite the outer hit's health change.
        DamageAfterHooks previous = CURRENT.get();
        DamageAfterHooks hit = new DamageAfterHooks(target);
        CURRENT.set(hit);
        boolean result;
        try {
            result = original.call(source, amount);
        } finally {
            if (previous == null) CURRENT.remove();
            else CURRENT.set(previous);
        }
        if (hit.event != null) MAAEvents.DAMAGE_AFTER.post(ScriptType.SERVER, hit.event);
        return result;
    }

    public static void record(LivingEntity target, DamageSource source, float amount, float before, float after) {
        // A filtered hit can still reach setHealth inside another hit on the same target.
        if (!hasExternalAttacker(target, source)) return;
        DamageAfterHooks hit = CURRENT.get();
        if (hit != null && hit.target == target && after < before) {
            hit.event = new DamageAfterEventJS(target, source, amount, before, after);
        }
    }
}
