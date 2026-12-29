package net.yorunina.maa.client.darkgui;

import net.minecraft.client.gui.GuiGraphics;

/**
 * Palette and pure drawing helpers for optional JEI dark-theme interaction polish.
 * Keeps individual JEI mixin classes minimal, readable, and free of magic integer literals.
 */
public final class DarkGuiJeiRenderer {
    // Grid & slot accents
    public static final int GRID_ROW_BACKDROP = 0xCB292828;
    public static final int SLOT_HOVER_GREEN = 0x5752A535;

    // Chrome bars & text
    public static final int HEADER_BAR_BG = 0xFF242425;
    public static final int NAV_BAR_BG = 0xED313233;
    public static final int SOFT_LIGHT_TEXT = 0xFFD6D6D6;

    // Search field states
    public static final int SEARCH_NO_MATCH_TEXT = 0xFFFF8F8F;
    public static final int SEARCH_BORDER_NO_MATCH = 0xFFFF8581;
    public static final int SEARCH_BORDER_FOCUSED = 0xFFE3E4E6;
    public static final int SEARCH_BORDER_HOVER = 0xFF919293;
    public static final int SEARCH_FOCUS_ACCENT = 0xFF81C15A;

    // Recipe tab hover outline
    public static final int TAB_HOVER_OUTLINE = 0xFFD0D1D4;

    // Hero '+' recipe transfer button palette
    private static final int HERO_PRESSED_FILL = 0xFF2A641C;
    private static final int HERO_EDGE_DARK = 0xFF1D4D13;
    private static final int HERO_HOVER_FILL = 0xFF52A535;
    private static final int HERO_IDLE_FILL = 0xFF3C8527;
    private static final int HERO_HOVER_HIGHLIGHT = 0xFF82C56A;
    private static final int HERO_IDLE_HIGHLIGHT = 0xFF639D52;

    private DarkGuiJeiRenderer() {
    }

    public static void drawSearchBorder(
            GuiGraphics graphics,
            int x1,
            int y1,
            int width,
            int height,
            boolean focused,
            boolean noMatch,
            boolean hovered
    ) {
        if (!focused && !noMatch && !hovered) {
            return;
        }
        int x2 = x1 + width;
        int y2 = y1 + height;
        int borderColor = noMatch
                ? SEARCH_BORDER_NO_MATCH
                : (focused ? SEARCH_BORDER_FOCUSED : SEARCH_BORDER_HOVER);

        graphics.fill(x1, y1, x2, y1 + 1, borderColor);
        graphics.fill(x1, y1 + 1, x1 + 1, y2 - 1, borderColor);
        graphics.fill(x2 - 1, y1 + 1, x2, y2 - 1, borderColor);
        graphics.fill(x1, y2 - 1, x2, y2, borderColor);

        if (focused && !noMatch) {
            graphics.fill(x1 + 1, y2 - 2, x2 - 1, y2 - 1, SEARCH_FOCUS_ACCENT);
        }
    }

    public static void drawTabHoverOutline(
            GuiGraphics graphics,
            int x1,
            int y1,
            int width,
            int height,
            boolean selected
    ) {
        int x2 = x1 + width;
        int y2 = y1 + height;
        graphics.fill(x1, y1, x2, y1 + 1, TAB_HOVER_OUTLINE);
        graphics.fill(x1, y1 + 1, x1 + 1, y2, TAB_HOVER_OUTLINE);
        graphics.fill(x2 - 1, y1 + 1, x2, y2, TAB_HOVER_OUTLINE);
        if (!selected) {
            graphics.fill(x1 + 1, y2 - 1, x2 - 1, y2, TAB_HOVER_OUTLINE);
        }
    }

    public static void drawHeroTransferButton(
            GuiGraphics graphics,
            int x1,
            int y1,
            int width,
            int height,
            boolean hovered,
            boolean pressed
    ) {
        if (width < 7 || height < 7) {
            return;
        }
        int x2 = x1 + width;
        int y2 = y1 + height;

        // Bottom/outer bevel
        graphics.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, pressed ? HERO_PRESSED_FILL : HERO_EDGE_DARK);
        // Main face
        int faceColor = pressed ? HERO_PRESSED_FILL : (hovered ? HERO_HOVER_FILL : HERO_IDLE_FILL);
        graphics.fill(x1 + 1, y1 + 1, x2 - 1, y2 - (pressed ? 1 : 3), faceColor);
        // Top highlight strip
        int topHighlight = pressed ? HERO_EDGE_DARK : (hovered ? HERO_HOVER_HIGHLIGHT : HERO_IDLE_HIGHLIGHT);
        graphics.fill(x1 + 1, y1 + 1, x2 - 1, y1 + 2, topHighlight);
    }
}
