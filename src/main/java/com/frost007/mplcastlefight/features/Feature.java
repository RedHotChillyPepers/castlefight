package com.frost007.mplcastlefight.features;

import com.frost007.mplcastlefight.MPLCastleFight;
import org.bukkit.ChatColor;

public enum Feature {
    MOBS_GIVE_HUNGER_ON_HIT("Удары %mob% теперь накладывают голод на людей!"),
    MOBS_HAVE_NO_MINING_FATIGURE("%mob% больше не получают эффект усталости!"),
    HIDE_MOBS_NAMES("%mob% теперь не показывают свой ник!"),
    GOLEMS_ATTACK_MOBS("%mob% теперь могут быть атакованы железными големами!"),
    COOKED_FOOD_FROM_ANIMALS("Еда с мобов выпадает сразу приготовленная!"),
    MOBS_IMMUNE_TO_TARGETING("%mob% теперь не привлекают мобов!"),
    WOLVES_ATTACK_MOBS("%mob% теперь могут быть атакованы волками!"),
    MOBS_PROJECTILES_GIVE_POISON("%mob% теперь дают отравление при попадании стрелой!");

    private final String message;

    public String getMessage() {
        return MPLCastleFight.getInstance()
                .getStrings()
                .getString("feature."+name(), message)
                .replace("%mob%", ChatColor.GREEN + "Монстры");
    }

    Feature(String message) {
        this.message = message;
    }
}
