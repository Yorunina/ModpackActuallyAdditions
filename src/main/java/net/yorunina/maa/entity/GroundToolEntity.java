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
    private static final EntityDataAccessor<ItemStack> DATA_ITEM =
            SynchedEntityData.defineId(GroundToolEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Float> DATA_PITCH =
            SynchedEntityData.defineId(GroundToolEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_ROLL =
            SynchedEntityData.defineId(GroundToolEntity.class, EntityDataSerializers.FLOAT);

    public GroundToolEntity(EntityType<? extends GroundToolEntity> entityType, Level level) {
        super(entityType, level);
        setNoGravity(true);
    }

    public static GroundToolEntity spawn(ServerLevel level, ItemStack stack, BlockPos supportPos, float yaw) {
        return spawn(level, stack, supportPos, yaw, 8.0F, 0.0F);
    }

    public static GroundToolEntity spawn(ServerLevel level, ItemStack stack, BlockPos supportPos,
                                         float yaw, float pitch, float roll) {
        if (stack.isEmpty() || stack.getCount() != 1 || !(stack.getItem() instanceof IModularItem)) {
            return null;
        }
        if (!level.getBlockState(supportPos).isFaceSturdy(level, supportPos, Direction.UP)) {
            return null;
        }

        GroundToolEntity entity = new GroundToolEntity(MAAEntities.GROUND_TOOL.get(), level);
        entity.setPos(supportPos.getX() + 0.5D, supportPos.getY() + 1.0D, supportPos.getZ() + 0.5D);
        entity.setToolRotation(yaw, pitch, roll);
        entity.setItemStack(stack.copy());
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

    private void setItemStack(ItemStack stack) {
        entityData.set(DATA_ITEM, stack.copy());
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(DATA_ITEM, ItemStack.EMPTY);
        entityData.define(DATA_PITCH, 8.0F);
        entityData.define(DATA_ROLL, 0.0F);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setItemStack(tag.contains(ITEM_TAG, CompoundTag.TAG_COMPOUND)
                ? ItemStack.of(tag.getCompound(ITEM_TAG))
                : ItemStack.EMPTY);
        setToolRotation(getYRot(),
                tag.contains(PITCH_TAG, CompoundTag.TAG_FLOAT) ? tag.getFloat(PITCH_TAG) : 8.0F,
                tag.contains(ROLL_TAG, CompoundTag.TAG_FLOAT) ? tag.getFloat(ROLL_TAG) : 0.0F);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        ItemStack stack = getItemStack();
        if (!stack.isEmpty()) {
            tag.put(ITEM_TAG, stack.save(new CompoundTag()));
        }
        tag.putFloat(PITCH_TAG, getToolPitch());
        tag.putFloat(ROLL_TAG, getToolRoll());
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
        if (!player.addItem(returned) && !returned.isEmpty()) {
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