package net.yorunina.maa.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.network.NetworkHooks;
import net.yorunina.maa.registry.MAAEntities;
import se.mickelus.tetra.items.modular.IModularItem;

public class GroundToolEntity extends Entity {
    private static final String ITEM_TAG = "Item";
    private static final String PITCH_TAG = "ToolPitch";
    private static final String ROLL_TAG = "ToolRoll";
    private static final String SCALE_TAG = "ToolScale";
    private static final String OFFSET_Y_TAG = "ToolOffsetY";
    private static final float DEFAULT_PITCH = 8.0F;
    private static final float DEFAULT_SCALE = 0.6F;
    private static final float DEFAULT_OFFSET_Y = 0.0F;
    private static final EntityDataAccessor<ItemStack> DATA_ITEM =
            SynchedEntityData.defineId(GroundToolEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Float> DATA_PITCH =
            SynchedEntityData.defineId(GroundToolEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_ROLL =
            SynchedEntityData.defineId(GroundToolEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_SCALE =
            SynchedEntityData.defineId(GroundToolEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_OFFSET_Y =
            SynchedEntityData.defineId(GroundToolEntity.class, EntityDataSerializers.FLOAT);

    public GroundToolEntity(EntityType<? extends GroundToolEntity> entityType, Level level) {
        super(entityType, level);
        setNoGravity(true);
    }

    public static GroundToolEntity spawn(ServerLevel level, ItemStack stack, BlockPos supportPos, float yaw) {
        CompoundTag tag = stack.getTag();
        if (tag == null) return spawn(level, stack, supportPos, yaw, DEFAULT_PITCH, 0.0F);

        float offsetY;
        int side = level.random.nextBoolean() ? 1 : -1;
        if (tag.contains("sword/blade")) {
            offsetY = switch (tag.getString("sword/blade")) {
                case "sword/basic_blade", "sword/heavy_blade" -> 0.34F;
                case "sword/short_blade" -> 0.21F;
                default -> 0.26F;
            };
        } else if (tag.contains("double/head_left") || tag.contains("double/head_right")) {
            String left = tag.getString("double/head_left");
            String right = tag.getString("double/head_right");
            if (left.isEmpty() || left.equals("double/butt_left")) side = -1;
            if (right.isEmpty() || right.equals("double/butt_right")) side = 1;
            String head = side > 0 ? left : right;
            offsetY = head.startsWith("double/basic_pickaxe_") ? 0.18F : 0.24F;
        } else if (tag.contains("single/head")) {
            offsetY = tag.getString("single/head").equals("single/basic_shovel") ? 0.27F : 0.20F;
        } else {
            return spawn(level, stack, supportPos, yaw, DEFAULT_PITCH, 0.0F);
        }

        float pitch = level.random.nextFloat() * 22.0F - 11.0F;
        float roll = 135.0F + side * (8.0F + level.random.nextFloat() * 16.0F);
        return spawn(level, stack, supportPos, yaw, pitch, roll, DEFAULT_SCALE, offsetY);
    }

    public static GroundToolEntity spawn(ServerLevel level, ItemStack stack, BlockPos supportPos,
                                         float yaw, float pitch, float roll) {
        return spawn(level, stack, supportPos, yaw, pitch, roll, DEFAULT_SCALE, DEFAULT_OFFSET_Y);
    }

    public static GroundToolEntity spawn(ServerLevel level, ItemStack stack, BlockPos supportPos,
                                         float yaw, float pitch, float roll, float scale, float offsetY) {
        if (!validScale(scale) || !Float.isFinite(offsetY)) {
            return null;
        }
        if (stack.isEmpty() || stack.getCount() != 1 || !(stack.getItem() instanceof IModularItem)) {
            return null;
        }
        if (!level.getBlockState(supportPos).isFaceSturdy(level, supportPos, Direction.UP)) {
            return null;
        }

        GroundToolEntity entity = new GroundToolEntity(MAAEntities.GROUND_TOOL.get(), level);
        entity.setPos(supportPos.getX() + 0.5D, supportPos.getY() + 1.0D, supportPos.getZ() + 0.5D);
        entity.setToolRotation(yaw, pitch, roll);
        entity.setToolScale(scale);
        entity.setToolOffsetY(offsetY);
        entity.setItemStack(stack);
        if (!level.addFreshEntity(entity)) {
            return null;
        }
        return entity;
    }

    public ItemStack getItemStack() {
        return entityData.get(DATA_ITEM);
    }

    public float getToolPitch() {
        return entityData.get(DATA_PITCH);
    }

    public float getToolRoll() {
        return entityData.get(DATA_ROLL);
    }

    public void setToolRotation(float yaw, float pitch, float roll) {
        setYRot(yaw);
        setYHeadRot(yaw);
        setXRot(pitch);
        entityData.set(DATA_PITCH, pitch);
        entityData.set(DATA_ROLL, roll);
    }

    private static boolean validScale(float scale) {
        return Float.isFinite(scale) && scale > 0.0F;
    }

    public float getToolScale() {
        return entityData.get(DATA_SCALE);
    }

    public void setToolScale(float scale) {
        if (validScale(scale)) entityData.set(DATA_SCALE, scale);
    }

    public float getToolOffsetY() {
        return entityData.get(DATA_OFFSET_Y);
    }

    public void setToolOffsetY(float offsetY) {
        if (Float.isFinite(offsetY)) entityData.set(DATA_OFFSET_Y, offsetY);
    }

    private void setItemStack(ItemStack stack) {
        entityData.set(DATA_ITEM, stack.copy());
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(DATA_ITEM, ItemStack.EMPTY);
        entityData.define(DATA_PITCH, DEFAULT_PITCH);
        entityData.define(DATA_ROLL, 0.0F);
        entityData.define(DATA_SCALE, DEFAULT_SCALE);
        entityData.define(DATA_OFFSET_Y, DEFAULT_OFFSET_Y);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setItemStack(tag.contains(ITEM_TAG, CompoundTag.TAG_COMPOUND)
                ? ItemStack.of(tag.getCompound(ITEM_TAG))
                : ItemStack.EMPTY);
        setToolRotation(getYRot(),
                tag.contains(PITCH_TAG, CompoundTag.TAG_FLOAT) ? tag.getFloat(PITCH_TAG) : DEFAULT_PITCH,
                tag.getFloat(ROLL_TAG));
        float scale = tag.getFloat(SCALE_TAG);
        float offsetY = tag.getFloat(OFFSET_Y_TAG);
        setToolScale(validScale(scale) ? scale : DEFAULT_SCALE);
        setToolOffsetY(Float.isFinite(offsetY) ? offsetY : DEFAULT_OFFSET_Y);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        ItemStack stack = getItemStack();
        if (!stack.isEmpty()) {
            tag.put(ITEM_TAG, stack.save(new CompoundTag()));
        }
        tag.putFloat(PITCH_TAG, getToolPitch());
        tag.putFloat(ROLL_TAG, getToolRoll());
        tag.putFloat(SCALE_TAG, getToolScale());
        tag.putFloat(OFFSET_Y_TAG, getToolOffsetY());
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || tickCount % 5 != 0) {
            return;
        }
        if (getItemStack().isEmpty()) {
            discard();
            return;
        }

        BlockPos supportPos = blockPosition().below();
        if (!level().getBlockState(supportPos).isFaceSturdy(level(), supportPos, Direction.UP)) {
            dropAndDiscard();
        }
    }

    private void dropAndDiscard() {
        ItemStack stack = getItemStack();
        setItemStack(ItemStack.EMPTY);
        if (!stack.isEmpty()) {
            level().addFreshEntity(new ItemEntity(level(), getX(), getY(), getZ(), stack));
        }
        discard();
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (level().isClientSide) {
            return InteractionResult.SUCCESS;
        }

        ItemStack stack = getItemStack();
        if (stack.isEmpty()) {
            discard();
            return InteractionResult.CONSUME;
        }

        ItemStack returned = stack.copy();
        if (player.getMainHandItem().isEmpty()) {
            player.setItemInHand(InteractionHand.MAIN_HAND, returned);
        } else if (!player.addItem(returned) && !returned.isEmpty()) {
            player.drop(returned, false);
        }
        setItemStack(ItemStack.EMPTY);
        discard();
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}