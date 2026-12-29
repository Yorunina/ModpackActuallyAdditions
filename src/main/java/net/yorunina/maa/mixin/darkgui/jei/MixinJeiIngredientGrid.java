package net.yorunina.maa.mixin.darkgui.jei;

import mezz.jei.common.config.IIngredientGridConfig;
import mezz.jei.common.util.ImmutableRect2i;
import mezz.jei.gui.overlay.IngredientGrid;
import mezz.jei.gui.overlay.IngredientListSlot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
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

import java.util.Iterator;
import java.util.stream.Stream;

/**
 * Draws a subtle dark row backdrop when JEI background is disabled and tints slot hover highlight green.
 */
@Pseudo
@Mixin(value = IngredientGrid.class, remap = false)
public abstract class MixinJeiIngredientGrid {
    @Shadow
    @Final
    private IIngredientGridConfig gridConfig;

    @Shadow
    public abstract Stream<IngredientListSlot> getSlots();

    @Inject(method = "draw", at = @At("HEAD"), require = 0)
    private void maa$drawDarkRowBackdrops(
            Minecraft minecraft,
            GuiGraphics guiGraphics,
            int mouseX,
            int mouseY,
            CallbackInfo ci
    ) {
        if (!DarkGuiManager.isJeiPolishEnabled() || gridConfig.drawBackground()) {
            return;
        }
        int rowX1 = 0;
        int rowX2 = 0;
        int rowY1 = 0;
        int rowY2 = 0;

        Iterator<IngredientListSlot> iterator = getSlots().iterator();
        while (iterator.hasNext()) {
            IngredientListSlot slot = iterator.next();
            if (slot.isBlocked() || slot.getElement() == null) {
                continue;
            }
            ImmutableRect2i area = slot.getArea();
            if (rowY1 != area.getY() || rowX2 != area.getX()) {
                if (rowX2 > rowX1) {
                    guiGraphics.fill(rowX1, rowY1, rowX2, rowY2, DarkGuiJeiRenderer.GRID_ROW_BACKDROP);
                }
                rowX1 = area.getX();
                rowY1 = area.getY();
                rowY2 = rowY1 + area.getHeight();
            }
            rowX2 = area.getX() + area.getWidth();
        }
        if (rowX2 > rowX1) {
            guiGraphics.fill(rowX1, rowY1, rowX2, rowY2, DarkGuiJeiRenderer.GRID_ROW_BACKDROP);
        }
    }

    @ModifyConstant(method = "drawHighlight", constant = @Constant(intValue = 0x80FFFFFF), require = 0)
    private static int maa$greenGridHover(int original) {
        return DarkGuiManager.isJeiPolishEnabled() ? DarkGuiJeiRenderer.SLOT_HOVER_GREEN : original;
    }
}
