package net.yorunina.maa.client;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.yorunina.maa.ModpackActuallyAdditions;
import net.yorunina.maa.client.darkgui.DarkGuiManager;
import net.yorunina.maa.client.screens.MAALootrChestScreen;
import net.yorunina.maa.client.shader.MAAShaders;
import net.yorunina.maa.client.world.VoidArenaDimensionEffects;
import net.yorunina.maa.registry.MAAMenus;
import net.yorunina.maa.registry.MAAEntities;
import net.yorunina.maa.client.entity.GroundToolEntityRenderer;

@Mod.EventBusSubscriber(modid = ModpackActuallyAdditions.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class MAAClient {
    @SubscribeEvent
    public static void onRegisterGuiOverlays(RegisterGuiOverlaysEvent event) {
        if (ModList.get().isLoaded("ldlib2")) {
            MAAHud.register(event);
        }
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(MAAMenus.LOOTR_CHEST.get(), MAALootrChestScreen::new);
            EntityRenderers.register(MAAEntities.GROUND_TOOL.get(), GroundToolEntityRenderer::new);
            DarkGuiManager.INSTANCE.reloadFromDisk();
        });
    }

    @SubscribeEvent
    public static void onRegisterDimensionSpecialEffects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(ModpackActuallyAdditions.id("void_arena"), new VoidArenaDimensionEffects());
    }

    @SubscribeEvent
    public static void onRegisterClientReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new MAAShaders());
        event.registerReloadListener(DarkGuiManager.INSTANCE);
    }
}
