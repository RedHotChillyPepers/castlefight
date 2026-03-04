package com.frost007.mplcastlefight;

import com.frost007.mplcastlefight.features.Feature;
import com.frost007.mplcastlefight.features.Trigger;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.InvocationTargetException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class GameConfig {
    private final MPLCastleFight pl;
    private final ConfigurationSection section;
    private final HashMap<Feature, Trigger> triggers = new HashMap<>();

    public GameConfig(MPLCastleFight pl, ConfigurationSection section) {
        this.pl = pl;
        this.section = section;
        if (section.contains("triggers")) {
            ConfigurationSection triggers = section.getConfigurationSection("triggers");
            for (String feature : triggers.getKeys(false)) {
                ConfigurationSection current = triggers.getConfigurationSection(feature);
                String type = current.getString("type");
                try {
                    Class<? extends Trigger> triggerClass = (Class<? extends Trigger>) Class
                            .forName("com.frost007.mplcastlefight.features.triggers." + type);
                    Map<String, String> data = new HashMap<>();
                    for (String key : current.getKeys(false)) {
                        if (key.equalsIgnoreCase("type"))
                            continue;
                        Object o = current.get(key);
                        data.put(key, o instanceof String s ? s : String.valueOf(o));
                    }
                    Trigger t = triggerClass.getDeclaredConstructor(Map.class).newInstance(data);
                    this.triggers.put(Feature.valueOf(feature), t);
                } catch (ClassNotFoundException | NoSuchMethodException | InstantiationException
                        | IllegalAccessException | InvocationTargetException e) {
                    throw new RuntimeException(e);
                }
            }
        }
    }

    public int humanHpBoost() {
        return section.getInt("human-hp-boost", 40);
    }

    public int disableHumanHpBoostTime() {
        return section.getInt("disable-human-hp-boost-time", 1800);
    }

    public int humanGlowingForeverAtTime() {
        return section.getInt("human-glowing-forever-at-time", -1);
    }

    public int humanGlowingFromHeight() {
        return section.getInt("human-glowing-from-height", -100);
    }

    public int zombiesReceiveArrowEvery() {
        return section.getInt("zombies-receive-arrow-every", 30);
    }

    public int endermanReceivePearlEvery() {
        return section.getInt("enderman-receive-pearl-every", 30);
    }

    @Nullable
    public Trigger getTrigger(Feature feature) {
        return this.triggers.get(feature);
    }

    public int zombiesPerPlayers() {
        return section.getInt("zombies-per-players", 1);
    }

    public int gameTime() {
        return section.getInt("game-time", 30); // minutes
    }

    public int startTimerTime() {
        return section.getInt("start-timer-time", 15); // seconds
    }

    public String lobbyServer() {
        return section.getString("lobby-server", "lobby");
    }

    public int playersNeeded() {
        return section.getInt("players-needed", 8);
    }

    public int playersNeededForManualStart() {
        return section.getInt("players-needed-for-manual-start", 5);
    }

    public void playersNeeded(int playersNeeded) {
        section.set("players-needed", playersNeeded);
        pl.saveConfig();
    }

    public int borderAt() {
        return section.getInt("border-at", 20); // minutes
    }

    public int finalBorderSize() {
        return section.getInt("final-border-size", 150); // blocks
    }

    public int borderShrinkingTime() {
        return section.getInt("border-shrinking-time", 150); // blocks
    }

    public int worldRadius() {
        return section.getInt("world-radius", 500); // blocks
    }

    public int humanSpawnProtectionRadius() {
        return section.getInt("human-spawn-protection-radius", 15); // blocks
    }

    public boolean disableZombieDeathMessages() {
        return section.getBoolean("disable-zombie-death-messages", false);
    }

    public boolean zombiesDoNotStarve() {
        return section.getBoolean("zombies-do-not-starve", true);
    }

    public boolean zombiesRespawnNearHuman() {
        return section.getBoolean("zombies-respawn-near-human", true);
    }

    private Location locationFromString(String string) {
        return pl.locationFromString(string);
    }

    public int zombiesReceiveExtraItemsTime() {
        return section.getInt("zombies-receive-extra-items-time", -1);
    }

    public int skeletonsReceivePower1Time() {
        return section.getInt("skeletons-receive-power-1-time", -1);
    }

    public int zombiesReceiveExtraItemsWhenPercentLessThan() {
        return section.getInt("zombies-receive-extra-items-when-percent-less-than", 30);
    }

    public List<ItemStack> zombiesReceiveExtraItems() {
        List<String> items = section.getStringList("zombies-receive-extra-items");

        return items.stream()
                .map((item) -> {
                    Material material = Material.getMaterial(item);
                    if (material == null)
                        return null;
                    ItemStack itemStack = new ItemStack(material, 1);
                    itemStack.editMeta(itemMeta -> itemMeta.getPersistentDataContainer()
                            .set(pl.KIT_ITEM_TAG, PersistentDataType.BOOLEAN, true));
                    return itemStack;
                })
                .filter(Objects::nonNull)
                .toList();
    }

    public int borderTopAt() {
        return section.getInt("border-top-at", 5);
    }

    public int borderTopShrinkingTime() {
        return section.getInt("border-top-shrinking-time", 10); // minutes
    }

    public int borderTopStartY() {
        return section.getInt("border-top-start-y", 320); // y
    }

    public int borderTopEndY() {
        return section.getInt("border-top-end-y", 150); // y
    }

    public int getBorderTopPadding() {
        return section.getInt("border-top-padding", 0);
    }

    public int borderTopDamageMargin() {
        return section.getInt("border-top-damage-margin", 0);
    }

    public double shrinkingBorderTopDamagePerBlock() {
        return section.getDouble("shrinking-border-top-damage-per-block", 0.2);
    }

    public double shrinkedBorderTopDamagePerBlock() {
        return section.getDouble("shrinked-border-top-damage-per-block", 1);
    }

    public int borderBottomAt() {
        return section.getInt("border-bottom-at", 5); // minutes
    }

    public int borderBottomShrinkingTime() {
        return section.getInt("border-bottom-shrinking-time", 10); // minutes
    }

    public int borderBottomStartY() {
        return section.getInt("border-bottom-start-y", -64); // y
    }

    public int borderBottomEndY() {
        return section.getInt("border-bottom-end-y", 0); // y
    }

    public int getBorderBottomPadding() {
        return section.getInt("border-bottom-padding", 0);
    }

    public int borderBottomDamageMargin() {
        return section.getInt("border-bottom-damage-margin", 0);
    }

    public double shrinkingBorderBottomDamagePerBlock() {
        return section.getDouble("shrinking-border-bottom-damage-per-block", 0.2);
    }

    public double shrinkedBorderBottomDamagePerBlock() {
        return section.getDouble("shrinked-border-bottom-damage-per-block", 1);
    }

    public boolean creativePlayersCanInteractWithBlocks() {
        return section.getBoolean("allow-creative-interact-with-blocks", false);
    }

    public int borderWarningFreezeTime() {
        return section.getInt("border-warning-freeze-time", 3);
    }

    public boolean zombiesRegenerateArmor() {
        return section.getBoolean("zombies-regenerate-armor", false);
    }

    public boolean allowedToSleep() {
        return section.getBoolean("allowed-to-sleep", false);
    }

    public float creeperExplosionPower() {
        return (float) section.getDouble("creeper-explosion-power", 5.0f);
    }

    public int creeperExplosionCooldown() {
        return section.getInt("creeper-explosion-cooldown", 5);
    }

    public int creeperExplosionTimer() {
        return section.getInt("creeper-explosion-timer", 3);
    }

    public int creeperAbilityInitialDelay() {
        return section.getInt("creeper-ability-initial-delay", 0);
    }

    public int getBossBarRadius() {
        return section.getInt("king-bossbar-radius", 50);
    }

    public int joinAsSpectatorAfterTime() {
        return section.getInt("join-as-spectator-after-time", 900);
    }

    public int pearlCooldown() {
        return section.getInt("pearl-cooldown", 15);
    }
}
