package net.yorunina.maa.compat.lootr;

import net.minecraft.world.entity.player.Player;

public interface MAALootrInventory {
    String maa$wreckBody();

    void maa$setWreckBody(String body);

    boolean maa$shouldUseCustomMenu();

    int maa$prepareOpen(Player player);
}