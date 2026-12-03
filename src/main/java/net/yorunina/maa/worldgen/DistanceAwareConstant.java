package net.yorunina.maa.worldgen;

import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * 把 Tectonic 的一个配置常量换成随水平距离变化的函数。
 *
 * <p>只存在于运行时：Tectonic 在 {@code mapAll} 阶段把常量折叠成叶子节点，这里在同一个阶段
 * 换成自己。因此不参与任何序列化，{@link #codec()} 没有对应的类型。
 */
public final class DistanceAwareConstant implements DensityFunction {
    private final String knob;
    private final double originalValue;

    public DistanceAwareConstant(String knob, double originalValue) {
        this.knob = knob;
        this.originalValue = originalValue;
    }

    @Override
    public double compute(FunctionContext context) {
        return SpawnZone.compute(knob, originalValue, context.blockX(), context.blockZ());
    }

    @Override
    public void fillArray(double[] array, ContextProvider provider) {
        provider.fillAllDirectly(array, this);
    }

    @Override
    public double minValue() {
        return SpawnZone.minValue(knob, originalValue);
    }

    @Override
    public double maxValue() {
        return SpawnZone.maxValue(knob, originalValue);
    }

    /** 叶子节点：必须返回自身，否则 visitor 会回调本方法形成无限递归。 */
    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return this;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return null;
    }

    @Override
    public String toString() {
        return "maa:spawn_zone(" + knob + "=" + originalValue + ")";
    }
}
