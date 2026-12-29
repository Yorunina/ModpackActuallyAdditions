package net.yorunina.maa.mixin.quest;

import com.llamalad7.mixinextras.sugar.Local;
import dev.ftb.mods.ftbquests.net.ClaimAllRewardsMessage;
import dev.ftb.mods.ftbquests.quest.Quest;
import net.minecraft.server.level.ServerPlayer;
import net.yorunina.maa.quest.QuestChapters;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.function.Consumer;

@Mixin(value = ClaimAllRewardsMessage.class, remap = false)
public abstract class MixinClaimAllRewards {
    @ModifyArg(method = "handle", at = @At(value = "INVOKE",
            target = "Ldev/ftb/mods/ftbquests/quest/ServerQuestFile;forAllQuests(Ljava/util/function/Consumer;)V"))
    private Consumer<Quest> maa$filterClaims(Consumer<Quest> claim, @Local ServerPlayer player) {
        var access = QuestChapters.access(player);
        if (!access.restricted()) return claim;
        return quest -> {
            if (QuestChapters.allows(access, quest)) claim.accept(quest);
        };
    }
}
