package net.yorunina.maa.client;

import com.lowdragmc.lowdraglib2.gui.hud.ModularHudLayer;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import dev.latvian.mods.kubejs.script.BindingsEvent;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.common.MinecraftForge;
import net.yorunina.maa.ModpackActuallyAdditions;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

// Only reached from LDLib2-present physical client branches.
public final class MAAHud {
    private static final Map<String, Layer> LAYERS = new LinkedHashMap<>();

    private MAAHud() {}

    static void register(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("script_hud", (gui, graphics, partialTick, width, height) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.options.hideGui || mc.screen != null || LAYERS.isEmpty()) return;
            // A UI callback can unmount or replace a layer while rendering.
            for (Layer layer : List.copyOf(LAYERS.values())) {
                if (layer.visible) layer.render(gui, graphics, partialTick, width, height);
            }
        });
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut eventOut) -> clear());
    }

    // KubeJS rebuilds client bindings before evaluating the new scripts.
    public static void bind(BindingsEvent event) {
        clear();
        event.add("MAAHud", Api.class);
    }

    private static void clear() {
        var old = List.copyOf(LAYERS.values());
        LAYERS.clear();
        old.forEach(Layer::release);
    }

    private static final class Layer implements ModularHudLayer {
        private final ModularUI ui;
        private boolean visible = true;

        private Layer(ModularUI ui) {
            this.ui = ui;
        }

        @Override
        public ModularUI getModularUI() {
            return ui;
        }

        private void release() {
            visible = false;
            try {
                ui.onRemoved();
            } catch (RuntimeException e) {
                ModpackActuallyAdditions.LOGGER.error("Failed to dispose script HUD", e);
            }
        }
    }

    public static final class Api {
        private Api() {}

        public static void mount(String id, ModularUI ui) {
            Objects.requireNonNull(id);
            Objects.requireNonNull(ui);
            Layer old = LAYERS.get(id);
            if (old != null && old.ui == ui) return;
            if (ui.isRemoved() || LAYERS.values().stream().anyMatch(layer -> layer.ui == ui)) {
                throw new IllegalArgumentException("Expected a fresh ModularUI for " + id);
            }
            LAYERS.put(id, new Layer(ui));
            if (old != null) old.release();
        }

        public static boolean has(String id) {
            return LAYERS.containsKey(id);
        }

        public static void setVisible(String id, boolean visible) {
            Layer layer = LAYERS.get(id);
            if (layer != null) layer.visible = visible;
        }

        public static void unmount(String id) {
            Layer layer = LAYERS.remove(id);
            if (layer != null) layer.release();
        }
    }
}
