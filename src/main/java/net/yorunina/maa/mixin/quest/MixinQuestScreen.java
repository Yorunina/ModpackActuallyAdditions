package net.yorunina.maa.mixin.quest;

import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import dev.ftb.mods.ftbquests.quest.Chapter;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.QuestObject;
import net.yorunina.maa.client.ClientQuestChapters;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = QuestScreen.class, remap = false)
public abstract class MixinQuestScreen {
    @Inject(method = "selectChapter", at = @At("HEAD"), cancellable = true)
    private void maa$select(Chapter chapter, CallbackInfo ci) {
        if (chapter != null && !ClientQuestChapters.allows(chapter)) ci.cancel();
    }

    @Inject(method = "viewQuest", at = @At("HEAD"), cancellable = true)
    private void maa$view(Quest quest, CallbackInfo ci) {
        if (quest != null && !ClientQuestChapters.allows(quest)) ci.cancel();
    }

    @Inject(method = "open", at = @At("HEAD"), cancellable = true)
    private void maa$open(QuestObject object, boolean zoom, CallbackInfo ci) {
        if (object != null && !ClientQuestChapters.allows(object)) ci.cancel();
    }
}
