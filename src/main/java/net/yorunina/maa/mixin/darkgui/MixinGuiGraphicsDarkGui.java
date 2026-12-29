package net.yorunina.maa.mixin.darkgui;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.yorunina.maa.client.darkgui.DarkGuiManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.List;

/**
 * Single-point vanilla {@link GuiGraphics} hook for config-driven dark GUI texture and text-color remapping.
 * Tooltips and item stack count decorations are wrapped in try/finally guards so early returns or
 * tooltip-mod cancellations (e.g. Legendary Tooltips) can never leak the suppression counter.
 */
@Mixin(GuiGraphics.class)
public abstract class MixinGuiGraphicsDarkGui {
    @ModifyVariable(
            method = "innerBlit(Lnet/minecraft/resources/ResourceLocation;IIIIIFFFF)V",
            at = @At("HEAD"),
            argsOnly = true,
            index = 1
    )
    private ResourceLocation maa$remapBlitTexture(ResourceLocation atlasLocation) {
        return DarkGuiManager.remapTexture(atlasLocation);
    }

    @ModifyVariable(
            method = "innerBlit(Lnet/minecraft/resources/ResourceLocation;IIIIIFFFFFFFF)V",
            at = @At("HEAD"),
            argsOnly = true,
            index = 1
    )
    private ResourceLocation maa$remapTintedBlitTexture(ResourceLocation atlasLocation) {
        return DarkGuiManager.remapTexture(atlasLocation);
    }

    @ModifyVariable(
            method = "drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;FFIZ)I",
            at = @At("HEAD"),
            argsOnly = true,
            index = 5,
            remap = false
    )
    private int maa$remapStringColor(int color) {
        return DarkGuiManager.remapTextColor(color);
    }

    @ModifyVariable(
            method = "drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;FFIZ)I",
            at = @At("HEAD"),
            argsOnly = true,
            index = 5,
            remap = false
    )
    private int maa$remapCharSequenceColor(int color) {
        return DarkGuiManager.remapTextColor(color);
    }

    @WrapMethod(method = "renderTooltipInternal")
    private void maa$suppressTooltipTextRemap(
            Font font,
            List<ClientTooltipComponent> components,
            int x,
            int y,
            ClientTooltipPositioner positioner,
            Operation<Void> original
    ) {
        DarkGuiManager.pushSuppressText();
        try {
            original.call(font, components, x, y, positioner);
        } finally {
            DarkGuiManager.popSuppressText();
        }
    }

    @WrapMethod(method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V")
    private void maa$suppressItemDecoTextRemap(
            Font font,
            ItemStack stack,
            int x,
            int y,
            String text,
            Operation<Void> original
    ) {
        DarkGuiManager.pushSuppressText();
        try {
            original.call(font, stack, x, y, text);
        } finally {
            DarkGuiManager.popSuppressText();
        }
    }
}
