package com.frost007.mplcastlefight.upgrade;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.SmithingInventory;


public class SmithingUpgradeListener implements Listener {
    
    private final PlayerUpgradeTracker tracker;
    
    public SmithingUpgradeListener(PlayerUpgradeTracker tracker) {
        this.tracker = tracker;
    }
    
    @EventHandler
    public void onPrepareSmithing(PrepareSmithingEvent event) {
        Player player = (Player) event.getView().getPlayer();
        SmithingInventory inventory = event.getInventory();
        
        // В версии 1.21.8 структура SmithingInventory изм changed
        // Получаем компоненты из содержимого инвентаря
        ItemStack[] contents = inventory.getContents();
        
        if (contents.length < 3) {
            return; // Недостаточно слотов
        }
        
        // В новой системе: [template, base, addition] -> result
        ItemStack template = contents[0]; // Шаблон (например, NETHERITE_UPGRADE_SMITHING_TEMPLATE)
        ItemStack baseItem = contents[1]; // Основной предмет (броня/оружие)
        ItemStack addition = contents[2]; // Материал для улучшения
        ItemStack result = inventory.getResult(); // Результат
        
        // Проверяем, есть ли результат и все необходимые компоненты
        if (result == null || baseItem == null || addition == null) {
            return;
        }
        
        // Проверяем, разрешено ли этому игроку выполнить такое улучшение
        if (!canPlayerPerformUpgrade(player, baseItem, result)) {
            // Если улучшение запрещено, очищаем результат
            inventory.setResult(null);
            event.setResult(null);
        } else {
            // Если улучшение разрешено, обновляем прогресс игрока
            tracker.onSuccessfulUpgrade(player, result);
        }
    }
    
    private boolean canPlayerPerformUpgrade(Player player, ItemStack baseItem, ItemStack resultItem) {
        Material baseMaterial = baseItem.getType();
        Material resultMaterial = resultItem.getType();
        
        // Проверяем, является ли предмет инструментом (кирка, лопата, мотыга)
        String resultMaterialName = resultMaterial.name();
        if (resultMaterialName.endsWith("_PICKAXE") || resultMaterialName.endsWith("_SHOVEL") || resultMaterialName.endsWith("_HOE")) {
            // Инструменты (кирка, лопата, мотыга) всегда можно улучшать без ограничений
            return true;
        }
        
        // Определяем, является ли предмет броней или оружием
        UpgradeProgress.ArmorTier baseArmorTier = UpgradeProgress.ArmorTier.getByMaterial(baseMaterial);
        UpgradeProgress.ArmorTier resultArmorTier = UpgradeProgress.ArmorTier.getByMaterial(resultMaterial);
        UpgradeProgress.WeaponTier baseWeaponTier = UpgradeProgress.WeaponTier.getByMaterial(baseMaterial);
        UpgradeProgress.WeaponTier resultWeaponTier = UpgradeProgress.WeaponTier.getByMaterial(resultMaterial);
        
        // Проверяем улучшение брони
        if (baseArmorTier != null && resultArmorTier != null) {
            return canPlayerUpgradeArmor(player, baseArmorTier, resultArmorTier);
        }
        
        // Проверяем улучшение оружия
        if (baseWeaponTier != null && resultWeaponTier != null) {
            return canPlayerUpgradeWeapon(player, baseWeaponTier, resultWeaponTier);
        }
        
        // Если это не броня и не оружие, разрешаем
        return true;
    }
    
    private boolean canPlayerUpgradeArmor(Player player, UpgradeProgress.ArmorTier baseTier, UpgradeProgress.ArmorTier resultTier) {
        // Если улучшения нет, разрешаем
        if (resultTier.ordinal() <= baseTier.ordinal()) {
            return true;
        }
        
        // Получаем текущий прогресс игрока
        UpgradeProgress playerProgress = tracker.getPlayerProgress(player);
        UpgradeProgress.ArmorTier currentMaxArmorTier = playerProgress.getMaxCompleteArmorTier();
        UpgradeProgress.WeaponTier currentMaxWeaponTier = playerProgress.getMaxWeaponTier();
        
        // Проверяем правила разблокировки:
        // - Железная броня всегда доступна
        // - Алмазная броня доступна только если у игрока есть как минимум железная броня и железное оружие
        // - Незеритовая броня доступна только если у игрока есть как минимум алмазная броня и алмазное оружие
        switch (resultTier) {
            case IRON -> {
                return true;
            }
            case DIAMOND -> {
                return currentMaxArmorTier.ordinal() >= UpgradeProgress.ArmorTier.IRON.ordinal() &&
                        currentMaxWeaponTier.ordinal() >= UpgradeProgress.WeaponTier.IRON.ordinal();
            }
            case NETHERITE -> {
                return currentMaxArmorTier.ordinal() >= UpgradeProgress.ArmorTier.DIAMOND.ordinal() &&
                        currentMaxWeaponTier.ordinal() >= UpgradeProgress.WeaponTier.DIAMOND.ordinal();
            }
            default -> {
            }
        }
        
        // Для других случаев проверяем, есть ли уже разблокированный уровень
        return resultTier.ordinal() <= currentMaxArmorTier.ordinal() + 1;
    }
    
    private boolean canPlayerUpgradeWeapon(Player player, UpgradeProgress.WeaponTier baseTier, UpgradeProgress.WeaponTier resultTier) {
        // Если улучшения нет, разрешаем
        if (resultTier.ordinal() <= baseTier.ordinal()) {
            return true;
        }
        
        // Получаем текущий прогресс игрока
        UpgradeProgress playerProgress = tracker.getPlayerProgress(player);
        UpgradeProgress.ArmorTier currentMaxArmorTier = playerProgress.getMaxCompleteArmorTier();
        UpgradeProgress.WeaponTier currentMaxWeaponTier = playerProgress.getMaxWeaponTier();
        
        // Проверяем правила разблокировки:
        // - Железное оружие доступно только если у игрока есть как минимум железная броня
        // - Алмазное оружие доступно только если у игрока есть как минимум железная броня и железное оружие
        // - Незеритовое оружие доступно только если у игрока есть как минимум алмазная броня и алмазное оружие
        switch (resultTier) {
            case IRON -> {
                return true;
            }
            case DIAMOND -> {
                return currentMaxArmorTier.ordinal() >= UpgradeProgress.ArmorTier.IRON.ordinal() &&
                        currentMaxWeaponTier.ordinal() >= UpgradeProgress.WeaponTier.IRON.ordinal();
            }
            case NETHERITE -> {
                return currentMaxArmorTier.ordinal() >= UpgradeProgress.ArmorTier.DIAMOND.ordinal() &&
                        currentMaxWeaponTier.ordinal() >= UpgradeProgress.WeaponTier.DIAMOND.ordinal();
            }
            default -> {
            }
        }
        
        // Для других случаев проверяем, есть ли уже разблокированный уровень
        return resultTier.ordinal() <= currentMaxWeaponTier.ordinal() + 1;
    }
}