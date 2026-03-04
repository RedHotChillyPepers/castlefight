package com.frost007.mplcastlefight.npc;

import com.frost007.mplcastlefight.MPLCastleFight;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.ZombieVillager;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;

public class NpcConfig {
    private final MPLCastleFight plugin;
    private FileConfiguration config;
    private File configFile;
    private final Map<String, NpcData> teamAnpcDataMap = new HashMap<>();
    private final Map<String, NpcData> teamBnpcDataMap = new HashMap<>();
    private final Map<String, NpcData> kingsMap = new HashMap<>();

    public NpcConfig(MPLCastleFight plugin) {
        this.plugin = plugin;
        saveDefaultConfig();
        loadConfig();
    }

    private void saveDefaultConfig() {
        if (configFile == null) {
            configFile = new File(plugin.getDataFolder(), "npcsconfig.yml");
        }
        if (!configFile.exists()) {
            plugin.saveResource("npcsconfig.yml", false);
        }
    }

    public void loadConfig() {
        if (configFile == null) {
            configFile = new File(plugin.getDataFolder(), "npcsconfig.yml");
        }
        config = YamlConfiguration.loadConfiguration(configFile);
        teamAnpcDataMap.clear();
        teamBnpcDataMap.clear();

        // Load human NPCs
        loadNpcSection("teamA_npcs", teamAnpcDataMap);

        // Load monster NPCs
        loadNpcSection("teamB_npcs", teamBnpcDataMap);

        // Load kings
        loadNpcSection("kings", kingsMap);
        
        // Load defensive towers (special handling for team-specific configs)
        loadDefensiveTowerConfig();
    }

    private void loadDefensiveTowerConfig() {
        ConfigurationSection towerSection = config.getConfigurationSection("defensive_tower");
        if (towerSection != null) {
            // Load general tower config
            NpcData generalTowerData = loadSingleNpcData("defensive_tower", towerSection);
            if (generalTowerData != null) {
                teamAnpcDataMap.put("defensive_tower", generalTowerData);
                teamBnpcDataMap.put("defensive_tower", generalTowerData);
            }
            
            // Check for team-specific configurations
            ConfigurationSection teamASection = towerSection.getConfigurationSection("teamA");
            if (teamASection != null) {
                NpcData teamATowerData = loadSingleNpcData("defensive_tower", teamASection);
                if (teamATowerData != null) {
                    teamAnpcDataMap.put("defensive_tower", teamATowerData);
                }
            }
            
            ConfigurationSection teamBSection = towerSection.getConfigurationSection("teamB");
            if (teamBSection != null) {
                NpcData teamBTowerData = loadSingleNpcData("defensive_tower", teamBSection);
                if (teamBTowerData != null) {
                    teamBnpcDataMap.put("defensive_tower", teamBTowerData);
                }
            }
        }
    }

    private NpcData loadSingleNpcData(String id, ConfigurationSection npcSection) {
        if (npcSection == null) return null;
        try {
            String name = npcSection.getString("name", "NPC");
            NpcData data = new NpcData(id);
            data.setNameTemplate(name);

            try {
                String typeStr = npcSection.getString("type", "PLAYER");
                data.setType(org.bukkit.entity.EntityType.valueOf(typeStr));
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Invalid entity type for NPC " + id);
            }

            if (npcSection.contains("profession")) {
                try {
                    String profStr = npcSection.getString("profession");
                    data.setProfession(org.bukkit.entity.Villager.Profession.valueOf(profStr));
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("Invalid profession for NPC " + id);
                }
            }

            if (npcSection.isConfigurationSection("skin")) {
                ConfigurationSection skinSection = npcSection.getConfigurationSection("skin");
                data.setSkinTexture(skinSection.getString("texture", ""));
                data.setSkinSignature(skinSection.getString("signature", ""));
            }

            if (npcSection.contains("health")) {
                data.setHealth(npcSection.getDouble("health"));
            }
            if (npcSection.contains("armor")) {
                data.setArmor(npcSection.getDouble("armor"));
            }
            if (npcSection.contains("damage_radius")) {
                data.setDamageRadius(npcSection.getDouble("damage_radius"));
            }
            if (npcSection.contains("damage_interval")) {
                data.setDamageInterval(npcSection.getDouble("damage_interval"));
            }
            if (npcSection.contains("damage_per_hit")) {
                data.setDamagePerHit(npcSection.getDouble("damage_per_hit"));
            }

            return data;
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Error loading NPC config for " + id, e);
            return null;
        }
    }

