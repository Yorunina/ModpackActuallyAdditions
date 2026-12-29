package net.yorunina.maa.client.darkgui;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Client-side configuration for the unified MAA Dark GUI system ({@code config/maa-client.toml}).
 * Detailed per-screen texture and text-color rules live in {@code config/maa/dark_gui_themes.json}.
 */
public final class DarkGuiConfig {
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.BooleanValue ENABLED;
    public static final ForgeConfigSpec.BooleanValue JEI_POLISH;
    public static final ForgeConfigSpec.BooleanValue DEBUG_LOG_SCREENS;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.comment("Unified Dark GUI theme settings. Per-screen rules are loaded from config/maa/dark_gui_themes.json.")
                .push("dark_gui");

        ENABLED = builder
                .comment("Enable config-driven dark GUI texture and text-color remapping.")
                .define("enabled", true);

        JEI_POLISH = builder
                .comment("Enable optional JEI interaction polish (green slot hover, search focus border, green '+' transfer button, tab hover outline, dark nav/header chrome).")
                .define("jei_polish", true);

        DEBUG_LOG_SCREENS = builder
                .comment("Log opened Screen class names along with sampled textures and text colors once per screen to help author dark_gui_themes.json rules.")
                .define("debug_log_screens", false);

        builder.pop();
        SPEC = builder.build();
    }

    private DarkGuiConfig() {
    }
}
