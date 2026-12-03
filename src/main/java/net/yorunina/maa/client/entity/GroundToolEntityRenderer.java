package net.yorunina.maa.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.world.item.ItemDisplayContext;
import net.yorunina.maa.entity.GroundToolEntity;

public class GroundToolEntityRenderer extends EntityRenderer<GroundToolEntity> {
    private final ItemRenderer itemRenderer;

    public GroundToolEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        itemRenderer = context.getItemRenderer();
        shadowRadius = 0.0F;
    }

    @Override
    public void render(GroundToolEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        if (entity.getItemStack().isEmpty()) {
            return;
        }

        poseStack.pushPose();
        poseStack.translate(0.0D, -0.15D, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(entity.getYRot()));
        poseStack.mulPose(Axis.XP.rotationDegrees(entity.getToolPitch()));
        poseStack.mulPose(Axis.ZP.rotationDegrees(entity.getToolRoll()));
        itemRenderer.renderStatic(
                entity.getItemStack(),
                ItemDisplayContext.FIXED,
                packedLight,
                OverlayTexture.NO_OVERLAY,
                poseStack,
                buffer,
                entity.level(),
                entity.getId()
        );
        poseStack.popPose();
    }

    @Override
    public net.minecraft.resources.ResourceLocation getTextureLocation(GroundToolEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}