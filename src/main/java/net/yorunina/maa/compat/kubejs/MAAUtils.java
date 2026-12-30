package net.yorunina.maa.compat.kubejs;


import brightspark.asynclocator.AsyncLocator;
import com.github.L_Ender.cataclysm.capabilities.TidalTentacleCapability;
import com.github.L_Ender.cataclysm.entity.projectile.Tidal_Tentacle_Entity;
import com.github.L_Ender.cataclysm.entity.util.TidalTentacleUtil;
import com.github.L_Ender.cataclysm.init.ModCapabilities;
import com.github.L_Ender.cataclysm.init.ModEntities;
import com.mojang.datafixers.util.Function3;
import com.simibubi.create.content.kinetics.saw.TreeCutter;
import dev.ftb.mods.ftbquests.events.QuestProgressEventData;
import dev.ftb.mods.ftbquests.net.ObjectCompletedMessage;
import dev.ftb.mods.ftbquests.quest.*;
import dev.ftb.mods.ftbquests.quest.task.Task;
import dev.ftb.mods.ftbquests.util.ProgressChange;

import net.createmod.catnip.math.VecHelper;
import net.mehvahdjukaar.dummmmmmy.common.CritRecord;
import net.mehvahdjukaar.dummmmmmy.network.ClientBoundDamageNumberMessage;
import net.mehvahdjukaar.dummmmmmy.network.NetworkHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.yorunina.maa.entity.GroundToolEntity;
import net.yorunina.maa.glow.MAAGlow;
import net.yorunina.maa.mixin.accessor.DrinkBlockItemAccessor;
import net.yorunina.maa.networks.SyncEternalWinterMessage;
import net.yorunina.maa.networks.SyncRepeatTaskCompletedMessage;
import net.yorunina.maa.tasks.KubeTask;
import net.yorunina.maa.tasks.TasksRegistry;
import net.yorunina.maa.utils.BiomeSearcher;
import net.yorunina.maa.utils.VeinSearcher;

import java.util.*;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;


public class MAAUtils {
    public static final MAAUtils INSTANCE = new MAAUtils();
    public boolean eternalWinterEnabled = false;
    public float globalTemperature = -10;

    public static final BiomeSearcher BIOME_SEARCHER = new BiomeSearcher();
    public static final VeinSearcher VEIN_SEARCHER = new VeinSearcher();

    private MAAUtils() {
    }

    public void resetInstance() {
        eternalWinterEnabled = false;
        globalTemperature = -10;
    }

    public void resetPlayerTaskProgress(Player player) {
        if (player == null) return;
        TeamData teamData = ServerQuestFile.INSTANCE.getOrCreateTeamData(player);
        ProgressChange change = new ProgressChange(ServerQuestFile.INSTANCE, teamData.getFile(), player.getUUID());
        change.setReset(true);
        change.maybeForceProgress(teamData.getTeamId());
    }

    public TeamData getPlayerTeamData(ServerPlayer player) {
        return ServerQuestFile.INSTANCE.getOrCreateTeamData(player);
    }

    public void resetServerTaskProgress(MinecraftServer server) {
        ServerQuestFile.INSTANCE.getAllTeamData().forEach(teamData -> {
            ProgressChange change = new ProgressChange(ServerQuestFile.INSTANCE, teamData.getFile(), teamData.getTeamId());
            change.setReset(true);
            change.maybeForceProgress(teamData.getTeamId());
        });
    }

    public void onKubeTaskFinish(String taskId, ServerPlayer player, Function3<KubeTask, ServerPlayer, TeamData, Void> consumer) {
        TasksRegistry.getInstance().onKubeTaskFinish(Collections.singletonList(taskId), player, consumer);
    }

    public void onKubeTasksFinish(List<String> taskIds, ServerPlayer player, Function3<KubeTask, ServerPlayer, TeamData, Void> consumer) {
        TasksRegistry.getInstance().onKubeTaskFinish(taskIds, player, consumer);
    }



    public void setGlobalTemperature(float temperature) {
        globalTemperature = temperature;
    }

