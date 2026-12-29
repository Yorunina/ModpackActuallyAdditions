package net.yorunina.maa.mixin.quest;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.architectury.networking.NetworkManager;
import dev.ftb.mods.ftbquests.net.SubmitTaskMessage;
import dev.ftb.mods.ftbquests.quest.task.Task;
import net.yorunina.maa.quest.QuestChapters;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = SubmitTaskMessage.class, remap = false)
public abstract class MixinSubmitTask {
    @ModifyExpressionValue(method = "handle", at = @At(value = "INVOKE",
            target = "Ldev/ftb/mods/ftbquests/quest/BaseQuestFile;getTask(J)Ldev/ftb/mods/ftbquests/quest/task/Task;"))
    private Task maa$accessibleTask(Task task, NetworkManager.PacketContext context) {
        return task != null && QuestChapters.allows(QuestChapters.access(context.getPlayer()), task) ? task : null;
    }
}
