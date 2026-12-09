package net.yorunina.maa.compat.kubejs.events;

import dev.latvian.mods.kubejs.event.EventJS;
import dev.latvian.mods.rhino.util.HideFromJS;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.yorunina.maa.compat.kubejs.MAADamageSources;
import net.yorunina.maa.model.ScriptDamageSource;

import javax.annotation.Nullable;

public final class DamageTypeConversionEventJS extends EventJS {
    private final LivingEntity target;
    private final DamageSource source;
    private final float amount;
    @Nullable
    private Holder.Reference<DamageType> selectedType;

    public DamageTypeConversionEventJS(LivingEntity target, DamageSource source, float amount) {
        this.target = target;
        this.source = source;
        this.amount = amount;
    }

    public LivingEntity getTarget() {
        return target;
    }

    public DamageSource getSource() {
        return source;
    }

    @Nullable
    public Entity getAttacker() {
        return source.getEntity();
    }

    public float getAmount() {
        return amount;
    }

    public boolean isDamageTypeSelected() {
        return selectedType != null;
    }

    public boolean setDamageType(@Nullable String id) {
        if (isDamageTypeSelected() || id == null) return false;
        int separator = id.indexOf(':');
        if (separator <= 0 || separator == id.length() - 1) return false;
        ResourceLocation location = ResourceLocation.tryParse(id);
        if (location == null) return false;

        selectedType = target.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolder(ResourceKey.create(Registries.DAMAGE_TYPE, location)).orElse(null);
        return isDamageTypeSelected();
    }

    @HideFromJS
    public DamageSource resolveSource() {
        if (selectedType == null || source.typeHolder().is(selectedType.key())
                || source.typeHolder().value() == selectedType.value()) return source;
        if (source instanceof ScriptDamageSource scriptSource) {
            return MAADamageSources.copy(selectedType, scriptSource);
        }
        return new DamageSource(selectedType, source.getDirectEntity(), source.getEntity(), source.sourcePositionRaw());
    }
}
