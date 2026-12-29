package net.yorunina.maa.mixin.quest;

import dev.architectury.networking.NetworkManager;
import dev.ftb.mods.ftbquests.net.GetEmergencyItemsMessage;
import net.yorunina.maa.quest.QuestChapters;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GetEmergencyItemsMessage.class, remap = false)
public abstract class MixinEmergencyItems {
    @Inject(method = "handle", at = @At("HEAD"), cancellable = true)
    private void maa$checkBody(NetworkManager.PacketContext context, CallbackInfo ci) {
        if (QuestChapters.access(context.getPlayer()).restricted()) ci.cancel();
    }
}
