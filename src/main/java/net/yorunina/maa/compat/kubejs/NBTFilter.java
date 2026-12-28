package net.yorunina.maa.compat.kubejs;

import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CollectionTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.List;

public sealed interface NBTFilter {
    boolean matches(CompoundTag data);

    static NBTFilter exists(String path) {
        return new Field(keys(path), Op.EXISTS, null);
    }

    static NBTFilter notEmpty(String path) {
        return new Field(keys(path), Op.NOT_EMPTY, null);
    }

    static NBTFilter eq(String path, Object value) {
        if (value instanceof CharSequence text) value = text.toString();
        else if (!(value instanceof Number || value instanceof Boolean)) {
            throw new IllegalArgumentException("Expected a string, number or boolean");
        }
        return new Field(keys(path), Op.EQ, value);
    }

    static NBTFilter anyKey(String path, String[] names) {
        return new Field(keys(path), Op.ANY_KEY, List.of(names));
    }

    static NBTFilter and(NBTFilter... filters) {
        return new Group(true, List.of(filters));
    }

    static NBTFilter or(NBTFilter... filters) {
        return new Group(false, List.of(filters));
    }

    static NBTFilter not(NBTFilter filter) {
        return new Negation(java.util.Objects.requireNonNull(filter));
    }

    private static List<String> keys(String path) {
        var parts = List.of(path.split("\\.", -1));
        if (parts.stream().anyMatch(String::isBlank)) throw new IllegalArgumentException("Invalid NBT path: " + path);
        return parts;
    }

    enum Op { EXISTS, NOT_EMPTY, EQ, ANY_KEY }

    record Field(List<String> path, Op op, Object value) implements NBTFilter {
        @Override
        public boolean matches(CompoundTag data) {
            Tag tag = data;
            for (int i = 0; i < path.size(); i++) {
                if (!(tag instanceof CompoundTag compound)) return false;
                tag = compound.get(path.get(i));
                if (tag == null) return false;
            }
            return switch (op) {
                case EXISTS -> true;
                case NOT_EMPTY -> tag instanceof CompoundTag c && !c.isEmpty()
                        || tag instanceof CollectionTag<?> list && !list.isEmpty()
                        || tag instanceof StringTag s && !s.getAsString().isEmpty();
                case EQ -> equalValue(tag);
                case ANY_KEY -> tag instanceof CompoundTag c && containsAny(c, (List<?>) value);
            };
        }

        private boolean equalValue(Tag tag) {
            if (value instanceof Boolean flag) return tag instanceof ByteTag b && b.getAsByte() == (flag ? 1 : 0);
            if (value instanceof String s) return tag instanceof StringTag text && s.equals(text.getAsString());
            if (!(tag instanceof NumericTag number)) return false;
            Number expected = (Number) value;
            if (number.getId() <= Tag.TAG_LONG && expected.doubleValue() == expected.longValue()) {
                return number.getAsLong() == expected.longValue();
            }
            return number.getAsDouble() == expected.doubleValue();
        }

        private static boolean containsAny(CompoundTag data, List<?> names) {
            for (int i = 0; i < names.size(); i++) if (data.contains((String) names.get(i))) return true;
            return false;
        }
    }

    record Group(boolean all, List<NBTFilter> filters) implements NBTFilter {
        @Override
        public boolean matches(CompoundTag data) {
            for (int i = 0; i < filters.size(); i++) {
                if (filters.get(i).matches(data) != all) return !all;
            }
            return all;
        }
    }

    record Negation(NBTFilter filter) implements NBTFilter {
        @Override
        public boolean matches(CompoundTag data) {
            return !filter.matches(data);
        }
    }
}
