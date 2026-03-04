package com.frost007.mplcastlefight.upgrade;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.Material;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PlayerUpgradeTracker {
    
    private final Map<UUID, UpgradeProgress> playerProgress = new HashMap<>();
    
    public UpgradeProgress getPlayerProgress(Player player) {
        return playerProgress.computeIfAbsent(player.getUniqueId(), k -> new UpgradeProgress());
    }
    
    public void updatePlayerArmorProgress(Player player, ItemStack upgradedArmor) {
        UpgradeProgress progress = getPlayerProgress(player);
        progress.updateArmorProgress(upgradedArmor);
        playerProgress.put(player.getUniqueId(), progress);
    }
    
    public void updatePlayerWeaponProgress(Player player, ItemStack upgradedWeapon) {
        UpgradeProgress progress = getPlayerProgress(player);
        progress.updateWeaponProgress(upgradedWeapon);
        playerProgress.put(player.getUniqueId(), progress);
    }
    
    public boolean canPlayerUpgradeToArmorTier(Player player, UpgradeProgress.ArmorTier targetTier) {
        UpgradeProgress progress = getPlayerProgress(player);
        return progress.canUpgradeToTier(targetTier);
    }
    
    public boolean canPlayerUpgradeToWeaponTier(Player player, UpgradeProgress.WeaponTier targetTier) {
        UpgradeProgress progress = getPlayerProgress(player);
        return progress.canUpgradeToTier(targetTier);
    }
    
    public boolean canPlayerUnlockNextTier(Player player, UpgradeProgress.ArmorTier currentTier, UpgradeProgress.WeaponTier currentWeaponTier) {
        UpgradeProgress progress = getPlayerProgress(player);
        return progress.canUnlockNextTier(currentTier, currentWeaponTier);
    }
    
    public boolean isPlayerArmorTierUnlocked(Player player, UpgradeProgress.ArmorTier tier) {
        UpgradeProgress progress = getPlayerProgress(player);
        return progress.isArmorTierUnlocked(tier);
    }
    
    public boolean isPlayerWeaponTierUnlocked(Player player, UpgradeProgress.WeaponTier tier) {
        UpgradeProgress progress = getPlayerProgress(player);
        return progress.isWeaponTierUnlocked(tier);
    }
    
    // Метод для проверки возможности улучшения в наковальне
    public boolean canPlayerPerformSmithingUpgrade(Player player, ItemStack baseItem, ItemStack upgradeMaterial, ItemStack resultItem) {
        Material baseMaterial = baseItem.getType();
        Material resultMaterial = resultItem.getType();
        
        // Проверяем, является ли предмет инструментом (кирка, лопата, мотыга)
        String resultMaterialName = resultMaterial.name();
        if (resultMaterialName.endsWith("_PICKAXE") || resultMaterialName.endsWith("_SHOVEL") || resultMaterialName.endsWith("_HOE")) {
            // Инструменты (кирка, лопата, мотыга) всегда можно улучшать без ограничений
            return true;
        }
        
        // Проверяем, является ли предмет броней
        UpgradeProgress.ArmorTier baseArmorTier = UpgradeProgress.ArmorTier.getByMaterial(baseMaterial);
        UpgradeProgress.ArmorTier resultArmorTier = UpgradeProgress.ArmorTier.getByMaterial(resultMaterial);
        
        if (baseArmorTier != null && resultArmorTier != null) {
            // Это улучшение брони
            if (resultArmorTier.ordinal() > baseArmorTier.ordinal()) {
                // Проверяем, разблокирован ли целевой уровень брони для игрока
                return isPlayerArmorTierUnlocked(player, resultArmorTier);
            }
        }
        
        // Проверяем, является ли предмет оружием
        UpgradeProgress.WeaponTier baseWeaponTier = UpgradeProgress.WeaponTier.getByMaterial(baseMaterial);
        UpgradeProgress.WeaponTier resultWeaponTier = UpgradeProgress.WeaponTier.getByMaterial(resultMaterial);
        
        if (baseWeaponTier != null && resultWeaponTier != null) {
            // Это улучшение оружия
            if (resultWeaponTier.ordinal() > baseWeaponTier.ordinal()) {
                // Проверяем, разблокирован ли целевой уровень оружия для игрока
                return isPlayerWeaponTierUnlocked(player, resultWeaponTier);
            }
        }
        
        // Если это не улучшение брони или оружия, разрешаем
        return true;
    }
    
    // Метод для обновления прогресса после успешного улучшения
    public void onSuccessfulUpgrade(Player player, ItemStack resultItem) {
        Material resultMaterial = resultItem.getType();
        
        UpgradeProgress.ArmorTier armorTier = UpgradeProgress.ArmorTier.getByMaterial(resultMaterial);
        if (armorTier != null) {
            updatePlayerArmorProgress(player, resultItem);
            return;
        }
        
        UpgradeProgress.WeaponTier weaponTier = UpgradeProgress.WeaponTier.getByMaterial(resultMaterial);
        if (weaponTier != null) {
            updatePlayerWeaponProgress(player, resultItem);
        }
    }
}