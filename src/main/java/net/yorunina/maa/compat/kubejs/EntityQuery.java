package net.yorunina.maa.compat.kubejs;

import dev.latvian.mods.kubejs.core.EntityKJS;
import net.minecraft.core.Vec3i;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Predicate;

public final class EntityQuery {
    private EntityQuery() {}

    private static AABB area(Vec3 pos, double radius) {
        return new AABB(pos, pos).inflate(radius);
    }

    private static Vec3 origin(Object pos, Vec3 point) {
        // KubeJS built the box at integer coordinates but distanceTo(BlockPos) used the block center.
        return pos instanceof Vec3i ? point.add(0.5, 0.5, 0.5) : point;
    }

    private static boolean matches(Entity entity, NBTFilter filter) {
        return filter == null || filter.matches(((EntityKJS) entity).kjs$getRawPersistentData());
    }

    private static <T extends Entity> List<T> within(Level level, Object pos, double radius, Class<T> type, Predicate<T> accept) {
        Vec3 point = MAAPos.vec(pos);
        Vec3 center = origin(pos, point);
        boolean living = LivingEntity.class.isAssignableFrom(type);
        return level.getEntitiesOfClass(type, area(point, radius), entity -> !entity.isSpectator()
                && (!living || entity.isAlive()) && entity.position().distanceTo(center) <= radius && accept.test(entity));
    }

    public static List<LivingEntity> living(Level level, Object pos, double radius) {
        return living(level, pos, radius, null);
    }

    public static List<LivingEntity> living(Level level, Object pos, double radius, NBTFilter filter) {
        return within(level, pos, radius, LivingEntity.class, entity -> matches(entity, filter));
    }

    public static List<LivingEntity> nonPlayers(Level level, Object pos, double radius) {
        return within(level, pos, radius, LivingEntity.class, entity -> !((EntityKJS) entity).kjs$isPlayer());
    }

    public static List<LivingEntity> monsters(Level level, Object pos, double radius) {
        return within(level, pos, radius, LivingEntity.class, entity -> !((EntityKJS) entity).kjs$isPlayer() && ((EntityKJS) entity).kjs$isMonster());
    }

    public static List<LivingEntity> livingExcept(Level level, Object pos, double radius, Entity excluded) {
        return livingExcept(level, pos, radius, excluded, null);
    }

    public static List<LivingEntity> livingExcept(Level level, Object pos, double radius, Entity first, Entity second) {
        return within(level, pos, radius, LivingEntity.class, entity -> entity != first && entity != second);
    }

    public static List<Player> players(Level level, Object pos, double radius) {
        return players(level, pos, radius, null);
    }

    public static List<Player> players(Level level, Object pos, double radius, NBTFilter filter) {
        return within(level, pos, radius, Player.class, entity -> matches(entity, filter));
    }

    public static List<ItemEntity> items(Level level, Object pos, double radius) {
        return items(level, pos, radius, null);
    }

    public static List<ItemEntity> items(Level level, Object pos, double radius, NBTFilter filter) {
        return within(level, pos, radius, ItemEntity.class, entity -> matches(entity, filter));
    }

    public static ItemEntity firstItem(Level level, Object pos, double radius, ItemStack filter) {
        for (ItemEntity item : items(level, pos, radius)) {
            if (filter == null || item.getItem().is(filter.getItem())) return item;
        }
        return null;
    }

    public static List<Entity> entities(Level level, Object pos, double radius) {
        return entities(level, pos, radius, null);
    }

    public static List<Entity> entities(Level level, Object pos, double radius, NBTFilter filter) {
        Vec3 point = MAAPos.vec(pos);
        Vec3 center = origin(pos, point);
        return level.getEntities((Entity) null, area(point, radius), entity -> !entity.isSpectator()
                && entity.position().distanceTo(center) <= radius && matches(entity, filter));
    }

    public static List<Entity> tamed(Level level, LivingEntity owner, double radius) {
        var result = entities(level, owner.blockPosition(), radius);
        result.removeIf(entity -> {
            if (!(entity instanceof OwnableEntity pet)) return true;
            var actual = pet.getOwner();
            return actual == null || !actual.is(owner);
        });
        return result;
    }

    private static <T extends Entity> T closest(List<T> candidates, Vec3 center, double radius, Predicate<Entity> tester) {
        T best = null;
        double bestDistance = Double.MAX_VALUE;
        for (T entity : candidates) {
            if (entity == null || (tester != null && !tester.test(entity))) continue;
            double d = entity.position().distanceTo(center);
            if (d <= radius && d < bestDistance) {
                best = entity;
                bestDistance = d;
            }
        }
        return best;
    }

    public static Entity nearest(Level level, Object pos, double radius) {
        return nearest(level, pos, radius, null);
    }

    public static Entity nearest(Level level, Object pos, double radius, NBTFilter filter) {
        Vec3 point = MAAPos.vec(pos);
        return closest(level.getEntities((Entity) null, area(point, radius)), origin(pos, point), radius,
                filter == null ? null : entity -> matches(entity, filter));
    }

    public static Entity nearestMatching(Level level, Object pos, double radius, Predicate<Entity> tester) {
        Vec3 point = MAAPos.vec(pos);
        return closest(level.getEntities((Entity) null, area(point, radius)), origin(pos, point), radius, tester);
    }

    public static LivingEntity nearestLiving(Level level, Object pos, double radius) {
        return nearestLiving(level, pos, radius, null);
    }

    public static LivingEntity nearestLiving(Level level, Object pos, double radius, NBTFilter filter) {
        Vec3 point = MAAPos.vec(pos);
        return closest(level.getEntitiesOfClass(LivingEntity.class, area(point, radius)), origin(pos, point), radius,
                entity -> entity.isAlive() && matches(entity, filter));
    }

    public static ItemEntity nearestItem(Level level, Object pos, double radius) {
        return nearestItem(level, pos, radius, null);
    }

    public static ItemEntity nearestItem(Level level, Object pos, double radius, NBTFilter filter) {
        Vec3 point = MAAPos.vec(pos);
        return closest(level.getEntitiesOfClass(ItemEntity.class, area(point, radius)), origin(pos, point), radius,
                filter == null ? null : entity -> matches(entity, filter));
    }

    public static Player nearestPlayer(Level level, Object pos, double radius) {
        Vec3 point = MAAPos.vec(pos);
        return level.getNearestPlayer(point.x, point.y, point.z, radius, false);
    }
}