    public float getGlobalTemperature() {
        return globalTemperature;
    }

    public void setEternalWinterEnabled(MinecraftServer server, boolean enabled) {
        eternalWinterEnabled = enabled;
        new SyncEternalWinterMessage(enabled).sendToAll(server);
    }

    public void syncEternalWinterToPlayer(ServerPlayer player) {
        new SyncEternalWinterMessage(eternalWinterEnabled).sendTo(player);
    }

    public boolean shouldSnowContinuously() {
        return eternalWinterEnabled;
    }

    public String getChapterIdString(Chapter chapter) {
        return Long.toString(chapter.getId(), 16);
    }

    public void setTeamTaskCompleted(TeamData teamData, String taskId) {
        teamData.setCompleted(Long.parseLong(taskId, 16), new Date());
    }

    public Task getTaskByTeamData(TeamData teamData, String taskId) {
        return teamData.getFile().getTask(Long.parseLong(taskId, 16));
    }


    public int repairPlayerItems(Player player, int remainingExp, int initialValue) {
        Map.Entry<EquipmentSlot, ItemStack> entry = EnchantmentHelper.getRandomItemWith(Enchantments.MENDING, player, ItemStack::isDamaged);
        if (entry != null) {
            ItemStack itemstack = entry.getValue();
            int i = Math.min((int) (initialValue * itemstack.getXpRepairRatio()), itemstack.getDamageValue());
            itemstack.setDamageValue(itemstack.getDamageValue() - i);
            int j = remainingExp - i / 2;
            return j > 0 ? this.repairPlayerItems(player, j, initialValue) : 0;
        } else {
            return remainingExp;
        }
    }

    public void sendClientRepeatTaskCompleted(TeamData teamData, String taskId) {
        new ObjectCompletedMessage(teamData.getTeamId(), Long.parseLong(taskId, 16)).sendTo(teamData.getOnlineMembers());
    }

    public void sendClientRepeatTaskClaimed(TeamData teamData, UUID playerId, String rewardId) {
        new SyncRepeatTaskCompletedMessage(teamData.getTeamId(), playerId, Long.parseLong(rewardId, 16)).sendTo(teamData.getOnlineMembers());
    }

    public Optional<HolderSet<Structure>> getStructureHolderSet(MinecraftServer server, ResourceLocation structureId) {
        return server.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(ResourceKey.create(Registries.STRUCTURE, structureId)).map(HolderSet::direct);
    }

    /** For a single, guaranteed structure per random-spread region, not mixed or sparse sets.
     *  Call on the server thread; the callback receives null on a miss or timeout. */
    public void locateNearestRandomSpread(ServerLevel level, ResourceLocation id, Vec3 origin, Consumer<BlockPos> callback) {
        var structures = getStructureHolderSet(level.getServer(), id).orElse(null);
        if (structures == null || !level.structureManager().shouldGenerateStructures()) {
            callback.accept(null);
            return;
        }
        var state = level.getChunkSource().getGeneratorState();
        var placements = state.getPlacementsForStructure(structures.get(0));
        if (placements.size() != 1 || !(placements.get(0) instanceof RandomSpreadStructurePlacement spread)) {
            callback.accept(null);
            return;
        }
        BlockPos nearest = nearestSpreadCandidate(spread, state.getLevelSeed(), origin);
        try {
            // Validate just this region. A wider vanilla search can prefer a more distant entrance.
            AsyncLocator.locate(level, structures, nearest, 0, false).completableFuture()
                    .completeOnTimeout(null, 30, TimeUnit.SECONDS)
                    .whenCompleteAsync((result, error) -> callback.accept(result == null ? null : result.getFirst()), level.getServer());
        } catch (RejectedExecutionException unavailable) {
            callback.accept(null);
        }
    }

