package net.yorunina.maa.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.LinkedHashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = "maa", value = Dist.CLIENT)
public final class BlockHighlights {
    private record Target(BlockPos pos, int color) {}
    private static final Map<Target, Long> targets = new LinkedHashMap<>();

    private BlockHighlights() {}

    static void update(CompoundTag data) {
        int mode = data.getInt("mode");
        if (mode == 1) {
            targets.clear();
            return;
        }
        var entries = data.getList("highlightList", Tag.TAG_COMPOUND);
        for (int i = 0; i < entries.size(); i++) {
            var tag = entries.getCompound(i);
            if (!tag.contains("x") || !tag.contains("y") || !tag.contains("z")) continue;
            var pos = new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z"));
            var target = new Target(pos, tag.getInt("color"));
            if (mode == 2) targets.remove(target);
            else targets.put(target, tag.getLong("time"));
        }
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) targets.clear();
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || targets.isEmpty()) return;
        var level = Minecraft.getInstance().level;
        if (level == null) targets.clear();
        else {
            long now = level.getGameTime();
            targets.values().removeIf(end -> end > 0 && end <= now);
        }
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || targets.isEmpty()) return;
        var camera = event.getCamera().getPosition();
        var pose = event.getPoseStack();
        var tessellator = Tesselator.getInstance();
        var buffer = tessellator.getBuilder();
        var shader = RenderSystem.getShader();
        float lineWidth = RenderSystem.getShaderLineWidth();
        try {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            RenderSystem.setShader(GameRenderer::getRendertypeLinesShader);
            RenderSystem.lineWidth(2.0F);
            buffer.begin(VertexFormat.Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL);
            for (var target : targets.keySet()) {
                var pos = target.pos();
                double x = pos.getX() - camera.x;
                double y = pos.getY() - camera.y;
                double z = pos.getZ() - camera.z;
                int rgb = target.color();
                LevelRenderer.renderLineBox(pose, buffer, x, y, z, x + 1, y + 1, z + 1,
                        (rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F, 0.85F);
            }
            tessellator.end();
        } finally {
            RenderSystem.lineWidth(lineWidth);
            RenderSystem.setShader(() -> shader);
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.disableBlend();
        }
    }
}
