package net.yorunina.maa.registry;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.yorunina.maa.ModpackActuallyAdditions;
import net.yorunina.maa.entity.GroundToolEntity;

public final class MAAEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ModpackActuallyAdditions.MODID);

    public static final RegistryObject<EntityType<GroundToolEntity>> GROUND_TOOL = ENTITY_TYPES.register(
            "ground_tool",
            () -> EntityType.Builder.of(GroundToolEntity::new, MobCategory.MISC)
                    .sized(0.45F, 0.9F)
                    .clientTrackingRange(8)
                    .updateInterval(20)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("ground_tool")
    );

    private MAAEntities() {
    }
}