    private void loadNpcSection(String sectionName, Map<String, NpcData> targetMap) {
        ConfigurationSection npcsSection = config.getConfigurationSection(sectionName);
        if (npcsSection != null) {
            for (String key : npcsSection.getKeys(false)) {
                try {
                    ConfigurationSection npcSection = npcsSection.getConfigurationSection(key);
                    if (npcSection == null)
                        continue;

                    String name = npcSection.getString("name", "NPC");
                    NpcData data = new NpcData(key);
                    data.setNameTemplate(name);

                    try {
                        String typeStr = npcSection.getString("type", "PLAYER");
                        data.setType(org.bukkit.entity.EntityType.valueOf(typeStr));
                    } catch (IllegalArgumentException e) {
                        plugin.getLogger().warning("Invalid entity type for NPC " + key);
                    }

                    if (npcSection.contains("profession")) {
                        try {
                            String profStr = npcSection.getString("profession");
                            data.setProfession(org.bukkit.entity.Villager.Profession.valueOf(profStr));
                        } catch (IllegalArgumentException e) {
                            plugin.getLogger().warning("Invalid profession for NPC " + key);
                        }
                    }

                    if (npcSection.isConfigurationSection("skin")) {
                        ConfigurationSection skinSection = npcSection.getConfigurationSection("skin");
                        data.setSkinTexture(skinSection.getString("texture", ""));
                        data.setSkinSignature(skinSection.getString("signature", ""));
                    }

                    if (npcSection.contains("health")) {
                        data.setHealth(npcSection.getDouble("health"));
                    }
                    if (npcSection.contains("armor")) {
                        data.setArmor(npcSection.getDouble("armor"));
                    }

                    ConfigurationSection levelsSection = npcSection.getConfigurationSection("levels");
                    if (levelsSection != null) {
                        for (String levelKey : levelsSection.getKeys(false)) {
                            int level = Integer.parseInt(levelKey);
                            ConfigurationSection levelSection = levelsSection.getConfigurationSection(levelKey);
                            if (levelSection == null)
                                continue;

                            int cost = levelSection.getInt("cost", 0);
                            List<ShopItem> items = new ArrayList<>();

                            ConfigurationSection itemsSection = levelSection.getConfigurationSection("items");
                            if (itemsSection != null) {
                                for (String itemKey : itemsSection.getKeys(false)) {
                                    ConfigurationSection itemSection = itemsSection.getConfigurationSection(itemKey);
                                    if (itemSection == null)
                                        continue;
                                    String itemName = itemSection.getString("name"); // Can be null
                                    String matName = itemSection.getString("material");
                                    Material material = Material.valueOf(matName);
                                    int itemCost = itemSection.getInt("cost");
                                    int rubyCost = itemSection.getInt("ruby-cost", 0); // Get ruby cost, default to 0
                                    String potionType = itemSection.getString("potion_type");
                                    items.add(new ShopItem(itemKey, itemName, material, itemCost, rubyCost, potionType));
                                }
                            }
                            data.addLevel(level, cost, items);
                        }
                    }
                    targetMap.put(key, data);
                } catch (Exception e) {
                    plugin.getLogger().log(Level.SEVERE,
                            "Error loading NPC config for " + key + " in section " + sectionName, e);
                }
            }
        }
    }

    public NpcData getNpcData(String id) {
        return teamAnpcDataMap.get(id);
    }

    public NpcData getNpcData(String id, boolean isHuman) {
        return isHuman ? teamAnpcDataMap.get(id) : teamBnpcDataMap.get(id);
    }

    public NpcData getKingData(String id) {
        return kingsMap.get(id);
    }

    public String getMenuTitle() {
        return "%npc_name%";
    }

    public int getMenuSize() {
        return 27;
    }

    public String getUpgradeButtonName() {
        return "пополнить баланс для повышения уровня";
    }

    public Material getUpgradeButtonMaterial() {
        return Material.EXPERIENCE_BOTTLE;
    }

    public int getUpgradeButtonSlot() {
        return 22;
    }

    public Set<Material> getAllSoldMaterials() {
        Set<Material> materials = new HashSet<>();
        for (NpcData data : teamAnpcDataMap.values()) {
            materials.addAll(data.getSoldMaterials());
        }
        for (NpcData data : teamBnpcDataMap.values()) {
            materials.addAll(data.getSoldMaterials());
        }
        for (NpcData data : kingsMap.values()) {
            materials.addAll(data.getSoldMaterials());
        }
        return materials;
    }
}
