package net.yorunina.maa.mixin.quest;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.architectury.networking.NetworkManager;
import dev.ftb.mods.ftbquests.net.ClaimChoiceRewardMessage;
import dev.ftb.mods.ftbquests.net.ClaimRewardMessage;
import dev.ftb.mods.ftbquests.quest.reward.Reward;
import net.yorunina.maa.quest.QuestChapters;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = {ClaimRewardMessage.class, ClaimChoiceRewardMessage.class}, remap = false)
public abstract class MixinClaimReward {
    @ModifyExpressionValue(method = "handle", at = @At(value = "INVOKE",
            target = "Ldev/ftb/mods/ftbquests/quest/ServerQuestFile;getReward(J)Ldev/ftb/mods/ftbquests/quest/reward/Reward;"))
    private Reward maa$accessibleReward(Reward reward, NetworkManager.PacketContext context) {
        return reward != null && QuestChapters.allows(QuestChapters.access(context.getPlayer()), reward) ? reward : null;
    }
}
