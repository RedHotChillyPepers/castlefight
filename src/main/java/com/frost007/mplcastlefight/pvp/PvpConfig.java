package com.frost007.mplcastlefight.pvp;

import java.io.File;
import java.util.List;
import java.util.Map;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import com.frost007.mplcastlefight.MPLCastleFight;

public class PvpConfig {
    private final MPLCastleFight plugin;
    private FileConfiguration config;
    private File configFile;

    public PvpConfig(MPLCastleFight plugin) {
        this.plugin = plugin;
        saveDefaultConfig();
        loadConfig();
    }

    private void saveDefaultConfig() {
        if (configFile == null) {
            configFile = new File(plugin.getDataFolder(), "pvpconfig.yml");
        }
        if (!configFile.exists()) {
            plugin.saveResource("pvpconfig.yml", false);
        }
    }

    private void loadConfig() {
        if (configFile == null) {
            configFile = new File(plugin.getDataFolder(), "pvpconfig.yml");
        }
        config = YamlConfiguration.loadConfiguration(configFile);
    }

    public int emeraldIncomeAmount() {
        return config.getInt("economy.capture-points.emerald-income-amount", 25);
    }
    
    public int rubyIncomeAmount() {
        return config.getInt("economy.capture-points.ruby-income-amount", 0);
    }
    
    public int incomeInterval() {
        return config.getInt("economy.capture-points.income-interval", 30);
    }
    
    public int activationDelay() {
        return config.getInt("economy.capture-points.activation-delay", 300);
    }
    
    public int minKillReward() {
        return config.getInt("economy.pvp.kill-reward-min", 200);
    }
    
    public int maxKillReward() {
        return config.getInt("economy.pvp.kill-reward-max", 300);
    }
    
    public int deathPenalty() {
        return config.getInt("economy.pvp.death-penalty", 30);
    }
    
    public int assistReward() {
        return config.getInt("economy.pvp.assist-reward", 20);
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, String>> getCapturePointNames() {
        return (List<Map<String, String>>) config.getList("capture-point-names");
    }

    // Duplicate methods removed to avoid conflicts
}
