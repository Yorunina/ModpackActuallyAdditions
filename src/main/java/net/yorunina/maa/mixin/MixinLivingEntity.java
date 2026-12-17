package net.yorunina.maa.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.latvian.mods.kubejs.script.ScriptType;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.yorunina.maa.compat.TetraEquipmentEffects;
import net.yorunina.maa.compat.kubejs.DamageAfterHooks;
import net.yorunina.maa.compat.kubejs.MAAEvents;
import net.yorunina.maa.compat.kubejs.events.DamageTypeConversionEventJS;
import net.yorunina.maa.model.ILivingEntityNumberPos;
import net.yorunina.maa.model.ILivingEntityWearingGold;
import net.yorunina.maa.model.MAAEntityData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Insert the source rewrite before default-priority HEAD observers such as Bookshelf.
@Mixin(value = LivingEntity.class, priority = 900)
public abstract class MixinLivingEntity implements ILivingEntityWearingGold, ILivingEntityNumberPos {
    @ModifyVariable(method = "hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private DamageSource maa$convertDamageType(DamageSource source, DamageSource originalSource, float amount) {
        LivingEntity target = (LivingEntity) (Object) this;
        if (amount <= 0 || target.level().isClientSide() || !MAAEvents.DAMAGE_TYPE_CONVERSION.hasListeners()
                || target.isDeadOrDying()) {
            return source;
        }

        DamageTypeConversionEventJS event = new DamageTypeConversionEventJS(target, source, amount);
        MAAEvents.DAMAGE_TYPE_CONVERSION.post(ScriptType.SERVER, event);
        return event.resolveSource();
    }

    @WrapMethod(method = "hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z")
    private boolean maa$damageAfter(DamageSource source, float amount, Operation<Boolean> original) {
        return DamageAfterHooks.hurt((LivingEntity) (Object) this, source, amount, original);
    }

    @WrapOperation(method = "actuallyHurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setHealth(F)V"))
    private void maa$recordDamage(LivingEntity target, float health, Operation<Void> original,
                                  @Local(argsOnly = true) DamageSource source, @Local(ordinal = 1) float damage) {
        float before = target.getHealth();
        original.call(target, health);
        DamageAfterHooks.record(target, source, damage, before, target.getHealth());
    }

    @ModifyExpressionValue(method = "isDamageSourceBlocked", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;dot(Lnet/minecraft/world/phys/Vec3;)D"))
    private double maa$fullBlockDirection(double direction) {
        return TetraEquipmentEffects.hasFullBlock(((LivingEntity) (Object) this).getUseItem()) ? -1.0D : direction;
    }

    @Unique
    private static final EntityDataAccessor<Boolean> maa$KEEP_OUT_RAIN = MAAEntityData.KEEP_OUT_RAIN;

    @Unique
    private static final EntityDataAccessor<Integer> maa$GLOW_RGB = MAAEntityData.GLOW_RGB;

    @Unique
    private static final EntityDataAccessor<Integer> maa$GLOW_END = MAAEntityData.GLOW_END;

    @Unique
    private boolean isWearingGold = false;

    @Unique
    private int damageNumberPos = 0;

    @Override
    public boolean isWearingGold() {
        return isWearingGold;
    }

    @Override
    public void setWearingGold(boolean wearingGold) {
        isWearingGold = wearingGold;
    }

    @Unique
    public int getNextNumberPos() {
        return damageNumberPos++;
    }

    @ModifyConstant(method = "hurt", constant = @Constant(intValue = 100), require=0)
    public int lastHurtTimer(int constant) {
        return 1200;
    }

    @Inject(method = "defineSynchedData", at = @At("RETURN"))
    private void maa$defineKeepOutRain(CallbackInfo ci) {
        ((LivingEntity) (Object) this).getEntityData().define(maa$KEEP_OUT_RAIN, false);
        ((LivingEntity) (Object) this).getEntityData().define(maa$GLOW_RGB, 0);
        ((LivingEntity) (Object) this).getEntityData().define(maa$GLOW_END, 0);
    }
}
