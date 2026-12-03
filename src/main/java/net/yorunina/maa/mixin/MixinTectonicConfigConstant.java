package net.yorunina.maa.mixin;

import com.google.common.collect.MapMaker;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.yorunina.maa.ModpackActuallyAdditions;
import net.yorunina.maa.worldgen.DistanceAwareConstant;
import net.yorunina.maa.worldgen.OriginTerrainBias;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * 让 Tectonic 的配置常量随原点距离变化。
 *
 * <p>Tectonic 在 {@code create} 里把配置值折叠成 {@code ConfigConstant}，原始键名随之丢失，
 * 因此在这里先按实例身份解析出内圈目标值，等 {@code mapAll} 折叠成叶子节点时再换成
 * {@link DistanceAwareConstant}。对象按弱键保存，世界卸载后可以正常回收。
 */
@Pseudo
@Mixin(targets = "dev.worldgen.tectonic.worldgen.densityfunction.ConfigConstant", remap = false)
public abstract class MixinTectonicConfigConstant {
    @Unique
    private static final ConcurrentMap<Object, Double> MAA$TARGETS = new MapMaker().weakKeys().makeMap();

    @Unique
    private static final Set<String> MAA$LOGGED = ConcurrentHashMap.newKeySet();

    @Shadow
    public abstract double value();

    @Inject(method = "create", at = @At("RETURN"))
    private static void maa$captureTarget(String key, CallbackInfoReturnable<Object> cir) {
        // ConfigConstant 本身只保存数值；在这里把 Tectonic 的配置键转换成内圈目标值。
        double target = OriginTerrainBias.innerValue(key);
        if (Double.isNaN(target)) {
            return;
        }
        if (MAA$LOGGED.add(key)) {
            ModpackActuallyAdditions.LOGGER.info("[MAA] Origin terrain bias applies to Tectonic '{}'", key);
        }
        MAA$TARGETS.put(cir.getReturnValue(), target);
    }

    /**
     * 目标方法名是 SRG 名：Tectonic 的包以 SRG 发布，{@code remap = false} 时不参与重映射。
     */
    @Inject(method = "m_207456_", at = @At("HEAD"), cancellable = true)
    private void maa$useDistanceAwareValue(DensityFunction.Visitor visitor, CallbackInfoReturnable<DensityFunction> cir) {
        Double target = MAA$TARGETS.get(this);
        if (target == null) {
            return;
        }
        // mapAll 是 Tectonic 把配置常量折叠成最终叶子节点的时机。
        cir.setReturnValue(visitor.apply(new DistanceAwareConstant(value(), target)));
    }
}
