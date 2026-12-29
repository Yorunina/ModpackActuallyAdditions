package net.yorunina.maa.client.darkgui;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.fml.loading.FMLPaths;
import net.yorunina.maa.ModpackActuallyAdditions;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Loads, caches, and applies config-driven dark GUI theme rules from {@code config/maa/dark_gui_themes.json}.
 * Registered as a client resource reload listener so rules hot-reload on {@code F3+T}.
 */
public final class DarkGuiManager implements ResourceManagerReloadListener {
    public static final DarkGuiManager INSTANCE = new DarkGuiManager();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final String CONFIG_SUBDIR = "maa";
    private static final String CONFIG_FILE = "dark_gui_themes.json";

    private volatile Map<String, DarkGuiThemeRule> rulesByScreen = Collections.emptyMap();
    private final Set<String> debugLoggedScreens = ConcurrentHashMap.newKeySet();
    private final Set<String> debugLoggedTextures = ConcurrentHashMap.newKeySet();
    private final Set<String> debugLoggedColors = ConcurrentHashMap.newKeySet();

    private int suppressTextDepth = 0;

    private DarkGuiManager() {
    }

    public static Path configPath() {
        return FMLPaths.CONFIGDIR.get().resolve(CONFIG_SUBDIR).resolve(CONFIG_FILE);
    }

    public static boolean isEnabled() {
        try {
            return DarkGuiConfig.ENABLED.get();
        } catch (IllegalStateException ignored) {
            return true;
        }
    }

    public static boolean isJeiPolishEnabled() {
        try {
            return DarkGuiConfig.ENABLED.get() && DarkGuiConfig.JEI_POLISH.get();
        } catch (IllegalStateException ignored) {
            return true;
        }
    }

    private static boolean isDebugLoggingEnabled() {
        try {
            return DarkGuiConfig.DEBUG_LOG_SCREENS.get();
        } catch (IllegalStateException ignored) {
            return false;
        }
    }

    public static void pushSuppressText() {
        INSTANCE.suppressTextDepth++;
    }

    public static void popSuppressText() {
        if (INSTANCE.suppressTextDepth > 0) {
            INSTANCE.suppressTextDepth--;
        }
    }

    @Override
    public void onResourceManagerReload(@NotNull ResourceManager resourceManager) {
        reloadFromDisk();
    }

