package net.yorunina.maa.mixin.darkgui.jei;

import mezz.jei.gui.PageNavigation;
import net.yorunina.maa.client.darkgui.DarkGuiJeiRenderer;
import net.yorunina.maa.client.darkgui.DarkGuiManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Darkens the JEI page navigation bar background and softens page-counter text.
 */
@Pseudo
@Mixin(value = PageNavigation.class, remap = false)
public abstract class MixinJeiPageNavigation {
    @ModifyConstant(method = "draw", constant = @Constant(intValue = 0x30000000), require = 0)
    private int maa$darkNavBarBg(int original) {
        return DarkGuiManager.isJeiPolishEnabled() ? DarkGuiJeiRenderer.NAV_BAR_BG : original;
    }

    @ModifyConstant(method = "draw", constant = @Constant(intValue = 0xFFFFFFFF), require = 0)
    private int maa$softPageNumbers(int original) {
        return DarkGuiManager.isJeiPolishEnabled() ? DarkGuiJeiRenderer.SOFT_LIGHT_TEXT : original;
    }
}
