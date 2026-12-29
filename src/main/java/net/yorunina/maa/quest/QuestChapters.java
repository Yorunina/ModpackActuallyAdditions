package net.yorunina.maa.quest;

import com.ultramega.playershells.utils.ShellPlayer;
import dev.ftb.mods.ftbquests.quest.Chapter;
import dev.ftb.mods.ftbquests.quest.QuestObjectBase;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.yorunina.maa.ModpackActuallyAdditions;
import net.yorunina.maa.networks.SyncChapterAccessMessage;

@Mod.EventBusSubscriber(modid = ModpackActuallyAdditions.MODID)
public final class QuestChapters {
    private QuestChapters() {}

    public static ChapterAccess access(Player player) {
        return player instanceof ShellPlayer shell
                ? ChapterAccess.forBody(shell.playershells$getPlayerType()) : ChapterAccess.ALL;
    }

    public static boolean allows(ChapterAccess access, QuestObjectBase object) {
        if (!access.restricted()) return true;
        Chapter chapter = object.getQuestChapter();
        return chapter != null && access.allows(chapter.id);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        sync(event);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        sync(event);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        sync(event);
    }

    private static void sync(PlayerEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            new SyncChapterAccessMessage(access(player)).sendTo(player);
        }
    }
}
