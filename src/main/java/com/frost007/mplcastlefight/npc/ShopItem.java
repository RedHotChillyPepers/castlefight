package com.frost007.mplcastlefight.npc;

import org.bukkit.Material;

public class ShopItem {
    private final String id;
    private final String name;
    private final Material material;
    private final int cost;
    private final int rubyCost;

    private final String potionType;

    public ShopItem(String id, String name, Material material, int cost, int rubyCost, String potionType) {
        this.id = id;
        this.name = name;
        this.material = material;
        this.cost = cost;
        this.rubyCost = rubyCost;
        this.potionType = potionType;
    }

    public ShopItem(String id, String name, Material material, int cost, String potionType) {
        this(id, name, material, cost, 0, potionType);
    }

    public ShopItem(String id, String name, Material material, int cost, int rubyCost) {
        this(id, name, material, cost, rubyCost, null);
    }

    public ShopItem(String id, String name, Material material, int cost) {
        this(id, name, material, cost, 0, null);
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name != null ? name : material.name();
    }

    public Material getMaterial() {
        return material;
    }

    public int getCost() {
        return cost;
    }

    public int getRubyCost() {
        return rubyCost;
    }

    public String getPotionType() {
        return potionType;
    }
}
