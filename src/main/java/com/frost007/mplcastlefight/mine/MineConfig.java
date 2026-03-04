package com.frost007.mplcastlefight.mine;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import com.frost007.mplcastlefight.MPLCastleFight;

public class MineConfig {
    private final MPLCastleFight plugin;
    private FileConfiguration config;
    private File configFile;

    private final Map<String, TeamSettings> teamSettingsMap = new HashMap<>();

    public MineConfig(MPLCastleFight plugin) {
        this.plugin = plugin;
        saveDefaultConfig();
        loadConfig();
    }

    private void saveDefaultConfig() {
        if (configFile == null) {
            configFile = new File(plugin.getDataFolder(), "mineconfig.yml");
        }
        if (!configFile.exists()) {
            plugin.saveResource("mineconfig.yml", false);
        }
    }

    public void loadConfig() {
        if (configFile == null) {
            configFile = new File(plugin.getDataFolder(), "mineconfig.yml");
        }
        config = YamlConfiguration.loadConfiguration(configFile);
        teamSettingsMap.clear();

        ConfigurationSection minesSection = config.getConfigurationSection("mines");
        if (minesSection != null) {
            loadTeamSettings("teamA", minesSection.getConfigurationSection("teamA"));
            loadTeamSettings("teamB", minesSection.getConfigurationSection("teamB"));
        }
    }

    private void loadTeamSettings(String team, ConfigurationSection section) {
        if (section == null)
            return;

        int interval = section.getInt("refill-interval", 300);
        double multiplier = section.getDouble("price-multiplier", 1.0);
        Map<Material, Integer> prices = new HashMap<>();

        ConfigurationSection pricesSection = section.getConfigurationSection("buy-prices");
        if (pricesSection != null) {
            for (String key : pricesSection.getKeys(false)) {
                try {
                    Material material = Material.valueOf(key.toUpperCase());
                    int price = pricesSection.getInt(key);
                    prices.put(material, price);
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("Invalid material in mineconfig.yml: " + key);
                }
            }
        }

        Map<Integer, Map<Material, Integer>> refillPatterns = new HashMap<>();
        ConfigurationSection refillSection = section.getConfigurationSection("refill-patterns");
        if (refillSection != null) {
            for (String levelKey : refillSection.getKeys(false)) {
                try {
                    int level = Integer.parseInt(levelKey);
                    ConfigurationSection patternSection = refillSection.getConfigurationSection(levelKey);
                    if (patternSection != null) {
                        Map<Material, Integer> pattern = new HashMap<>();
                        for (String matKey : patternSection.getKeys(false)) {
                            try {
                                Material material = Material.valueOf(matKey.toUpperCase());
                                int weight = patternSection.getInt(matKey);
                                pattern.put(material, weight);
                            } catch (IllegalArgumentException e) {
                                plugin.getLogger()
                                        .warning("Invalid material in mineconfig.yml (refill-patterns): " + matKey);
                            }
                        }
                        refillPatterns.put(level, pattern);
                    }
                } catch (NumberFormatException e) {
                    plugin.getLogger().warning("Invalid level in mineconfig.yml: " + levelKey);
                }
            }
        }

        teamSettingsMap.put(team, new TeamSettings(interval, multiplier, prices, refillPatterns));
    }

    public TeamSettings getSettings(boolean isHuman) {
        return teamSettingsMap.get(isHuman ? "teamA" : "teamB");
    }

    public static class TeamSettings {
        private final int refillInterval;
        private final double priceMultiplier;
        private final Map<Material, Integer> buyPrices;
        private final Map<Integer, Map<Material, Integer>> refillPatterns;

        public TeamSettings(int refillInterval, double priceMultiplier, Map<Material, Integer> buyPrices,
                Map<Integer, Map<Material, Integer>> refillPatterns) {
            this.refillInterval = refillInterval;
            this.priceMultiplier = priceMultiplier;
            this.buyPrices = buyPrices;
            this.refillPatterns = refillPatterns;
        }

        public int getRefillInterval() {
            return refillInterval;
        }

        public double getPriceMultiplier() {
            return priceMultiplier;
        }

        public Map<Material, Integer> getBuyPrices() {
            return buyPrices;
        }

        public Map<Integer, Map<Material, Integer>> getRefillPatterns() {
            return refillPatterns;
        }

        public Map<Material, Integer> getRefillPattern(int level) {
            if (!refillPatterns.containsKey(level)) {
                int lastIndex = refillPatterns.keySet().stream().toList().getLast();
                return refillPatterns.get(lastIndex);
            }
            return refillPatterns.get(level);
        }

        public int getPrice(Material material) {
            return (int) (buyPrices.getOrDefault(material, 0) * priceMultiplier);
        }
    }
}
