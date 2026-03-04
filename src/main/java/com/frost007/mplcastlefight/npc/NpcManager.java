package com.frost007.mplcastlefight.npc;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Villager;
import org.bukkit.entity.ZombieVillager;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import com.frost007.mplcastlefight.MPLCastleFight;
import com.frost007.mplcastlefight.scoreboard.TeamType;

public class NpcManager {
    private final MPLCastleFight plugin;
    private final NpcConfig npcConfig;

    public final NamespacedKey NPC_ID_KEY;
    public final NamespacedKey NPC_LEVEL_KEY;
    public final NamespacedKey NPC_DEPOSIT_KEY;
    public final NamespacedKey TRAINER_EMERALD_BALANCE_KEY;
    public final NamespacedKey TRAINER_RUBY_BALANCE_KEY;
    public final NamespacedKey KING_KEY;
    public final NamespacedKey TOWER_TEAM_A_KEY; // Ключ для определения команды башни

    // Коллекции для отслеживания башен
    private final Map<UUID, DefensiveTower> defensiveTowers = new HashMap<>();

    public NpcManager(MPLCastleFight plugin, NpcConfig npcConfig) {
        this.plugin = plugin;
        this.npcConfig = npcConfig;
        this.NPC_ID_KEY = new NamespacedKey(plugin, "npc_id");
        this.NPC_LEVEL_KEY = new NamespacedKey(plugin, "npc_level");
        this.NPC_DEPOSIT_KEY = new NamespacedKey(plugin, "npc_deposit");
        this.TRAINER_EMERALD_BALANCE_KEY = new NamespacedKey(plugin, "trainer_emerald_balance");
        this.TRAINER_RUBY_BALANCE_KEY = new NamespacedKey(plugin, "trainer_ruby_balance");
        this.KING_KEY = new NamespacedKey(plugin, "is_king");
        this.TOWER_TEAM_A_KEY = new NamespacedKey(plugin, "tower_team_a");
    }

    // Методы для управления башнями
    public void registerDefensiveTower(Entity entity, DefensiveTower tower) {
        defensiveTowers.put(entity.getUniqueId(), tower);
    }

    public DefensiveTower getDefensiveTower(Entity entity) {
        return defensiveTowers.get(entity.getUniqueId());
    }

    public void unregisterDefensiveTower(Entity entity) {
        defensiveTowers.remove(entity.getUniqueId());
    }

    public List<DefensiveTower> getAllDefensiveTowers() {
        return new ArrayList<>(defensiveTowers.values());
    }

    public boolean isDefensiveTower(UUID uuid) {
        return defensiveTowers.getOrDefault(uuid, null) != null;
    }

    public @Nullable DefensiveTower getTowerByTeam(TeamType teamType) {
        return getAllDefensiveTowers().stream().filter((t) -> t.getTeamType() == teamType).toList().getFirst();
    }

    public void spawnNpc(String id, Location location, boolean isHuman) {
        spawnNpcInternal(id, 1, location, isHuman);
    }

    private Entity spawnNpcInternal(String id, int level, Location location, boolean isHuman) {
        if (!location.getChunk().isLoaded()) {
            location.getChunk().load();
        }
        com.frost007.mplcastlefight.npc.NpcData data = npcConfig.getNpcData(id, isHuman);
        if (data == null) {
            plugin.getLogger().warning("Attempted to spawn invalid NPC ID: " + id);
            return null;
        }

        EntityType type = data.getType();
        Entity entity = location.getWorld().spawnEntity(location, type);

        entity.setCustomName(formatName(data.getNameTemplate(), level));
        entity.setCustomNameVisible(true);
        entity.setPersistent(true);
        entity.setInvulnerable(true);

        if (entity instanceof LivingEntity living) {
            living.setAI(false);
            living.setSilent(true);
            living.setRemoveWhenFarAway(false);
        }

        // Set profession
        if (entity instanceof Villager villager && data.getProfession() != null) {
            villager.setProfession(data.getProfession());
        } else if (entity instanceof ZombieVillager zombieVillager && data.getProfession() != null) {
            zombieVillager.setVillagerProfession(data.getProfession());
        }

        // Store metadata
        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        pdc.set(NPC_ID_KEY, PersistentDataType.STRING, id);
        pdc.set(NPC_LEVEL_KEY, PersistentDataType.INTEGER, level);

        return entity;
    }

    public LivingEntity spawnKing(String id, Location location) {
        return spawnKing(id, location, null);
    }
    
