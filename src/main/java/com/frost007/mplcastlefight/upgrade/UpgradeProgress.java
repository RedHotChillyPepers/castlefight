package com.frost007.mplcastlefight.upgrade;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

public class UpgradeProgress {
    
    public enum ArmorTier {
        LEATHER(Material.LEATHER_HELMET, Material.LEATHER_CHESTPLATE, Material.LEATHER_LEGGINGS, Material.LEATHER_BOOTS),
        IRON(Material.IRON_HELMET, Material.IRON_CHESTPLATE, Material.IRON_LEGGINGS, Material.IRON_BOOTS),
        DIAMOND(Material.DIAMOND_HELMET, Material.DIAMOND_CHESTPLATE, Material.DIAMOND_LEGGINGS, Material.DIAMOND_BOOTS),
        NETHERITE(Material.NETHERITE_HELMET, Material.NETHERITE_CHESTPLATE, Material.NETHERITE_LEGGINGS, Material.NETHERITE_BOOTS);
        
        private final Material helmet;
        private final Material chestplate;
        private final Material leggings;
        private final Material boots;
        
        ArmorTier(Material helmet, Material chestplate, Material leggings, Material boots) {
            this.helmet = helmet;
            this.chestplate = chestplate;
            this.leggings = leggings;
            this.boots = boots;
        }
        
        public Material getHelmet() { return helmet; }
        public Material getChestplate() { return chestplate; }
        public Material getLeggings() { return leggings; }
        public Material getBoots() { return boots; }
        
        public static ArmorTier getByMaterial(Material material) {
            for (ArmorTier tier : values()) {
                if (material == tier.helmet || material == tier.chestplate || 
                    material == tier.leggings || material == tier.boots) {
                    return tier;
                }
            }
            return null;
        }
    }
    
    public enum WeaponTier {
        STONE(Material.STONE_SWORD, Material.STONE_AXE),
        IRON(Material.IRON_SWORD, Material.IRON_AXE),
        DIAMOND(Material.DIAMOND_SWORD, Material.DIAMOND_AXE),
        NETHERITE(Material.NETHERITE_SWORD, Material.NETHERITE_AXE);
        
        private final Material[] materials;
        
        WeaponTier(Material... materials) {
            this.materials = materials;
        }
        
        public Material[] getMaterials() { return materials; }
        
        public static WeaponTier getByMaterial(Material material) {
            for (WeaponTier tier : values()) {
                for (Material mat : tier.materials) {
                    if (material == mat) {
                        return tier;
                    }
                }
            }
            return null;
        }
    }
    
    // Отслеживание прогресса по каждому элементу брони отдельно
    private boolean leatherHelmetUpgraded = true;
    private boolean leatherChestplateUpgraded = true;
    private boolean leatherLeggingsUpgraded = true;
    private boolean leatherBootsUpgraded = true;
    
    private boolean ironHelmetUpgraded = false;
    private boolean ironChestplateUpgraded = false;
    private boolean ironLeggingsUpgraded = false;
    private boolean ironBootsUpgraded = false;
    
    private boolean diamondHelmetUpgraded = false;
    private boolean diamondChestplateUpgraded = false;
    private boolean diamondLeggingsUpgraded = false;
    private boolean diamondBootsUpgraded = false;
    
    private boolean netheriteHelmetUpgraded = false;
    private boolean netheriteChestplateUpgraded = false;
    private boolean netheriteLeggingsUpgraded = false;
    private boolean netheriteBootsUpgraded = false;
    
    private WeaponTier maxWeaponTier = WeaponTier.STONE;
    
    public void updateArmorProgress(ItemStack armorPiece) {
        if (armorPiece == null) return;
        
        Material type = armorPiece.getType();
        ArmorTier currentTier = ArmorTier.getByMaterial(type);
        if (currentTier == null) return;
        
        // Отмечаем конкретный элемент как улучшенный
        switch (currentTier) {
            case LEATHER -> {
                if (type == currentTier.getHelmet()) leatherHelmetUpgraded = true;
                else if (type == currentTier.getChestplate()) leatherChestplateUpgraded = true;
                else if (type == currentTier.getLeggings()) leatherLeggingsUpgraded = true;
                else if (type == currentTier.getBoots()) leatherBootsUpgraded = true;
            }
            case IRON -> {
                if (type == currentTier.getHelmet()) ironHelmetUpgraded = true;
                else if (type == currentTier.getChestplate()) ironChestplateUpgraded = true;
                else if (type == currentTier.getLeggings()) ironLeggingsUpgraded = true;
                else if (type == currentTier.getBoots()) ironBootsUpgraded = true;
            }
            case DIAMOND -> {
                if (type == currentTier.getHelmet()) diamondHelmetUpgraded = true;
                else if (type == currentTier.getChestplate()) diamondChestplateUpgraded = true;
                else if (type == currentTier.getLeggings()) diamondLeggingsUpgraded = true;
                else if (type == currentTier.getBoots()) diamondBootsUpgraded = true;
            }
            case NETHERITE -> {
                if (type == currentTier.getHelmet()) netheriteHelmetUpgraded = true;
                else if (type == currentTier.getChestplate()) netheriteChestplateUpgraded = true;
                else if (type == currentTier.getLeggings()) netheriteLeggingsUpgraded = true;
                else if (type == currentTier.getBoots()) netheriteBootsUpgraded = true;
            }
        }
    }
    