    private static BlockPos nearestSpreadCandidate(RandomSpreadStructurePlacement spread, long seed, Vec3 origin) {
        int x = SectionPos.blockToSectionCoord(origin.x);
        int z = SectionPos.blockToSectionCoord(origin.z);
        int step = spread.spacing();
        double best = Double.POSITIVE_INFINITY;
        BlockPos nearest = null;
        for (int i = -2; i <= 2; i++) {
            for (int j = -2; j <= 2; j++) {
                var chunk = spread.getPotentialStructureChunk(seed, x + i * step, z + j * step);
                BlockPos pos = spread.getLocatePos(chunk);
                double dx = pos.getX() + 0.5 - origin.x;
                double dz = pos.getZ() + 0.5 - origin.z;
                double distance = dx * dx + dz * dz;
                if (distance < best) {
                    nearest = pos;
                    best = distance;
                }
            }
        }
        return nearest;
    }

    public BlockPos worldgenSurface(ServerLevel level, BlockPos pos) {
        var source = level.getChunkSource();
        return pos.atY(source.getGenerator().getBaseHeight(pos.getX(), pos.getZ(), Heightmap.Types.WORLD_SURFACE_WG,
                level, source.randomState()));
    }

    public void setChapterCompleted(TeamData teamData, Quest quest) {
        Collection<ServerPlayer> onlineMembers = teamData.getOnlineMembers();
        Collection<ServerPlayer> notifiedPlayers;
        if (!quest.getChapter().isAlwaysInvisible() && QuestObjectBase.shouldSendNotifications()) {
            notifiedPlayers = onlineMembers;
        } else {
            notifiedPlayers = List.of();
        }
        QuestProgressEventData<Quest> progressEvent = new QuestProgressEventData<>(new Date(), teamData, quest, onlineMembers, notifiedPlayers);
        if (quest.getChapter() != null) {
            quest.getChapter().onCompleted(progressEvent);
        }
    }

    public UUID searchBiomeAsync(ServerLevel level, ResourceLocation targetBiome, BlockPos center, int maxRadius, Consumer<BlockPos> callback) {
        return BIOME_SEARCHER.searchAsync(level, targetBiome, center, maxRadius, callback);
    }

    public UUID searchVeinAsync(ServerLevel level, ResourceLocation targetVein, BlockPos center, int maxRadius, Consumer<BlockPos> callback) {
        return VEIN_SEARCHER.searchAsync(level, targetVein, center, maxRadius, callback);
    }

    public void shutdownAllSearchers() {
        BiomeSearcher.shutdown();
        VeinSearcher.shutdown();
    }

