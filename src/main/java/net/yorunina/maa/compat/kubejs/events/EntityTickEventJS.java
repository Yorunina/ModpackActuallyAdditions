package net.yorunina.maa.compat.kubejs.events;

import dev.latvian.mods.kubejs.core.EntityKJS;
import dev.latvian.mods.kubejs.entity.LivingEntityEventJS;
import dev.latvian.mods.kubejs.script.ScriptType;
import dev.latvian.mods.rhino.Wrapper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.yorunina.maa.ModpackActuallyAdditions;
import net.yorunina.maa.compat.kubejs.MAAEvents;
import net.yorunina.maa.compat.kubejs.NBTFilter;

import java.util.Map;

@Mod.EventBusSubscriber(modid = ModpackActuallyAdditions.MODID)
public final class EntityTickEventJS extends LivingEntityEventJS {
    private record Schedule(int interval, NBTFilter filter) {}
    private static Schedule[] schedules;
    private final LivingTickEvent nativeEvent;

    private EntityTickEventJS(LivingTickEvent event) {
        nativeEvent = event;
    }

    @Override
    public LivingEntity getEntity() {
        return nativeEvent.getEntity();
    }

    public LivingTickEvent getNativeEvent() {
        return nativeEvent;
    }

    public static Object schedule(Object value) {
        if (value instanceof Schedule) return value;
        NBTFilter filter = null;
        if (value instanceof Map<?, ?> options) {
            if (!(Wrapper.unwrapped(options.get("nbt")) instanceof NBTFilter condition)) {
                throw new IllegalArgumentException("entityTick requires an NBTFilter in 'nbt'");
            }
            filter = condition;
            value = options.get("interval");
        }
        if (!(value instanceof Number n) || n.intValue() <= 0 || n.doubleValue() != n.intValue()) {
            throw new IllegalArgumentException("entityTick interval must be a positive integer");
        }
        return new Schedule(n.intValue(), filter);
    }

    public static void resetSchedules() {
        schedules = null;
    }

    @SubscribeEvent
    public static void onTick(LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) return;
        if (schedules == null) {
            schedules = MAAEvents.ENTITY_TICK.findUniqueExtraIds(ScriptType.SERVER).toArray(Schedule[]::new);
        }
        for (Schedule schedule : schedules) {
            if (entity.tickCount % schedule.interval != 0) continue;
            if (schedule.filter != null && !schedule.filter.matches(((EntityKJS) entity).kjs$getRawPersistentData())) continue;
            MAAEvents.ENTITY_TICK.post(ScriptType.SERVER, schedule, new EntityTickEventJS(event));
        }
    }
}