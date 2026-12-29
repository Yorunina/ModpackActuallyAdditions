package net.yorunina.maa.mixin.darkgui.jei;

import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.common.Internal;
import mezz.jei.common.util.ImmutableRect2i;
import mezz.jei.gui.elements.GuiIconButton;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.yorunina.maa.client.darkgui.DarkGuiJeiRenderer;
import net.yorunina.maa.client.darkgui.DarkGuiManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Gives the JEI '+' recipe transfer button a green beveled hero style under the dark theme.
 */
@Pseudo
@Mixin(value = GuiIconButton.class)
public abstract class MixinJeiIconButton {
    @Shadow(remap = false)
    private IDrawable icon;

    @Shadow(remap = false)
    private boolean pressed;

    @Shadow(remap = false)
    private boolean forcePressed;

    @Shadow(remap = false)
    public abstract ImmutableRect2i getArea();

    @Inject(
            method = "renderWidget",
            at = @At(
                    value = "INVOKE",
                    target = "Lmezz/jei/common/gui/elements/DrawableNineSliceTexture;draw(Lnet/minecraft/client/gui/GuiGraphics;IIII)V",
                    shift = At.Shift.AFTER,
                    remap = false
            ),
            require = 0
    )
    private void maa$drawHeroTransferButton(
            GuiGraphics guiGraphics,
            int mouseX,
            int mouseY,
            float partialTicks,
            CallbackInfo ci
    ) {
        if (!DarkGuiManager.isJeiPolishEnabled()) {
            return;
        }
        Button self = (Button) (Object) this;
        if (icon != Internal.getTextures().getRecipeTransfer() || !self.active) {
            return;
        }
        ImmutableRect2i area = getArea();
        boolean hovered = area.contains(mouseX, mouseY);
        boolean isPressed = pressed || forcePressed;
        DarkGuiJeiRenderer.drawHeroTransferButton(
                guiGraphics,
                area.x(),
                area.y(),
                area.getWidth(),
                area.getHeight(),
                hovered,
                isPressed
        );
    }
}