    public LivingEntity spawnKing(String id, Location location, com.frost007.mplcastlefight.scoreboard.TeamNamesManager teamNamesManager) {
        if (!location.getChunk().isLoaded()) {
            location.getChunk().load();
        }
        com.frost007.mplcastlefight.npc.NpcData data = npcConfig.getKingData(id);
        if (data == null) {
            plugin.getLogger().warning("Attempted to spawn invalid King ID: " + id);
            return null;
        }

        EntityType type = data.getType();
        Entity entity = location.getWorld().spawnEntity(location, type);

        String nameTemplate;
        if (teamNamesManager != null) {
            // Use dynamic team names if provided
            if (id.equals("teamA")) {
                nameTemplate = teamNamesManager.getTeamAKingTitle() + " " + teamNamesManager.getTeamANameGenitive();
            } else if (id.equals("teamB")) {
                nameTemplate = teamNamesManager.getTeamBKingTitle() + " " + teamNamesManager.getTeamBNameGenitive();
            } else {
                nameTemplate = data.getNameTemplate();
            }
        } else {
            nameTemplate = data.getNameTemplate();
        }

        entity.setCustomName(ChatColor.translateAlternateColorCodes('&', nameTemplate));
        entity.setCustomNameVisible(true);
        entity.setPersistent(true);
        entity.setInvulnerable(false); // Kings are fightable

        if (entity instanceof LivingEntity living) {
            living.setAI(false);
            living.setSilent(true);
            living.setRemoveWhenFarAway(false);

            if (data.getHealth() > 0) {
                org.bukkit.attribute.AttributeInstance healthAttr = living
                        .getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH);
                if (healthAttr != null) {
                    healthAttr.setBaseValue(data.getHealth());
                    living.setHealth(data.getHealth());
                }
            }

            if (data.getArmor() > 0) {
                org.bukkit.attribute.AttributeInstance armorAttr = living
                        .getAttribute(org.bukkit.attribute.Attribute.ARMOR);
                if (armorAttr != null) {
                    armorAttr.setBaseValue(data.getArmor());
                }
            }
        }

        // Set profession
        if (entity instanceof Villager villager && data.getProfession() != null) {
            villager.setProfession(data.getProfession());
        } else if (entity instanceof ZombieVillager zombieVillager && data.getProfession() != null) {
            zombieVillager.setVillagerProfession(data.getProfession());
        }

        // Store metadata
        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        pdc.set(NPC_ID_KEY, PersistentDataType.STRING, id);
        pdc.set(KING_KEY, PersistentDataType.BYTE, (byte) 1);

        // Equip Armor
        // if (entity instanceof LivingEntity living) {
        //     boolean isHumanKing = id.equals("teamA"); // Changed from "humansking" to "teamA"
        //     Color armorColor = isHumanKing ? Color.BLUE : Color.RED;
        //     EntityEquipment equipment = living.getEquipment();
        //     if (equipment != null) {
        //         equipment.setHelmet(createKingArmor(Material.LEATHER_HELMET, armorColor));
        //         equipment.setChestplate(createKingArmor(Material.LEATHER_CHESTPLATE, armorColor));
        //         equipment.setLeggings(createKingArmor(Material.LEATHER_LEGGINGS, armorColor));
        //         equipment.setBoots(createKingArmor(Material.LEATHER_BOOTS, armorColor));

