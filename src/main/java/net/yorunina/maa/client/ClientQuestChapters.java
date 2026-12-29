package net.yorunina.maa.client;

import dev.ftb.mods.ftblibrary.util.client.ClientUtils;
import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.ftb.mods.ftbquests.quest.QuestLink;
import dev.ftb.mods.ftbquests.quest.QuestObjectBase;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.yorunina.maa.ModpackActuallyAdditions;
import net.yorunina.maa.quest.ChapterAccess;
import net.yorunina.maa.quest.QuestChapters;

@Mod.EventBusSubscriber(modid = ModpackActuallyAdditions.MODID, value = Dist.CLIENT)
public final class ClientQuestChapters {
    private static ChapterAccess access = ChapterAccess.ALL;

    private ClientQuestChapters() {}

    public interface Cache {
        void maa$resetQuestScreen();
    }

    public static void update(ChapterAccess next) {
        if (access.equals(next)) return;
        access = next;
        if (ClientUtils.getCurrentGuiAs(QuestScreen.class) != null) Minecraft.getInstance().setScreen(null);
        if (ClientQuestFile.INSTANCE != null) ((Cache) (Object) ClientQuestFile.INSTANCE).maa$resetQuestScreen();
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        access = ChapterAccess.ALL;
    }

    public static boolean restricted() {
        return access.restricted();
    }

    public static boolean allows(QuestObjectBase object) {
        if (!restricted()) return true;
        if (object instanceof QuestLink link) {
            return access.allows(link.getChapter().id) && link.getQuest().filter(ClientQuestChapters::allows).isPresent();
        }
        return QuestChapters.allows(access, object);
    }
}