    public void setBiomeInArea(ServerLevel level, AABB area, ResourceLocation biomeId) {
        if (level == null || area == null || biomeId == null) {
            return;
        }

        ResourceKey<Biome> biomeKey = ResourceKey.create(Registries.BIOME, biomeId);
        Holder<Biome> biomeHolder = level.registryAccess()
                .registryOrThrow(Registries.BIOME)
                .getHolder(biomeKey)
                .orElse(null);

        if (biomeHolder == null) {
            return;
        }

        int minX = (int) area.minX;
        int minY = (int) area.minY;
        int minZ = (int) area.minZ;
        int maxX = (int) area.maxX;
        int maxY = (int) area.maxY;
        int maxZ = (int) area.maxZ;

        List<ChunkAccess> affectedChunks = new ArrayList<>();
        int minChunkX = minX >> 4;
        int maxChunkX = maxX >> 4;
        int minChunkZ = minZ >> 4;
        int maxChunkZ = maxZ >> 4;

        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                LevelChunk chunk = level.getChunk(cx, cz);
                affectedChunks.add(chunk);

                int chunkMinX = cx << 4;
                int chunkMinZ = cz << 4;
                int startX = Math.max(minX, chunkMinX);
                int endX = Math.min(maxX, chunkMinX + 15);
                int startZ = Math.max(minZ, chunkMinZ);
                int endZ = Math.min(maxZ, chunkMinZ + 15);

                for (int y = minY; y <= maxY; y++) {
                    if (y < level.getMinBuildHeight() || y >= level.getMaxBuildHeight()) continue;
                    int sectionIndex = chunk.getSectionIndex(y);
                    LevelChunkSection section = chunk.getSection(sectionIndex);
                    if (section == null) continue;

                    for (int x = startX; x <= endX; x++) {
                        for (int z = startZ; z <= endZ; z++) {
                            setBiomeInSection(section, (x & 15) >> 2, (y & 15) >> 2, (z & 15) >> 2, biomeHolder);
                        }
                    }
                }
            }
        }

        level.getChunkSource().chunkMap.resendBiomesForChunks(affectedChunks);
    }

    @SuppressWarnings("unchecked")
    private void setBiomeInSection(LevelChunkSection section, int x, int y, int z, Holder<Biome> biomeHolder) {
        PalettedContainerRO<Holder<Biome>> biomes = section.getBiomes();
        if (biomes instanceof PalettedContainer<Holder<Biome>> writableBiomes) {
            writableBiomes.getAndSet(x, y, z, biomeHolder);
        }
    }

    public Potion getPotionByTag(CompoundTag tag) {
        return PotionUtils.getPotion(tag);
    }

    public void tryToChopTree(Level level, BlockPos spawnPos, BlockPos breakingPos, BlockState blockState) {
        if (!blockState.is(BlockTags.LOGS)) return;
        TreeCutter.findTree(level, breakingPos, blockState)
                .destroyBlocks(level, null, (pPos, pStack) -> {
                    Vec3 dropPos = VecHelper.getCenterOf(pPos);
                    ItemEntity entity = new ItemEntity(level, dropPos.x, dropPos.y, dropPos.z, pStack);
                    level.addFreshEntity(entity);
                });
    }

    public MobEffectInstance calculateEffectForQuality(ItemStack itemStack, int quality) {
        if (itemStack.getItem() instanceof DrinkBlockItemAccessor drinkBlockItem) {
            return drinkBlockItem.calculateEffect(quality);
        }
        return null;
    }

    public boolean launchTendonsAt(LivingEntity playerIn, Entity closestValid) {
        Level worldIn = playerIn.level();
        TidalTentacleCapability.ITentacleCapability tentacleCapability = ModCapabilities.getCapability(playerIn, ModCapabilities.TENTACLE_CAPABILITY);
        if (tentacleCapability != null && TidalTentacleUtil.canLaunchTentacles(worldIn, playerIn)) {
            TidalTentacleUtil.retractFarTentacles(worldIn, playerIn);
            if (!worldIn.isClientSide && closestValid != null) {
                Tidal_Tentacle_Entity segment = (Tidal_Tentacle_Entity) ((EntityType) ModEntities.TIDAL_TENTACLE.get()).create(worldIn);
                segment.copyPosition(playerIn);
                worldIn.addFreshEntity(segment);
                segment.setCreatorEntityUUID(playerIn.getUUID());
                segment.setFromEntityID(playerIn.getId());
                segment.setToEntityID(closestValid.getId());
                segment.copyPosition(playerIn);
                segment.setProgress(0.0F);
                TidalTentacleUtil.setLastTentacle(playerIn, segment);
                return true;
            }
        }
        return false;
    }

    public void spawnDamageNumber(ServerPlayer player, LivingEntity target, DamageSource source, float amount, CritRecord critRecord) {
        NetworkHandler.CHANNEL.sendToClientPlayer(player, new ClientBoundDamageNumberMessage(target, amount, source, critRecord));
    }

    public Entity getEntityById(Level level, int entityId) {
        return level.getEntity(entityId);
    }

    public Entity getEntityByUUID(ServerLevel level, UUID uuid){
        return level.getEntities().get(uuid);
    }

    public GroundToolEntity spawnGroundTool(ServerLevel level, ItemStack stack, BlockPos supportPos, float yaw) {
        return GroundToolEntity.spawn(level, stack, supportPos, yaw);
    }

    public GroundToolEntity spawnGroundTool(ServerLevel level, ItemStack stack, BlockPos supportPos,
                                             float yaw, float pitch, float roll) {
        return GroundToolEntity.spawn(level, stack, supportPos, yaw, pitch, roll);
    }

    /**
     * 在指定支撑方块上创建一个保存 Tetra 工具的地面实体。
     *
     * @param level 服务端维度
     * @param stack 单件 Tetra 模块化工具；方法不会修改这个 ItemStack
     * @param supportPos 实体下方的支撑方块
     * @param yaw 工具的水平旋转角度
     * @param pitch 工具绕 X 轴的倾角
     * @param roll 工具绕 Z 轴的翻转角
     * @param scale 模型缩放倍数，必须大于零
     * @param offsetY 模型中心相对支撑面偏移的格数，正值向上
     * @return 创建成功的实体；参数无效或支撑不稳时返回 null
     */
    public GroundToolEntity spawnGroundTool(ServerLevel level, ItemStack stack, BlockPos supportPos,
                                             float yaw, float pitch, float roll, float scale, float offsetY) {
        return GroundToolEntity.spawn(level, stack, supportPos, yaw, pitch, roll, scale, offsetY);
    }

    /**
     * 在指定支撑方块上创建一个保存 Tetra 工具的地面实体，默认朝向为 0 度。
     */
    public GroundToolEntity spawnGroundTool(ServerLevel level, ItemStack stack, BlockPos supportPos) {
        return spawnGroundTool(level, stack, supportPos, 0.0F);
    }

    /**
     * 在指定坐标对应的支撑方块上创建一个保存 Tetra 工具的地面实体。
     * 坐标会向下取整为方块坐标，方法不会修改传入的 ItemStack。
     */
    public GroundToolEntity spawnGroundToolAt(ServerLevel level, ItemStack stack, double x, double y, double z, float yaw) {
        return spawnGroundTool(level, stack, BlockPos.containing(x, y, z), yaw);
    }

    public GroundToolEntity spawnGroundToolAt(ServerLevel level, ItemStack stack, double x, double y, double z,
                                               float yaw, float pitch, float roll) {
        return spawnGroundTool(level, stack, BlockPos.containing(x, y, z), yaw, pitch, roll);
    }

    public GroundToolEntity spawnGroundToolAt(ServerLevel level, ItemStack stack, double x, double y, double z,
                                               float yaw, float pitch, float roll, float scale, float offsetY) {
        return spawnGroundTool(level, stack, BlockPos.containing(x, y, z), yaw, pitch, roll, scale, offsetY);
    }

    /**
     * 在指定坐标对应的支撑方块上创建一个保存 Tetra 工具的地面实体，默认朝向为 0 度。
     */
    public GroundToolEntity spawnGroundToolAt(ServerLevel level, ItemStack stack, double x, double y, double z) {
        return spawnGroundToolAt(level, stack, x, y, z, 0.0F);
    }

    public void updateAttributeModifier(AttributeInstance attribute, UUID id, String name, double amount, AttributeModifier.Operation operation) {
        AttributeModifier current = attribute.getModifier(id);
        if (current != null) {
            if (current.getAmount() == amount && current.getOperation() == operation && current.getName().equals(name)) return;
            attribute.removeModifier(id);
        }
        attribute.addPermanentModifier(new AttributeModifier(id, name, amount, operation));
    }

    /** 按实体当前碰撞箱检查落点，只探测已加载区块。需要支撑时再向下试探 0.05 格。 */
    public boolean canTeleportTo(Entity entity, double x, double y, double z, boolean requireSupport) {
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) return false;
        Level level = entity.level();
        AABB box = entity.getBoundingBox().move(x - entity.getX(), y - entity.getY(), z - entity.getZ());
        if (box.minY - 0.05 < level.getMinBuildHeight() || box.maxY + 0.05 > level.getMaxBuildHeight()) return false;
        var border = level.getWorldBorder();
        if (box.minX < border.getMinX() || box.maxX > border.getMaxX()
                || box.minZ < border.getMinZ() || box.maxZ > border.getMaxZ()) return false;
        if (!level.hasChunksAt(Mth.floor(box.minX), Mth.floor(box.minZ),
                Mth.floor(box.maxX - 0.00001), Mth.floor(box.maxZ - 0.00001))) return false;
        return level.noCollision(entity, box) && (!requireSupport || !level.noCollision(entity, box.move(0, -0.05, 0)));
    }

    /** 先试原高度，再依次试本格和下方一格的碰撞顶面（如半砖）。无支撑落点时返回 null。 */
    public Vec3 findSupportedLanding(Entity entity, double x, double y, double z) {
        if (canTeleportTo(entity, x, y, z, true)) return new Vec3(x, y, z);
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) return null;
        Level level = entity.level();
        BlockPos base = BlockPos.containing(x, y, z);
        if (!level.hasChunkAt(base)) return null;
        for (int offset = 0; offset <= 1; offset++) {
            BlockPos pos = base.below(offset);
            if (level.isOutsideBuildHeight(pos)) continue;
            var shape = level.getBlockState(pos).getCollisionShape(level, pos);
            if (shape.isEmpty()) continue;
            double top = pos.getY() + shape.max(Direction.Axis.Y);
            if (canTeleportTo(entity, x, top, z, true)) return new Vec3(x, top, z);
        }
        return null;
    }

    /**
     * 在中心附近寻找一个可站立并容纳指定高度空间的落点。
     *
     * @param level  目标维度
     * @param x      中心 X
     * @param y      中心 Y
     * @param z      中心 Z
     * @param radius 水平搜索半径
     * @param height 需要保留的垂直空间
     * @return 命中的落点；找不到时返回 null
     */
    public BlockPos findSafeSpawnPos(ServerLevel level, double x, double y, double z, int radius, int height) {
        BlockPos center = BlockPos.containing(x, y, z);
        for (int distance = 0; distance <= radius; distance++) {
            for (int dx = -distance; dx <= distance; dx++) {
                for (int dz = -distance; dz <= distance; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != distance) continue;
                    for (int dy = 0; dy <= SAFE_SPAWN_VERTICAL_RANGE; dy++) {
                        BlockPos above = trySafeSpawnPos(level, center.offset(dx, dy, dz), height);
                        if (above != null) return above;
                        if (dy == 0) continue;
                        BlockPos below = trySafeSpawnPos(level, center.offset(dx, -dy, dz), height);
                        if (below != null) return below;
                    }
                }
            }
        }
        return null;
    }

    private BlockPos trySafeSpawnPos(ServerLevel level, BlockPos pos, int height) {
        if (!level.hasChunkAt(pos)) return null;
        BlockPos groundPos = pos.below();
        BlockState ground = level.getBlockState(groundPos);
        if (ground.getCollisionShape(level, groundPos).isEmpty()) return null;
        if (!ground.getFluidState().isEmpty()) return null;
        for (int i = 0; i < height; i++) {
            BlockPos space = pos.above(i);
            BlockState state = level.getBlockState(space);
            if (!state.getCollisionShape(level, space).isEmpty()) return null;
            if (!state.getFluidState().isEmpty()) return null;
        }
        return pos;
    }

    private static final int ARENA_CHUNK_RADIUS = 2;
    private static final int SAFE_SPAWN_VERTICAL_RANGE = 8;

    /**
     * 给实体设置描边颜色。
     *
     * @param entity  目标实体（仅生物实体支持描边）
     * @param rgb     24 位 RGB，例如 0xFF3B30
     * @param seconds 持续秒数，<= 0 表示永久
     */
    public void setGlowColor(Entity entity, int rgb, int seconds) {
        MAAGlow.set(entity, rgb, seconds);
    }

    public void clearGlowColor(Entity entity) {
        MAAGlow.clear(entity);
    }

    /** 当前有效描边颜色（RGB）；未设置或已过期返回 0。 */
    public int getGlowColor(Entity entity) {
        return MAAGlow.getActiveRgb(entity);
    }

    public void forceLoadArena(ServerLevel level) {
        setArenaForced(level, true);
    }

    public void unloadArena(ServerLevel level) {
        setArenaForced(level, false);
    }

    private void setArenaForced(ServerLevel level, boolean forced) {
        for (int x = -ARENA_CHUNK_RADIUS; x <= ARENA_CHUNK_RADIUS; x++) {
            for (int z = -ARENA_CHUNK_RADIUS; z <= ARENA_CHUNK_RADIUS; z++) {
                level.setChunkForced(x, z, forced);
            }
        }
    }
}
