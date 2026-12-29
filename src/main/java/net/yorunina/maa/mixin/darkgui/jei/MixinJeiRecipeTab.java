package net.yorunina.maa.mixin.darkgui.jei;

import mezz.jei.common.util.ImmutableRect2i;
import mezz.jei.gui.recipes.RecipeGuiTab;
import net.minecraft.client.gui.GuiGraphics;
import net.yorunina.maa.client.darkgui.DarkGuiJeiRenderer;
import net.yorunina.maa.client.darkgui.DarkGuiManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws a crisp 1px hover outline around JEI recipe category tabs.
 */
@Pseudo
@Mixin(value = RecipeGuiTab.class, remap = false)
public abstract class MixinJeiRecipeTab {
    @Shadow
    @Final
    protected ImmutableRect2i area;

    @Inject(method = "draw", at = @At("RETURN"), require = 0)
    private void maa$drawTabHoverOutline(
            boolean selected,
            GuiGraphics guiGraphics,
            int mouseX,
            int mouseY,
            CallbackInfo ci
    ) {
        if (!DarkGuiManager.isJeiPolishEnabled() || !area.contains(mouseX, mouseY)) {
            return;
        }
        DarkGuiJeiRenderer.drawTabHoverOutline(
                guiGraphics,
                area.x(),
                area.y(),
                area.getWidth(),
                area.getHeight(),
                selected
        );
    }
}
