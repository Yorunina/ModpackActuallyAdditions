package net.yorunina.maa.compat.lootr;

import com.ultramega.playershells.utils.ShellPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.event.level.ChunkWatchEvent;
import noobanidus.mods.lootr.block.entities.LootrChestBlockEntity;
import noobanidus.mods.lootr.data.ChestData;
import noobanidus.mods.lootr.data.DataStorage;

import java.util.Set;

public final class WreckLoot {
    private static final ResourceLocation HARBOR = ResourceLocation.fromNamespaceAndPath("kubejs", "rogue_hunt");
    private static final Set<ResourceLocation> HUNT_CHESTS = Set.of(
            ResourceLocation.fromNamespaceAndPath("kubejs", "chests/hunt_wreck"),
            ResourceLocation.fromNamespaceAndPath("kubejs", "chests/hunt_kiln"),
            ResourceLocation.fromNamespaceAndPath("kubejs", "chests/hunt_shelter"),
            ResourceLocation.fromNamespaceAndPath("kubejs", "chests/hunt_theatre"),
            ResourceLocation.fromNamespaceAndPath("kubejs", "chests/hunt_cargo"),
            ResourceLocation.fromNamespaceAndPath("kubejs", "chests/hunt_brood"),
            ResourceLocation.fromNamespaceAndPath("kubejs", "chests/hunt_last_stand"));

    private WreckLoot() {
    }

    public static boolean inHarbor(Level level) {
        return HARBOR.equals(level.dimension().location());
    }

    public static String body(ServerPlayer player, BlockEntity tile) {
        if (!(tile instanceof LootrChestBlockEntity chest) || tile.getLevel() != player.level() || !inHarbor(player.level())) return "";
        ResourceLocation table = chest.getTable();
        if (table == null || !HUNT_CHESTS.contains(table)) return "";
        ShellPlayer shell = (ShellPlayer) player;
        if (shell.playershells$isInfLifeShell() || !"rogue_hunt".equals(shell.playershells$getPlayerType())) return "";
        return player.getPersistentData().getString("huntRun");
    }

    public static void onWatch(ChunkWatchEvent.Watch event) {
        if (!inHarbor(event.getLevel())) return;
        ServerPlayer player = event.getPlayer();
        for (BlockEntity tile : event.getChunk().getBlockEntities().values()) {
            if (!(tile instanceof LootrChestBlockEntity chest) || !chest.getOpeners().contains(player.getUUID())
                    || body(player, chest).isEmpty()) continue;
            ChestData data = DataStorage.getContainerData(event.getLevel(), chest.getBlockPos(), chest.getTileId());
            if (data != null && data.getInventory(player) == null) {
                chest.getOpeners().remove(player.getUUID());
                chest.setChanged();
                player.connection.send(chest.getUpdatePacket());
            }
        }
    }
}
