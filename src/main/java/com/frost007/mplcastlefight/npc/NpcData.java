package com.frost007.mplcastlefight.npc;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.bukkit.Material;

public class NpcData {
    private final String id;
    private String nameTemplate;
    private final Map<Integer, Integer> levelCosts = new HashMap<>();
    private final Map<Integer, List<ShopItem>> levelItems = new HashMap<>();
    private String skinTexture;
    private String skinSignature;
    private org.bukkit.entity.EntityType type = org.bukkit.entity.EntityType.PLAYER;
    private org.bukkit.entity.Villager.Profession profession;
    private double health = -1;
    private double armor = -1;
    private double damageRadius = 10.0;
    private double damageInterval = 5.0;
    private double damagePerHit = 10.0;
    private long deposit = 0;

    public org.bukkit.entity.EntityType getType() {
        return type;
    }

    public void setType(org.bukkit.entity.EntityType type) {
        this.type = type;
    }

    public org.bukkit.entity.Villager.Profession getProfession() {
        return profession;
    }

    public void setProfession(org.bukkit.entity.Villager.Profession profession) {
        this.profession = profession;
    }

    public NpcData(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public String getNameTemplate() {
        return nameTemplate;
    }

    public void setNameTemplate(String nameTemplate) {
        this.nameTemplate = nameTemplate;
    }

    public String getSkinTexture() {
        return skinTexture;
    }

    public void setSkinTexture(String skinTexture) {
        this.skinTexture = skinTexture;
    }

    public String getSkinSignature() {
        return skinSignature;
    }

    public void setSkinSignature(String skinSignature) {
        this.skinSignature = skinSignature;
    }

    public void addLevel(int level, int cost, List<ShopItem> items) {
        levelCosts.put(level, cost);
        levelItems.put(level, items);
    }

    public int getUpgradeCost(int currentLevel) {
        return levelCosts.getOrDefault(currentLevel + 1, -1);
    }

    public List<ShopItem> getItemsForLevel(int level) {
        return levelItems.get(level);
    }

    public int getMaxLevel() {
        return levelCosts.keySet().stream().mapToInt(v -> v).max().orElse(1);
    }

    public Set<Material> getSoldMaterials() {
        Set<Material> materials = new HashSet<>();
        for (List<ShopItem> items : levelItems.values()) {
            if (items == null)
                continue;
            for (ShopItem item : items) {
                materials.add(item.getMaterial());
            }
        }
        return materials;
    }

    public double getHealth() {
        return health;
    }

    public void setHealth(double health) {
        this.health = health;
    }

    public double getArmor() {
        return armor;
    }

    public void setArmor(double armor) {
        this.armor = armor;
    }

    public double getDamageRadius() {
        return damageRadius;
    }

    public void setDamageRadius(double damageRadius) {
        this.damageRadius = damageRadius;
    }

    public double getDamageInterval() {
        return damageInterval;
    }

    public void setDamageInterval(double damageInterval) {
        this.damageInterval = damageInterval;
    }

    public double getDamagePerHit() {
        return damagePerHit;
    }

    public void setDamagePerHit(double damagePerHit) {
        this.damagePerHit = damagePerHit;
    }

    public long getDeposit() {
        return deposit;
    }

    public void setDeposit(long deposit) {
        this.deposit = deposit;
    }

    public void addDeposit(long deposit) {
        this.deposit += deposit;
    }
}
