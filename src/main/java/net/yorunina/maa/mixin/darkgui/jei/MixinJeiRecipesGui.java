package net.yorunina.maa.mixin.darkgui.jei;

import mezz.jei.gui.recipes.RecipesGui;
import net.yorunina.maa.client.darkgui.DarkGuiJeiRenderer;
import net.yorunina.maa.client.darkgui.DarkGuiManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Replaces the translucent dark JEI recipe window header bar with a solid charcoal bar.
 */
@Pseudo
@Mixin(value = RecipesGui.class)
public abstract class MixinJeiRecipesGui {
    @ModifyConstant(method = "render", constant = @Constant(intValue = 0x30000000), require = 0)
    private int maa$solidDarkHeaderBar(int original) {
        return DarkGuiManager.isJeiPolishEnabled() ? DarkGuiJeiRenderer.HEADER_BAR_BG : original;
    }
}
