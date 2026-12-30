package net.yorunina.maa.compat.kubejs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashSet;
import java.util.Set;

public final class BlockFilter {
    private interface Test {
        boolean matches(ServerLevel level, BlockPos pos, BlockState state);
    }

    private final Test test;

    private BlockFilter(Test test) {
        this.test = test;
    }

    boolean matches(ServerLevel level, BlockPos pos, BlockState state) {
        return test.matches(level, pos, state);
    }

    public static BlockFilter id(String id) {
        return ids(new String[]{id});
    }

    public static BlockFilter ids(String[] ids) {
        Set<Block> blocks = new HashSet<>();
        for (String id : ids) {
            ResourceLocation key = ResourceLocation.tryParse(id);
            if (key != null && ForgeRegistries.BLOCKS.containsKey(key)) blocks.add(ForgeRegistries.BLOCKS.getValue(key));
        }
        return new BlockFilter((level, pos, state) -> blocks.contains(state.getBlock()));
    }

    public static BlockFilter tag(String id) {
        TagKey<Block> tag = TagKey.create(Registries.BLOCK, new ResourceLocation(id));
        return new BlockFilter((level, pos, state) -> state.is(tag));
    }

    public static BlockFilter property(String name, String value) {
        return new BlockFilter((level, pos, state) -> {
            Property<?> key = state.getBlock().getStateDefinition().getProperty(name);
            return key != null && key.getValue(value).filter(state.getValue(key)::equals).isPresent();
        });
    }

    public static BlockFilter inFrontOf(Entity entity, int depth, int halfWidth) {
        if (depth < 0 || halfWidth < 0) throw new IllegalArgumentException("Negative search extent");
        BlockPos origin = entity.blockPosition();
        int dx = entity.getDirection().getStepX();
        int dz = entity.getDirection().getStepZ();
        return new BlockFilter((level, pos, state) -> {
            int x = pos.getX() - origin.getX();
            int z = pos.getZ() - origin.getZ();
            int forward = x * dx + z * dz;
            return forward >= 0 && forward <= depth && Math.abs(x * dz - z * dx) <= halfWidth;
        });
    }

    public static BlockFilter excluding(Object position) {
        BlockPos excluded = MAAPos.block(position);
        return new BlockFilter((level, pos, state) -> !pos.equals(excluded));
    }

    public static BlockFilter supportsBonemeal() {
        return new BlockFilter((level, pos, state) -> state.getBlock() instanceof BonemealableBlock);
    }

    public static BlockFilter isAir() {
        return new BlockFilter((level, pos, state) -> state.isAir());
    }

    public static BlockFilter hasBlockEntity() {
        return new BlockFilter((level, pos, state) -> state.hasBlockEntity());
    }

    public static BlockFilter bonemealable() {
        return new BlockFilter((level, pos, state) -> state.getBlock() instanceof BonemealableBlock block
                && block.isValidBonemealTarget(level, pos, state, false));
    }

    public static BlockFilter and(BlockFilter... filters) {
        BlockFilter[] terms = filters.clone();
        return new BlockFilter((level, pos, state) -> {
            for (BlockFilter term : terms) if (!term.matches(level, pos, state)) return false;
            return true;
        });
    }

    public static BlockFilter or(BlockFilter... filters) {
        BlockFilter[] terms = filters.clone();
        return new BlockFilter((level, pos, state) -> {
            for (BlockFilter term : terms) if (term.matches(level, pos, state)) return true;
            return false;
        });
    }

    public static BlockFilter not(BlockFilter filter) {
        return new BlockFilter((level, pos, state) -> !filter.matches(level, pos, state));
    }
}
