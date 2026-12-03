package net.yorunina.maa.worldgen;

import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * 把 Tectonic 的一个配置常量换成随水平距离变化的函数。
 *
 * <p>只存在于运行时：Tectonic 在 {@code mapAll} 阶段把常量折叠成叶子节点，这里在同一个阶段
 * 换成自己。因此不参与任何序列化，{@link #codec()} 没有对应的类型。
 * <p>两端取值在构造时就已解析，采样路径只剩一次插值。
 */
public final class DistanceAwareConstant implements DensityFunction {
    private final double originalValue;
    private final double innerValue;

    public DistanceAwareConstant(double originalValue, double innerValue) {
        this.originalValue = originalValue;
        this.innerValue = innerValue;
    }

    @Override
    public double compute(FunctionContext context) {
        double weight = OriginTerrainBias.weight(context.blockX(), context.blockZ());
        if (weight <= 0.0D) {
            return originalValue;
        }
        return originalValue + (innerValue - originalValue) * weight;
    }

    @Override
    public void fillArray(double[] array, ContextProvider provider) {
        // 结果依赖每个采样点的 X/Z，不能像普通常量一样用 Arrays.fill。
        provider.fillAllDirectly(array, this);
    }

    @Override
    public double minValue() {
        return Math.min(originalValue, innerValue);
    }

    @Override
    public double maxValue() {
        return Math.max(originalValue, innerValue);
    }

    /** 叶子节点：必须返回自身，否则 visitor 会回调本方法形成无限递归。 */
    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return this;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        // 只在 Tectonic 的 mapAll 阶段存在，不会进入世界生成数据或存档。
        return null;
    }

    @Override
    public String toString() {
        return "maa:origin_terrain(" + originalValue + "->" + innerValue + ")";
    }
}
