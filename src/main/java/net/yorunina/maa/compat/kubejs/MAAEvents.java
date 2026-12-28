package net.yorunina.maa.compat.kubejs;

import dev.latvian.mods.kubejs.event.EventGroup;
import dev.latvian.mods.kubejs.event.EventHandler;
import dev.latvian.mods.kubejs.event.Extra;
import dev.latvian.mods.kubejs.typings.desc.TypeDescJS;
import net.yorunina.maa.compat.kubejs.events.*;

public class MAAEvents {
    public static EventGroup MAA_GROUP = EventGroup.of("MAAEvents");
    public static final EventHandler ENTITY_TICK = MAA_GROUP
            .server("entityTick", () -> EntityTickEventJS.class)
            .extra(new Extra().required().transformer(EntityTickEventJS::schedule)
                    .describeType(ctx -> TypeDescJS.NUMBER.or(TypeDescJS.object()
                            .add("interval", TypeDescJS.NUMBER).add("nbt", ctx.javaType(NBTFilter.class)))));
    public static EventHandler ITEM_COOLDOWN_STARTED = MAA_GROUP
            .server("itemCooldownStarted", () -> ItemCooldownStartedEventJS.class);
    public static EventHandler TEXT_INPUT_TASK_SUBMIT = MAA_GROUP
            .server("textInputTaskSubmit", () -> TextInputTaskSubmitJS.class)
            .extra(Extra.STRING);

    public static EventHandler CAULDRON_CRAFT_EVENT = MAA_GROUP
            .server("cauldronCraft", () -> CauldronCraftEventJS.class);
    public static EventHandler FTB_QUEST_CHECK_REPEATABLE = MAA_GROUP
            .server("ftbQuestCheckRepeatable", () -> FTBQuestCheckRepeatableJS.class).hasResult().extra(Extra.STRING);
    public static EventHandler FTB_CUSTOM_ITEM_FILTER = MAA_GROUP
            .server("ftbCustomItemFilter", () -> FTBCustomItemFilterJS.class).extra(Extra.STRING);
    public static EventHandler VILLAGER_UPDATE_SPECIAL_PRICES = MAA_GROUP
            .server("villagerUpdateSpecialPrices", () -> VillagerUpdateSpecialPrices.class);
    public static EventHandler PLAYER_DIMENSION_CHANGE = MAA_GROUP
            .server("playerDimensionChange", () -> PlayerDimensionChangeEventJS.class).hasResult();
    public static EventHandler FISHING_RETRIEVE = MAA_GROUP
            .server("fishingRetrieve", () -> FishingRetrieveEventJS.class).hasResult();
    public static EventHandler REGISTRY_LEADERBOARDS_EVENT = MAA_GROUP
            .startup("registryLeaderboards", () -> LeaderboardRegistryEventJS.class);
    public static EventHandler CAN_ULTIMINE = MAA_GROUP
            .common("canUltimine", () -> CanUltimineEventJS.class).hasResult();
    public static EventHandler LIGHTMANS_TERMINAL_VISIBILITY = MAA_GROUP
            .common("lightmansTerminalVisibility", () -> LightmansTerminalVisibilityEventJS.class);
    public static EventHandler ATTRIBUTES_LIB_DODGE = MAA_GROUP
            .server("attributesLibDodge", () -> AttributesLibDodgeEventJS.class);
    public static final EventHandler DAMAGE_TYPE_CONVERSION = MAA_GROUP
            .server("damageTypeConversion", () -> DamageTypeConversionEventJS.class);
    public static final EventHandler DAMAGE_AFTER = MAA_GROUP
            .server("damageAfter", () -> DamageAfterEventJS.class);
}
