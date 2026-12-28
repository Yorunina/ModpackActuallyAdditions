package net.yorunina.maa.compat.kubejs;

import com.leclowndu93150.leaderboards.LeaderboardRegistry;
import com.leclowndu93150.leaderboards.VanillaStatsRegistry;
import com.leclowndu93150.leaderboards.data.Leaderboard;
import com.leclowndu93150.leaderboards.util.OfflinePlayerStats;
import com.leclowndu93150.leaderboards.util.StatFormatters;
import dev.ftb.mods.ftbquests.api.QuestFile;
import dev.ftb.mods.ftbquests.quest.TeamData;
import dev.latvian.mods.kubejs.KubeJSPlugin;
import dev.latvian.mods.kubejs.script.BindingsEvent;
import io.github.createdelight.tetrainsight.client.MaterialDossierShortcut;
import io.github.createdelight.tetrainsight.client.MaterialInsightText;
import io.github.createdelight.tetrainsight.integration.tetra.MaterialInsightIndex;
import io.github.createdelight.tetrainsight.integration.tetra.TetraDataProbe;
import net.mehvahdjukaar.amendments.common.recipe.FluidAndItemCraftResult;
import net.minecraft.stats.StatFormatter;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.yorunina.maa.client.MAAHud;
import net.yorunina.maa.client.RenderHelper;
import net.yorunina.maa.client.MAAClientEffects;
import net.yorunina.maa.client.vfx.PunchVFXManager;
import net.yorunina.maa.compat.kubejs.events.EntityTickEventJS;
import net.yorunina.maa.compat.leaderboards.ServerAchieveStatTask;
import net.yorunina.maa.registry.MAAStats;
import net.yorunina.maa.utils.CompactMachineUtil;
import net.yorunina.maa.utils.MobBattleUtil;

import java.util.Comparator;

import static net.yorunina.maa.compat.kubejs.MAAEvents.MAA_GROUP;

public class Plugin extends KubeJSPlugin {
    @Override
    public void registerEvents() {
        MAA_GROUP.register();
    }

    @Override
    public void registerBindings(BindingsEvent event) {
        if (event.getType().isServer()) {
            EntityTickEventJS.resetSchedules();
        }
        event.add("NBTFilter", NBTFilter.class);
        event.add("MAAPos", MAAPos.class);
        event.add("EntityQuery", EntityQuery.class);
        event.add("MAAUtils", MAAUtils.INSTANCE);
        event.add("MAADamageSources", MAADamageSources.INSTANCE);
        event.add("FluidAndItemCraftResult", FluidAndItemCraftResult.class);
        event.add("ClickAction", ClickAction.class);
        event.add("TeamData", TeamData.class);
        event.add("QuestFile", QuestFile.class);
        event.add("Comparator", Comparator.class);
        event.add("StatFormatter", StatFormatter.class);
        event.add("MAAStats", MAAStats.class);
        event.add("EnchantmentHelper", EnchantmentHelper.class);
        event.add("CompactMachineUtil", CompactMachineUtil.class);
        event.add("MobBattleUtil", MobBattleUtil.class);
        event.add("LeaderboardRegistry", LeaderboardRegistry.class);
        event.add("VanillaStatsRegistry", VanillaStatsRegistry.class);
        event.add("Leaderboard", Leaderboard.class);
        event.add("LeaderboardFromStat", Leaderboard.FromStat.class);
        event.add("OfflinePlayerStats", OfflinePlayerStats.class);
        event.add("StatFormatters", StatFormatters.class);
        event.add("ServerAchieveStatTask", ServerAchieveStatTask.class);
        if (event.getType().isClient()) {
            if (FMLEnvironment.dist == Dist.CLIENT && ModList.get().isLoaded("ldlib2")) {
                MAAHud.bind(event);
            }
            event.add("MAAClientEffects", MAAClientEffects.class);
            event.add("RenderHelper", RenderHelper.INSTANCE);
            event.add("ShockwaveStyle", PunchVFXManager.ShockwaveStyle.class);
            event.add("TetraDataProbe", TetraDataProbe.class);
            event.add("MaterialInsightIndex", MaterialInsightIndex.class);
            event.add("MaterialDossierShortcut", MaterialDossierShortcut.class);
            event.add("MaterialInsightText", MaterialInsightText.class);
        }
    }
}
