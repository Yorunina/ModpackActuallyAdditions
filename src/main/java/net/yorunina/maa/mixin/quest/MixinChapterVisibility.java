package net.yorunina.maa.mixin.quest;

import dev.ftb.mods.ftbquests.quest.Chapter;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.QuestLink;
import dev.ftb.mods.ftbquests.quest.QuestObject;
import dev.ftb.mods.ftbquests.quest.TeamData;
import net.yorunina.maa.client.ClientQuestChapters;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = {Chapter.class, Quest.class, QuestLink.class}, remap = false)
public abstract class MixinChapterVisibility {
    @Inject(method = "isVisible", at = @At("HEAD"), cancellable = true)
    private void maa$checkChapter(TeamData data, CallbackInfoReturnable<Boolean> cir) {
        QuestObject object = (QuestObject) (Object) this;
        if (!object.getQuestFile().isServerSide() && !ClientQuestChapters.allows(object)) cir.setReturnValue(false);
    }
}
