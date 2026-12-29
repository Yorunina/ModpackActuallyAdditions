package net.yorunina.maa.mixin.darkgui.jei;

import mezz.jei.common.util.ImmutableRect2i;
import mezz.jei.gui.input.GuiTextFieldFilter;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.yorunina.maa.client.darkgui.DarkGuiJeiRenderer;
import net.yorunina.maa.client.darkgui.DarkGuiManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

/**
 * Refines JEI search field text colors and draws crisp hover / focus / no-match borders.
 */
@Pseudo
@Mixin(value = GuiTextFieldFilter.class)
public abstract class MixinJeiSearchField {
    @Shadow(remap = false)
    private ImmutableRect2i backgroundBounds;

    @Shadow(remap = false)
    @Final
    private BooleanSupplier filterEmpty;

    @ModifyConstant(method = "setValue", constant = @Constant(intValue = 0xFFFFFFFF), require = 0)
    private int maa$softQueryTextColor(int original) {
        return DarkGuiManager.isJeiPolishEnabled() ? DarkGuiJeiRenderer.SOFT_LIGHT_TEXT : original;
    }

    @ModifyConstant(method = "setValue", constant = @Constant(intValue = 0xFFFF0000), require = 0)
    private int maa$softNoMatchTextColor(int original) {
        return DarkGuiManager.isJeiPolishEnabled() ? DarkGuiJeiRenderer.SEARCH_NO_MATCH_TEXT : original;
    }

    @Inject(method = "renderWidget", at = @At("TAIL"), require = 0)
    private void maa$drawSearchFocusBorder(
            GuiGraphics guiGraphics,
            int mouseX,
            int mouseY,
            float partialTicks,
            CallbackInfo ci
    ) {
        if (!DarkGuiManager.isJeiPolishEnabled()) {
            return;
        }
        EditBox box = (EditBox) (Object) this;
        if (!box.isVisible() || backgroundBounds == null) {
            return;
        }
        boolean focused = box.isFocused();
        boolean noMatch = !box.getValue().isEmpty() && filterEmpty.getAsBoolean();
        boolean hovered = backgroundBounds.contains(mouseX, mouseY);
        DarkGuiJeiRenderer.drawSearchBorder(
                guiGraphics,
                backgroundBounds.getX(),
                backgroundBounds.getY(),
                backgroundBounds.getWidth(),
                backgroundBounds.getHeight(),
                focused,
                noMatch,
                hovered
        );
    }
}