        //         equipment.setHelmetDropChance(0f);
        //         equipment.setChestplateDropChance(0f);
        //         equipment.setLeggingsDropChance(0f);
        //         equipment.setBootsDropChance(0f);
        //     }
        // }
        return (LivingEntity) entity;
    }

    private ItemStack createKingArmor(Material material, Color color) {
        ItemStack item = new ItemStack(material);
        org.bukkit.inventory.meta.ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            // Check if the armor is leather armor (which supports color)
            if (meta instanceof LeatherArmorMeta leatherMeta) {
                leatherMeta.setColor(color);
                meta = leatherMeta;
            }
            meta.setUnbreakable(true);
            meta.addEnchant(Enchantment.FIRE_PROTECTION, 3, true);
            meta.addEnchant(Enchantment.BLAST_PROTECTION, 3, true);
            meta.addEnchant(Enchantment.PROJECTILE_PROTECTION, 3, true);
            meta.addEnchant(Enchantment.THORNS, 1, true);
            item.setItemMeta(meta);
        }
        return item;
    }

    public ItemStack createKingArmorSet(Material helmetMat, Material chestplateMat, Material leggingsMat, Material bootsMat, Color color) {
        ItemStack[] armorSet = new ItemStack[4];
        armorSet[0] = createKingArmor(helmetMat, color);
        armorSet[1] = createKingArmor(chestplateMat, color);
        armorSet[2] = createKingArmor(leggingsMat, color);
        armorSet[3] = createKingArmor(bootsMat, color);
        return armorSet[0]; // Return helmet as representative item
    }

    public void updateKingHealth(LivingEntity king, double newHealth) {
        // Ограничение максимального здоровья корля
        double maxHealth = 500.0;
        if (newHealth > maxHealth) {
            newHealth = maxHealth;
        }
        org.bukkit.attribute.AttributeInstance healthAttr = king.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH);
        if (healthAttr != null) {
            healthAttr.setBaseValue(newHealth);
            // Восстанавливаем здоровье до нового максимального значения, если текущее превышает
            if (king.getHealth() > newHealth) {
                king.setHealth(newHealth);
            }
        }
    }

    public void updateKingArmor(LivingEntity king, double newArmor) {
        // Ограничение максимальной брони корля
        double maxArmor = 40.0;
        if (newArmor > maxArmor) {
            newArmor = maxArmor;
        }
        org.bukkit.attribute.AttributeInstance armorAttr = king.getAttribute(org.bukkit.attribute.Attribute.ARMOR);
        if (armorAttr != null) {
            armorAttr.setBaseValue(newArmor);
        }
    }

    /**
     * Создает комплект брони для корля с заданным материалом и цветом
     */
    public ItemStack[] createCompleteKingArmorSet(Material material, Color color) {
        ItemStack[] armorSet = new ItemStack[4];
        armorSet[0] = createKingArmor(getMatchingHelmet(material), color); // helmet
        armorSet[1] = createKingArmor(material, color); // chestplate
        armorSet[2] = createKingArmor(getMatchingLeggings(material), color); // leggings
        armorSet[3] = createKingArmor(getMatchingBoots(material), color); // boots
        return armorSet;
    }

    /**
     * Возвращает соответствующий тип шлема для материала брони
     */
    private Material getMatchingHelmet(Material bodyArmorMaterial) {
        switch (bodyArmorMaterial) {
            case LEATHER_CHESTPLATE: return Material.LEATHER_HELMET;
            case CHAINMAIL_CHESTPLATE: return Material.CHAINMAIL_HELMET;
            case IRON_CHESTPLATE: return Material.IRON_HELMET;
            case DIAMOND_CHESTPLATE: return Material.DIAMOND_HELMET;
            case NETHERITE_CHESTPLATE: return Material.NETHERITE_HELMET;
            default: return Material.LEATHER_HELMET; // fallback
        }
    }

    /**
     * Возвращает соответствующий тип понож для материала брони
     */
    private Material getMatchingLeggings(Material bodyArmorMaterial) {
        switch (bodyArmorMaterial) {
            case LEATHER_CHESTPLATE: return Material.LEATHER_LEGGINGS;
            case CHAINMAIL_CHESTPLATE: return Material.CHAINMAIL_LEGGINGS;
            case IRON_CHESTPLATE: return Material.IRON_LEGGINGS;
            case DIAMOND_CHESTPLATE: return Material.DIAMOND_LEGGINGS;
            case NETHERITE_CHESTPLATE: return Material.NETHERITE_LEGGINGS;
            default: return Material.LEATHER_LEGGINGS; // fallback
        }
    }

    /**
     * Возвращает соответствующий тип ботинок для материала брони
     */
    private Material getMatchingBoots(Material bodyArmorMaterial) {
        switch (bodyArmorMaterial) {
            case LEATHER_CHESTPLATE: return Material.LEATHER_BOOTS;
            case CHAINMAIL_CHESTPLATE: return Material.CHAINMAIL_BOOTS;
            case IRON_CHESTPLATE: return Material.IRON_BOOTS;
            case DIAMOND_CHESTPLATE: return Material.DIAMOND_BOOTS;
            case NETHERITE_CHESTPLATE: return Material.NETHERITE_BOOTS;
            default: return Material.LEATHER_BOOTS; // fallback
        }
    }

    private String formatName(String template, int level) {
        return ChatColor.translateAlternateColorCodes('&', template.replace("%level%", String.valueOf(level)));
    }

    public void updateNpcName(Entity entity, int newLevel) {
        String id = getNpcId(entity);
        if (id == null)
            return;

        boolean isHuman = isNpcHuman(entity);
        com.frost007.mplcastlefight.npc.NpcData data = npcConfig.getNpcData(id, isHuman);
        if (data == null)
            return;

        String name = formatName(data.getNameTemplate(), newLevel);

        entity.setCustomName(name);
    }

    public String getNpcId(Entity entity) {
        return entity.getPersistentDataContainer().get(NPC_ID_KEY, PersistentDataType.STRING);
    }

    public int getNpcLevel(Entity entity) {
        return entity.getPersistentDataContainer().getOrDefault(NPC_LEVEL_KEY, PersistentDataType.INTEGER, 1);
    }

    public boolean isNpcHuman(Entity entity) {
        return entity.getType() == EntityType.VILLAGER;
    }

    public Entity levelUpNpc(Entity entity) {
        int currentLevel = getNpcLevel(entity);
        int newLevel = currentLevel + 1;

        // При повышении уровня вычитаем стоимость улучшения из депозита
        NpcData data = npcConfig.getNpcData(getNpcId(entity));
        if (data != null) {
            long upgradeCost = data.getUpgradeCost(currentLevel);
            long currentDeposit = getNpcDeposit(entity);
            long newDeposit = Math.max(0, currentDeposit - upgradeCost);
            setNpcDeposit(entity, newDeposit);
        }

        updateNpcName(entity, newLevel);
        entity.getPersistentDataContainer().set(NPC_LEVEL_KEY, PersistentDataType.INTEGER, newLevel);
        return entity;
    }

    public int getNpcLevelByName(String id, boolean isHuman) {
        World world = plugin.getGame().getWorld().getWorld();
        for (Entity entity : world.getEntities()) {
            String npcId = getNpcId(entity);
            if (npcId != null && npcId.equals(id)) {
                boolean entityIsHuman = isNpcHuman(entity);
                if (entityIsHuman == isHuman) {
                    return getNpcLevel(entity);
                }
            }
        }
        return 1; // Default level
    }

    public void addDeposit(Entity entity, long coins) {
        String id = getNpcId(entity);
        if (id == null) return;
        
        // Получаем текущий депозит из PDC сущности и увеличиваем его
        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        long currentDeposit = pdc.getOrDefault(NPC_DEPOSIT_KEY, PersistentDataType.LONG, 0L);
        pdc.set(NPC_DEPOSIT_KEY, PersistentDataType.LONG, currentDeposit + coins);
    }
    
    public long getNpcDeposit(Entity entity) {
        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        return pdc.getOrDefault(NPC_DEPOSIT_KEY, PersistentDataType.LONG, 0L);
    }
    
    public void setNpcDeposit(Entity entity, long deposit) {
        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        pdc.set(NPC_DEPOSIT_KEY, PersistentDataType.LONG, deposit);
    }

    // Methods for trainer balance management
    public void addTrainerEmeraldBalance(Entity entity, long amount) {
        String id = getNpcId(entity);
        if (id == null || !"kingtrainer".equals(id)) return;
        
        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        long currentBalance = pdc.getOrDefault(TRAINER_EMERALD_BALANCE_KEY, PersistentDataType.LONG, 0L);
        pdc.set(TRAINER_EMERALD_BALANCE_KEY, PersistentDataType.LONG, currentBalance + amount);
    }

    public void addTrainerRubyBalance(Entity entity, long amount) {
        String id = getNpcId(entity);
        if (id == null || !"kingtrainer".equals(id)) return;
        
        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        long currentBalance = pdc.getOrDefault(TRAINER_RUBY_BALANCE_KEY, PersistentDataType.LONG, 0L);
        pdc.set(TRAINER_RUBY_BALANCE_KEY, PersistentDataType.LONG, currentBalance + amount);
    }

    public long getTrainerEmeraldBalance(Entity entity) {
        String id = getNpcId(entity);
        if (id == null || !"kingtrainer".equals(id)) return 0;
        
        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        return pdc.getOrDefault(TRAINER_EMERALD_BALANCE_KEY, PersistentDataType.LONG, 0L);
    }

    public long getTrainerRubyBalance(Entity entity) {
        String id = getNpcId(entity);
        if (id == null || !"kingtrainer".equals(id)) return 0;
        
        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        return pdc.getOrDefault(TRAINER_RUBY_BALANCE_KEY, PersistentDataType.LONG, 0L);
    }

    public boolean subtractFromTrainerBalance(Entity entity, long emeraldCost, long scrapCost) {
        String id = getNpcId(entity);
        if (id == null || !"kingtrainer".equals(id)) return false;
        
        long currentEmeraldBalance = getTrainerEmeraldBalance(entity);
        long currentRubyBalance = getTrainerRubyBalance(entity);
        
        if (currentEmeraldBalance >= emeraldCost && currentRubyBalance >= scrapCost) {
            PersistentDataContainer pdc = entity.getPersistentDataContainer();
            pdc.set(TRAINER_EMERALD_BALANCE_KEY, PersistentDataType.LONG, currentEmeraldBalance - emeraldCost);
            pdc.set(TRAINER_RUBY_BALANCE_KEY, PersistentDataType.LONG, currentRubyBalance - scrapCost);
            return true;
        }
        return false;
    }

    public NpcConfig getConfig() {
        return npcConfig;
    }

    public MPLCastleFight getPlugin() {
        return plugin;
    }
}
