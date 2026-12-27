package net.yorunina.maa.worldgen;

import com.mojang.serialization.Codec;
import java.util.Optional;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.registries.ForgeRegistries;
import com.ultramega.playershells.PlayerShellsAPI;

public class RogueHuntPavilionFeature extends Feature<NoneFeatureConfiguration> {
    private static final int PAVILION_Y = 64;
    private static final ResourceLocation HARBOR = ResourceLocation.fromNamespaceAndPath("kubejs", "rogue_hunt");
    private static final ResourceLocation SHELL_FORGE_ID = ResourceLocation.fromNamespaceAndPath("playershells", "shell_forge");
    private static final int[][] CORNERS = {{-2, -2}, {-2, 2}, {2, -2}, {2, 2}};

    public RogueHuntPavilionFeature(final Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(final FeaturePlaceContext<NoneFeatureConfiguration> context) {
        final ChunkPos chunkPos = new ChunkPos(context.origin());
        final WorldGenLevel level = context.level();
        if (!HARBOR.equals(level.getLevel().dimension().location())) return false;
        int x = chunkPos.getMinBlockX(), z = chunkPos.getMinBlockZ();
        final HarborLayout district = HarborLayout.district(level.getSeed(), chunkPos.x, chunkPos.z);
        shapeBed(level, x, z, district);
        if (district != null && district.intersects(x, z)) {
            placeTemplate(context, chunkPos, district);
        }
        if (!shouldStamp(chunkPos.x, chunkPos.z)) return true;

        final BlockPos origin = new BlockPos(chunkPos.x * 16 + 8, PAVILION_Y, chunkPos.z * 16 + 8);
        stampFrame(level, origin);
        stampForge(level, origin);
        PlayerShellsAPI.markGateway(level, origin);
        stampLanterns(level, origin);
        return true;
    }

    private static void shapeBed(WorldGenLevel level, int left, int north, HarborLayout site) {
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        long seed = level.getSeed();
        for (int x = left; x < left + 16; x++) {
            for (int z = north; z < north + 16; z++) {
                int top = SaltBed.surface(seed, x, z, site);
                if (!level.getBlockState(pos.set(x, SaltBed.DATUM, z)).is(Blocks.SANDSTONE)) continue;
                for (int y = SaltBed.DATUM; y > top; y--) {
                    level.setBlock(pos.setY(y), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | 16);
                }
                for (int y = SaltBed.DATUM + 1; y < top; y++) {
                    final Block rock = y < 66 ? Blocks.SANDSTONE : y < 69 ? Blocks.TERRACOTTA : Blocks.TUFF;
                    level.setBlock(pos.setY(y), rock.defaultBlockState(), Block.UPDATE_CLIENTS | 16);
                }
                final Block cap = switch (SaltBed.cap(seed, x, z, top)) {
                    case SAND -> Blocks.SANDSTONE;
                    case SALT -> Blocks.CALCITE;
                    case MARL -> Blocks.WHITE_TERRACOTTA;
                    case OCHRE -> Blocks.TERRACOTTA;
                    case LOAM -> Blocks.LIGHT_GRAY_TERRACOTTA;
                    case SLATE -> Blocks.CYAN_TERRACOTTA;
                    case SHALE -> Blocks.ANDESITE;
                    case TUFF -> Blocks.TUFF;
                    case LIME -> Blocks.DIORITE;
                    case REEF -> Blocks.PRISMARINE;
                };
                if (top != SaltBed.DATUM || cap != Blocks.SANDSTONE) {
                    level.setBlock(pos.setY(top), cap.defaultBlockState(), Block.UPDATE_CLIENTS | 16);
                }
            }
        }
    }

    private static HarborLayout huntSiteAt(ServerLevel level, BlockPos pos) {
        return HarborLayout.district(level.getSeed(), pos.getX() >> 4, pos.getZ() >> 4);
    }

    public static String huntSiteWithin(ServerLevel level, BlockPos pos, int radius) {
        if (!HARBOR.equals(level.dimension().location())) return "";
        final HarborLayout site = huntSiteAt(level, pos);
        return site == null ? "" : site.typeWithin(pos.getX(), pos.getZ(), radius);
    }

    public static String huntAddress(ServerLevel level, BlockPos pos) {
        final HarborLayout site = huntSiteAt(level, pos);
        return site == null ? "" : site.address(pos.getX(), pos.getZ());
    }

    private static boolean placeTemplate(FeaturePlaceContext<NoneFeatureConfiguration> context, ChunkPos chunk,
                                         HarborLayout site) {
        final WorldGenLevel level = context.level();
        final boolean landmark = site.radius() == 40;
        final String path = (landmark ? "hunt/sites/" : "hunt/") + site.template();
        final ResourceLocation key = ResourceLocation.fromNamespaceAndPath("kubejs", path);
        final Optional<StructureTemplate> template = level.getLevel().getStructureManager().get(key);
        if (template.isEmpty()) return false;
        final BoundingBox clip = new BoundingBox(chunk.getMinBlockX(), 60, chunk.getMinBlockZ(),
            chunk.getMaxBlockX(), 110, chunk.getMaxBlockZ());
        final StructurePlaceSettings settings = new StructurePlaceSettings().setBoundingBox(clip).setKnownShape(true).setIgnoreEntities(true);
        final BlockPos pos = new BlockPos(site.x() - site.radius(), landmark ? 60 : 63, site.z() - site.radius());
        return template.get().placeInWorld(level, pos, pos, settings, context.random(), Block.UPDATE_CLIENTS | 16);
    }

    private static boolean shouldStamp(final int chunkX, final int chunkZ) {
        return chunkX == 0 && chunkZ == 0;
    }

    private static void stampFrame(final WorldGenLevel level, final BlockPos origin) {
        final int ox = origin.getX();
        final int oy = origin.getY();
        final int oz = origin.getZ();
        final BlockState sandstone = Blocks.SANDSTONE.defaultBlockState();
        final BlockState slab = Blocks.SANDSTONE_SLAB.defaultBlockState();

        for (final int[] corner : CORNERS) {
            for (int dy = 0; dy <= 2; dy++) {
                setBlock(level, new BlockPos(ox + corner[0], oy + dy, oz + corner[1]), sandstone);
            }
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }
                setBlock(level, new BlockPos(ox + dx, oy + 3, oz + dz), slab);
            }
        }
    }

    private static void stampForge(final WorldGenLevel level, final BlockPos origin) {
        final Block forge = ForgeRegistries.BLOCKS.getValue(SHELL_FORGE_ID);
        if (forge == null) {
            return;
        }
        BlockState lower = forge.defaultBlockState();
        if (lower.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            lower = lower.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        }
        if (lower.hasProperty(BlockStateProperties.OPEN)) {
            lower = lower.setValue(BlockStateProperties.OPEN, false);
        }
        BlockState upper = lower;
        if (lower.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
            lower = lower.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER);
            upper = lower.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER);
        }
        level.setBlock(origin, lower, Block.UPDATE_CLIENTS);
        level.setBlock(origin.above(), upper, Block.UPDATE_ALL);
    }

    private static void stampLanterns(final WorldGenLevel level, final BlockPos origin) {
        final int ox = origin.getX();
        final int oy = origin.getY();
        final int oz = origin.getZ();
        final BlockState standing = Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, false);
        final BlockState hanging = Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true);
        for (final int[] corner : CORNERS) {
            setBlock(level, new BlockPos(ox + corner[0], oy + 4, oz + corner[1]), standing);
        }
        setBlock(level, new BlockPos(ox, oy + 2, oz + 2), hanging);
    }

    private static void setBlock(final WorldGenLevel level, final BlockPos pos, final BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_CLIENTS);
    }
}