    public void reloadFromDisk() {
        Path path = configPath();
        debugLoggedScreens.clear();
        debugLoggedTextures.clear();
        debugLoggedColors.clear();

        if (!Files.exists(path)) {
            writeDefaultConfig(path);
        }

        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            DarkGuiThemeRule.ConfigFileDto dto = GSON.fromJson(reader, DarkGuiThemeRule.ConfigFileDto.class);
            Map<String, DarkGuiThemeRule> compiled = compileRules(dto);
            this.rulesByScreen = compiled;
            ModpackActuallyAdditions.LOGGER.info(
                    "[DarkGUI] Loaded {} screen theme binding(s) from {}",
                    compiled.size(),
                    path
            );
        } catch (Exception e) {
            ModpackActuallyAdditions.LOGGER.error("[DarkGUI] Failed to load {}, keeping previous rules", path, e);
        }
    }

    public static ResourceLocation remapTexture(ResourceLocation original) {
        if (original == null || !isEnabled()) {
            return original;
        }
        Screen screen = currentScreen();
        if (screen == null) {
            return original;
        }
        String screenClass = screen.getClass().getName();
        if (isDebugLoggingEnabled()) {
            INSTANCE.logDebugScreenAndTexture(screenClass, original);
        }
        DarkGuiThemeRule rule = INSTANCE.rulesByScreen.get(screenClass);
        if (rule == null || !rule.enabled()) {
            return original;
        }
        return rule.remapTexture(original);
    }

    public static int remapTextColor(int originalColor) {
        if (!isEnabled() || INSTANCE.suppressTextDepth > 0) {
            return originalColor;
        }
        Screen screen = currentScreen();
        if (screen == null) {
            return originalColor;
        }
        String screenClass = screen.getClass().getName();
        if (isDebugLoggingEnabled()) {
            INSTANCE.logDebugColor(screenClass, originalColor);
        }
        DarkGuiThemeRule rule = INSTANCE.rulesByScreen.get(screenClass);
        if (rule == null || !rule.enabled()) {
            return originalColor;
        }
        return rule.remapTextColor(originalColor);
    }

    @Nullable
    private static Screen currentScreen() {
        Minecraft mc = Minecraft.getInstance();
        return mc != null ? mc.screen : null;
    }

    private void logDebugScreenAndTexture(String screenClass, ResourceLocation texture) {
        if (debugLoggedScreens.add(screenClass)) {
            ModpackActuallyAdditions.LOGGER.info("[DarkGUI][Debug] Screen opened: {}", screenClass);
        }
        String key = screenClass + "|" + texture;
        if (debugLoggedTextures.add(key)) {
            ModpackActuallyAdditions.LOGGER.info("[DarkGUI][Debug]   texture: {} ({})", texture, screenClass);
        }
    }

    private void logDebugColor(String screenClass, int color) {
        int rgb = color & 0xFFFFFF;
        String key = screenClass + "|" + rgb;
        if (debugLoggedColors.add(key)) {
            ModpackActuallyAdditions.LOGGER.info(
                    "[DarkGUI][Debug]   textColor: 0x{} ({})",
                    String.format("%06X", rgb),
                    screenClass
            );
        }
    }

    private static Map<String, DarkGuiThemeRule> compileRules(@Nullable DarkGuiThemeRule.ConfigFileDto dto) {
        if (dto == null || dto.themes == null || dto.themes.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<String, DarkGuiThemeRule> byScreen = new HashMap<>();
        for (DarkGuiThemeRule.ThemeDto themeDto : dto.themes) {
            if (themeDto == null || themeDto.screens == null || themeDto.screens.isEmpty()) {
                continue;
            }
            boolean enabled = themeDto.enabled == null || themeDto.enabled;
            if (!enabled) {
                continue;
            }
            String id = themeDto.id != null ? themeDto.id : "unnamed";

            Set<String> screens = new LinkedHashSet<>();
            for (String screen : themeDto.screens) {
                if (screen != null && !screen.isBlank()) {
                    screens.add(screen.trim());
                }
            }
            if (screens.isEmpty()) {
                continue;
            }

            Map<ResourceLocation, ResourceLocation> textures = new HashMap<>();
            if (themeDto.textures != null) {
                for (Map.Entry<String, String> entry : themeDto.textures.entrySet()) {
                    ResourceLocation from = ResourceLocation.tryParse(entry.getKey());
                    ResourceLocation to = ResourceLocation.tryParse(entry.getValue());
                    if (from != null && to != null) {
                        textures.put(from, to);
                    } else {
                        ModpackActuallyAdditions.LOGGER.warn(
                                "[DarkGUI] Ignoring invalid texture mapping in theme '{}': {} -> {}",
                                id, entry.getKey(), entry.getValue()
                        );
                    }
                }
            }

            Map<Integer, Integer> textColors = new HashMap<>();
            if (themeDto.textColors != null) {
                for (Map.Entry<String, String> entry : themeDto.textColors.entrySet()) {
                    Integer from = DarkGuiThemeRule.parseHexRgb(entry.getKey());
                    Integer to = DarkGuiThemeRule.parseHexRgb(entry.getValue());
                    if (from != null && to != null) {
                        textColors.put(from, to);
                    } else {
                        ModpackActuallyAdditions.LOGGER.warn(
                                "[DarkGUI] Ignoring invalid textColor mapping in theme '{}': {} -> {}",
                                id, entry.getKey(), entry.getValue()
                        );
                    }
                }
            }

            boolean recolorAll = Boolean.TRUE.equals(themeDto.recolorAllText);
            Integer defaultTextColor = DarkGuiThemeRule.parseHexRgb(themeDto.defaultTextColor);

            DarkGuiThemeRule rule = new DarkGuiThemeRule(
                    id, true, screens, textures, textColors, recolorAll, defaultTextColor
            );
            for (String screenClass : screens) {
                byScreen.put(screenClass, rule);
            }
        }
        return Collections.unmodifiableMap(byScreen);
    }

    private static void writeDefaultConfig(Path path) {
        try {
            Files.createDirectories(path.getParent());
            DarkGuiThemeRule.ConfigFileDto defaults = createDefaultConfigDto();
            try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                GSON.toJson(defaults, writer);
            }
            ModpackActuallyAdditions.LOGGER.info("[DarkGUI] Wrote default theme rules to {}", path);
        } catch (IOException e) {
            ModpackActuallyAdditions.LOGGER.error("[DarkGUI] Failed to write default config {}", path, e);
        }
    }

    public static DarkGuiThemeRule.ConfigFileDto createDefaultConfigDto() {
        DarkGuiThemeRule.ConfigFileDto file = new DarkGuiThemeRule.ConfigFileDto();
        file.themes = new ArrayList<>();

        // 1. AgriCraft Seed Analyzer (texture placed directly at kubejs/assets/agricraft/textures/gui/seed_analyzer.png)
        DarkGuiThemeRule.ThemeDto seedAnalyzer = new DarkGuiThemeRule.ThemeDto();
        seedAnalyzer.id = "agricraft_seed_analyzer";
        seedAnalyzer.enabled = true;
        seedAnalyzer.screens = List.of("com.agricraft.agricraft.client.gui.SeedAnalyzerScreen");
        seedAnalyzer.recolorAllText = true;
        seedAnalyzer.defaultTextColor = "0xD6D6D6";
        file.themes.add(seedAnalyzer);

        // 2. Sophisticated Backpacks (isolated from Sophisticated Storage via screen-scoped texture remap)
        DarkGuiThemeRule.ThemeDto backpacks = new DarkGuiThemeRule.ThemeDto();
        backpacks.id = "sophisticated_backpacks";
        backpacks.enabled = true;
        backpacks.screens = List.of(
                "net.p3pp3rf1y.sophisticatedbackpacks.client.gui.BackpackScreen",
                "net.p3pp3rf1y.sophisticatedbackpacks.client.gui.BackpackSettingsScreen"
        );
        backpacks.textures = new LinkedHashMap<>();
        String[] backpackTextures = {
                "storage_background_9",
                "storage_background_12",
                "storage_background_9_wider",
                "storage_background_12_wider",
                "slots_background",
                "gui_controls"
        };
        for (String name : backpackTextures) {
            backpacks.textures.put(
                    "sophisticatedcore:textures/gui/" + name + ".png",
                    "maa:textures/gui/dark/backpack/" + name + ".png"
            );
        }
        backpacks.textColors = new LinkedHashMap<>();
        backpacks.textColors.put("0x404040", "0xD6D6D6");
        file.themes.add(backpacks);

        // 3. JEI Recipes window (covers JEI, ALI, MAA, ChestCavity, Ars Nouveau, MBD2, KubeJS categories)
        DarkGuiThemeRule.ThemeDto jeiRecipes = new DarkGuiThemeRule.ThemeDto();
        jeiRecipes.id = "jei_recipes";
        jeiRecipes.enabled = true;
        jeiRecipes.screens = List.of("mezz.jei.gui.recipes.RecipesGui");
        jeiRecipes.textColors = new LinkedHashMap<>();
        jeiRecipes.textColors.put("0x000000", "0xD6D6D6");
        jeiRecipes.textColors.put("0x00000A", "0xD6D6D6");
        jeiRecipes.textColors.put("0x202020", "0xB9D4AA");
        jeiRecipes.textColors.put("0x404040", "0xD6D6D6");
        jeiRecipes.textColors.put("0x555555", "0xD6D6D6");
        jeiRecipes.textColors.put("0x808080", "0xD6D6D6");
        jeiRecipes.textColors.put("0x393939", "0xD6D6D6");
        jeiRecipes.textColors.put("0x764517", "0xE8BD8A");
        jeiRecipes.textColors.put("0x215765", "0x8DCDCA");
        jeiRecipes.textColors.put("0x794019", "0xE8BD8A");
        file.themes.add(jeiRecipes);

        return file;
    }
}
