package net.yorunina.maa.mixin;

import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.ftb.mods.ftbquests.quest.BaseQuestFile;
import dev.ftb.mods.ftbquests.quest.TeamData;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.yorunina.maa.client.ClientQuestChapters;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ClientQuestFile.class, remap = false)
public abstract class MixinClientQuestFile extends BaseQuestFile implements ClientQuestChapters.Cache {
    @Shadow
    public TeamData selfTeamData;
    @Shadow private QuestScreen questScreen;
    @Shadow private QuestScreen.PersistedData persistedData;

    @Override
    public void maa$resetQuestScreen() {
        questScreen = null;
        persistedData = null;
    }

    @Inject(method = "canEdit", at = @At("HEAD"), cancellable = true, remap = false)
    private void maa$restrictEditor(CallbackInfoReturnable<Boolean> cir) {
        if (ClientQuestChapters.restricted()) cir.setReturnValue(false);
    }

    @Inject(method = "openQuestGui", at = @At("HEAD"), cancellable = true, remap = false)
    private void maa$checkBook(CallbackInfoReturnable<QuestScreen> cir) {
        if (!ClientQuestChapters.restricted() || getFirstVisibleChapter(selfTeamData) != null) return;
        Player player = Minecraft.getInstance().player;
        if (player != null) player.displayClientMessage(Component.translatable("maa.quest.no_chapters"), true);
        cir.setReturnValue(null);
    }

    @Inject(method = "getOrCreateTeamData", at = @At("HEAD"), cancellable = true, remap = false)
    public void getOrCreateTeamDataInject(Entity player, CallbackInfoReturnable<TeamData> cir) {
        cir.setReturnValue(player.getUUID().equals(Minecraft.getInstance().player.getUUID()) ? selfTeamData : this.getOrCreateTeamData(selfTeamData.getTeamId()));
    }

    @Inject(method = "isPlayerOnTeam", at = @At("HEAD"), cancellable = true, remap = false)
    public void isPlayerOnTeamInject(Player player, TeamData teamData, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(selfTeamData.getTeamId().equals(teamData.getTeamId()));
    }
}
