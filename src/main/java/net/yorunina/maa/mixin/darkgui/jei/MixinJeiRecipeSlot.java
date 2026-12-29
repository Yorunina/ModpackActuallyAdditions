package net.yorunina.maa.mixin.darkgui.jei;

import mezz.jei.library.gui.ingredients.RecipeSlot;
import net.yorunina.maa.client.darkgui.DarkGuiJeiRenderer;
import net.yorunina.maa.client.darkgui.DarkGuiManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Tints JEI recipe slot hover overlay green under the dark GUI theme.
 */
@Pseudo
@Mixin(value = RecipeSlot.class, remap = false)
public abstract class MixinJeiRecipeSlot {
    @ModifyConstant(method = "drawHoverOverlays", constant = @Constant(intValue = 0x80FFFFFF), require = 0)
    private int maa$greenRecipeSlotHover(int original) {
        return DarkGuiManager.isJeiPolishEnabled() ? DarkGuiJeiRenderer.SLOT_HOVER_GREEN : original;
    }
}