    public void updateWeaponProgress(ItemStack weapon) {
        if (weapon == null) return;
        
        WeaponTier currentTier = WeaponTier.getByMaterial(weapon.getType());
        if (currentTier != null && currentTier.ordinal() > maxWeaponTier.ordinal()) {
            maxWeaponTier = currentTier;
        }
    }
    
    public ArmorTier getMaxCompleteArmorTier() {
        // Проверяем, все ли элементы брони улучшены до определенного уровня
        if (isAllArmorPiecesUpgraded(ArmorTier.NETHERITE)) {
            return ArmorTier.NETHERITE;
        } else if (isAllArmorPiecesUpgraded(ArmorTier.DIAMOND)) {
            return ArmorTier.DIAMOND;
        } else if (isAllArmorPiecesUpgraded(ArmorTier.IRON)) {
            return ArmorTier.IRON;
        } else {
            return ArmorTier.LEATHER;
        }
    }
    
    private boolean isAllArmorPiecesUpgraded(ArmorTier tier) {
        return switch (tier) {
            case LEATHER -> leatherHelmetUpgraded && leatherChestplateUpgraded && 
                leatherLeggingsUpgraded && leatherBootsUpgraded;
            case IRON -> leatherHelmetUpgraded && leatherChestplateUpgraded && 
                leatherLeggingsUpgraded && leatherBootsUpgraded &&
                ironHelmetUpgraded && ironChestplateUpgraded &&
                ironLeggingsUpgraded && ironBootsUpgraded;
            case DIAMOND -> leatherHelmetUpgraded && leatherChestplateUpgraded && 
                leatherLeggingsUpgraded && leatherBootsUpgraded &&
                ironHelmetUpgraded && ironChestplateUpgraded &&
                ironLeggingsUpgraded && ironBootsUpgraded &&
                diamondHelmetUpgraded && diamondChestplateUpgraded &&
                diamondLeggingsUpgraded && diamondBootsUpgraded;
            case NETHERITE -> leatherHelmetUpgraded && leatherChestplateUpgraded && 
                leatherLeggingsUpgraded && leatherBootsUpgraded &&
                ironHelmetUpgraded && ironChestplateUpgraded &&
                ironLeggingsUpgraded && ironBootsUpgraded &&
                diamondHelmetUpgraded && diamondChestplateUpgraded &&
                diamondLeggingsUpgraded && diamondBootsUpgraded &&
                netheriteHelmetUpgraded && netheriteChestplateUpgraded &&
                netheriteLeggingsUpgraded && netheriteBootsUpgraded;
            default -> false;
        };
    }
    
    public boolean canUpgradeArmorToTier(ArmorTier targetTier) {
        ArmorTier currentMaxCompleteTier = getMaxCompleteArmorTier();
        return targetTier.ordinal() <= currentMaxCompleteTier.ordinal() + 1;
    }
    
    public boolean canUpgradeWeaponToTier(WeaponTier targetTier) {
        // Для оружия (меч, топор) применяем обычные правила
        ArmorTier currentMaxCompleteArmorTier = getMaxCompleteArmorTier();
        WeaponTier currentMaxWeaponTier = maxWeaponTier;
        
        // Правила разблокировки оружия:
        // - Каменное оружие доступно когда есть полный комплект железной брони
        // - Железное оружие доступно когда есть полный комплект железной брони
        // - Алмазное оружие доступно когда есть полный комплект алмазной брони и алмазное оружие хотя бы уровня железа
        // - Незеритовое оружие доступно когда есть полный комплект незеритовой брони и незеритовое оружие хотя бы уровня алмаза
        return switch (targetTier) {
            case STONE, IRON -> true; // Каменный уровень всегда доступен
            case DIAMOND -> currentMaxCompleteArmorTier.ordinal() >= ArmorTier.IRON.ordinal() &&
                currentMaxWeaponTier.ordinal() >= WeaponTier.IRON.ordinal();
            case NETHERITE -> currentMaxCompleteArmorTier.ordinal() >= ArmorTier.DIAMOND.ordinal() &&
                currentMaxWeaponTier.ordinal() >= WeaponTier.DIAMOND.ordinal();
            default -> false;
        };
    }
    
    public WeaponTier getMaxWeaponTier() {
        return maxWeaponTier;
    }
    
    public boolean canUpgradeToTier(ArmorTier targetTier) {
        return canUpgradeArmorToTier(targetTier);
    }
    
    public boolean canUpgradeToTier(WeaponTier targetTier) {
        return canUpgradeWeaponToTier(targetTier);
    }
    
    public boolean canUnlockNextTier(ArmorTier currentTier, WeaponTier currentWeaponTier) {
        // Проверяем, достигнут ли следующий уровень как для брони, так и для оружия
        int nextTierOrdinal = Math.min(currentTier.ordinal(), currentWeaponTier.ordinal()) + 1;
        
        // Проверяем, есть ли уже разблокированные уровни выше
        int maxUnlockedOrdinal = Math.max(getMaxCompleteArmorTier().ordinal(), maxWeaponTier.ordinal()) + 1;
        
        return nextTierOrdinal <= maxUnlockedOrdinal;
    }
    
    public boolean isArmorTierUnlocked(ArmorTier tier) {
        return tier.ordinal() <= getMaxCompleteArmorTier().ordinal();
    }
    
    public boolean isWeaponTierUnlocked(WeaponTier tier) {
        return canUpgradeWeaponToTier(tier);
    }
}