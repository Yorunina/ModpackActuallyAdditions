package net.yorunina.maa.client.darkgui;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Immutable compiled theme rule loaded from {@code config/maa/dark_gui_themes.json}.
 */
public final class DarkGuiThemeRule {
    private final String id;
    private final boolean enabled;
    private final Set<String> screens;
    private final Map<ResourceLocation, ResourceLocation> textures;
    private final Map<Integer, Integer> textColors;
    private final boolean recolorAllText;
    @Nullable
    private final Integer defaultTextColor;

    public DarkGuiThemeRule(
            String id,
            boolean enabled,
            Set<String> screens,
            Map<ResourceLocation, ResourceLocation> textures,
            Map<Integer, Integer> textColors,
            boolean recolorAllText,
            @Nullable Integer defaultTextColor
    ) {
        this.id = id;
        this.enabled = enabled;
        this.screens = Collections.unmodifiableSet(new HashSet<>(screens));
        this.textures = Collections.unmodifiableMap(new HashMap<>(textures));
        this.textColors = Collections.unmodifiableMap(new HashMap<>(textColors));
        this.recolorAllText = recolorAllText;
        this.defaultTextColor = defaultTextColor;
    }

    public String id() {
        return id;
    }

    public boolean enabled() {
        return enabled;
    }

    public Set<String> screens() {
        return screens;
    }

    public ResourceLocation remapTexture(ResourceLocation original) {
        if (textures.isEmpty()) {
            return original;
        }
        ResourceLocation mapped = textures.get(original);
        return mapped != null ? mapped : original;
    }

    public int remapTextColor(int originalColor) {
        int rgb = originalColor & 0xFFFFFF;
        Integer mapped = textColors.get(rgb);
        if (mapped != null) {
            return (originalColor & 0xFF000000) | (mapped & 0xFFFFFF);
        }
        if (recolorAllText && defaultTextColor != null) {
            return (originalColor & 0xFF000000) | (defaultTextColor & 0xFFFFFF);
        }
        return originalColor;
    }

    public static @Nullable Integer parseHexRgb(@Nullable String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.startsWith("0x") || trimmed.startsWith("0X")) {
            trimmed = trimmed.substring(2);
        } else if (trimmed.startsWith("#")) {
            trimmed = trimmed.substring(1);
        }
        try {
            long parsed = Long.parseLong(trimmed, 16);
            return (int) (parsed & 0xFFFFFFL);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    /**
     * Gson DTO for {@code config/maa/dark_gui_themes.json}.
     */
    public static final class ConfigFileDto {
        public List<ThemeDto> themes;
    }

    /**
     * Gson DTO for an individual theme entry.
     */
    public static final class ThemeDto {
        public String id;
        public Boolean enabled;
        public List<String> screens;
        public Map<String, String> textures;
        public Map<String, String> textColors;
        public Boolean recolorAllText;
        public String defaultTextColor;
    }
}
