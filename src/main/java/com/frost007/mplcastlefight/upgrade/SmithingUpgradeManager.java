package com.frost007.mplcastlefight.upgrade;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.SmithingTransformRecipe;

import com.frost007.mplcastlefight.MPLCastleFight;

public class SmithingUpgradeManager {

    private final MPLCastleFight plugin;
    private final PlayerUpgradeTracker tracker;
    
    public SmithingUpgradeManager(MPLCastleFight plugin) {
        this.plugin = plugin;
        this.tracker = new PlayerUpgradeTracker();
    }

    public void registerSmithingRecipes() {
        // Рецепт улучшения кожаной брони до кольчужной
//        registerLeatherToChainmailArmorRecipe();

        // Рецепт улучшения кожаной брони до железной
        registerChainmailToIronArmorRecipe();
        
        // Рецепт улучшения железной брони до алмазной
        registerIronToDiamondArmorRecipe();
        
        // Рецепт улучшения алмазной брони до незеритовой
        registerDiamondToNetheriteArmorRecipe();
        
        // Рецепт улучшения деревянных инструментов до каменных
        registerWoodenToStoneToolsRecipe();
        
        // Рецепт улучшения каменных инструментов до железных
        registerStoneToIronToolsRecipe();
        
        // Рецепт улучшения железных инструментов до алмазных
        registerIronToDiamondToolsRecipe();
        
        // Рецепт улучшения алмазных инструментов до незеритовых
        registerDiamondToNetheriteToolsRecipe();
    }

//    private void registerLeatherToChainmailArmorRecipe() {
//        // Шлем
//        registerSmithingRecipe(
//            "leather_helmet_to_chainmail_helmet",
//            Material.LEATHER_HELMET,
//            Material.IRON_INGOT,
//            Material.CHAINMAIL_HELMET
//        );
//
//        // Нагрудник
//        registerSmithingRecipe(
//            "leather_chestplate_to_chainmail_chestplate",
//            Material.LEATHER_CHESTPLATE,
//            Material.IRON_INGOT,
//            Material.CHAINMAIL_CHESTPLATE
//        );
//
//        // Штаны
//        registerSmithingRecipe(
//            "leather_leggings_to_chainmail_leggings",
//            Material.LEATHER_LEGGINGS,
//            Material.IRON_INGOT,
//            Material.CHAINMAIL_LEGGINGS
//        );
//
//        // Ботинки
//        registerSmithingRecipe(
//            "leather_boots_to_chainmail_boots",
//            Material.LEATHER_BOOTS,
//            Material.IRON_INGOT,
//            Material.CHAINMAIL_BOOTS
//        );
//    }

    private void registerChainmailToIronArmorRecipe() {
        // Шлем
        registerSmithingRecipe(
            "leather_helmet_to_iron_helmet",
            Material.LEATHER_HELMET,
            Material.IRON_INGOT,
            Material.IRON_HELMET
        );
        
        // Нагрудник
        registerSmithingRecipe(
            "leather_chestplate_to_iron_chestplate",
            Material.LEATHER_CHESTPLATE,
            Material.IRON_INGOT,
            Material.IRON_CHESTPLATE
        );
        
        // Штаны
        registerSmithingRecipe(
            "leather_leggings_to_iron_leggings",
            Material.LEATHER_LEGGINGS,
            Material.IRON_INGOT,
            Material.IRON_LEGGINGS
        );
        
        // Ботинки
        registerSmithingRecipe(
            "leather_boots_to_iron_boots",
            Material.LEATHER_BOOTS,
            Material.IRON_INGOT,
            Material.IRON_BOOTS
        );
    }

    private void registerIronToDiamondArmorRecipe() {
        // Шлем
        registerSmithingRecipe(
            "iron_helmet_to_diamond_helmet",
            Material.IRON_HELMET,
            Material.DIAMOND,
            Material.DIAMOND_HELMET
        );
        
        // Нагрудник
        registerSmithingRecipe(
            "iron_chestplate_to_diamond_chestplate",
            Material.IRON_CHESTPLATE,
            Material.DIAMOND,
            Material.DIAMOND_CHESTPLATE
        );
        
        // Штаны
        registerSmithingRecipe(
            "iron_leggings_to_diamond_leggings",
            Material.IRON_LEGGINGS,
            Material.DIAMOND,
            Material.DIAMOND_LEGGINGS
        );
        
        // Ботинки
        registerSmithingRecipe(
            "iron_boots_to_diamond_boots",
            Material.IRON_BOOTS,
            Material.DIAMOND,
            Material.DIAMOND_BOOTS
        );
    }

    private void registerDiamondToNetheriteArmorRecipe() {
        // Шлем
        registerSmithingRecipe(
            "diamond_helmet_to_netherite_helmet",
            Material.DIAMOND_HELMET,
            Material.NETHERITE_INGOT,
            Material.NETHERITE_HELMET
        );
        
        // Нагрудник
        registerSmithingRecipe(
            "diamond_chestplate_to_netherite_chestplate",
            Material.DIAMOND_CHESTPLATE,
            Material.NETHERITE_INGOT,
            Material.NETHERITE_CHESTPLATE
        );
        
        // Штаны
        registerSmithingRecipe(
            "diamond_leggings_to_netherite_leggings",
            Material.DIAMOND_LEGGINGS,
            Material.NETHERITE_INGOT,
            Material.NETHERITE_LEGGINGS
        );
        
        // Ботинки
        registerSmithingRecipe(
            "diamond_boots_to_netherite_boots",
            Material.DIAMOND_BOOTS,
            Material.NETHERITE_INGOT,
            Material.NETHERITE_BOOTS
        );
    }

    private void registerWoodenToStoneToolsRecipe() {
        // Меч
        registerSmithingRecipe(
            "wooden_sword_to_stone_sword",
            Material.WOODEN_SWORD,
            Material.COBBLESTONE,
            Material.STONE_SWORD
        );
        
        // Топор
        registerSmithingRecipe(
            "wooden_axe_to_stone_axe",
            Material.WOODEN_AXE,
            Material.COBBLESTONE,
            Material.STONE_AXE
        );
        
        // Кирка
        registerSmithingRecipe(
            "wooden_pickaxe_to_stone_pickaxe",
            Material.WOODEN_PICKAXE,
            Material.COBBLESTONE,
            Material.STONE_PICKAXE
        );
        
        // Лопата
        registerSmithingRecipe(
            "wooden_shovel_to_stone_shovel",
            Material.WOODEN_SHOVEL,
            Material.COBBLESTONE,
            Material.STONE_SHOVEL
        );
        
        // Мотыга
        registerSmithingRecipe(
            "wooden_hoe_to_stone_hoe",
            Material.WOODEN_HOE,
            Material.COBBLESTONE,
            Material.STONE_HOE
        );
    }

    private void registerStoneToIronToolsRecipe() {
        // Меч
        registerSmithingRecipe(
            "stone_sword_to_iron_sword",
            Material.STONE_SWORD,
            Material.IRON_INGOT,
            Material.IRON_SWORD
        );
        
        // Топор
        registerSmithingRecipe(
            "stone_axe_to_iron_axe",
            Material.STONE_AXE,
            Material.IRON_INGOT,
            Material.IRON_AXE
        );
        
        // Кирка
        registerSmithingRecipe(
            "stone_pickaxe_to_iron_pickaxe",
            Material.STONE_PICKAXE,
            Material.IRON_INGOT,
            Material.IRON_PICKAXE
        );
        
        // Лопата
        registerSmithingRecipe(
            "stone_shovel_to_iron_shovel",
            Material.STONE_SHOVEL,
            Material.IRON_INGOT,
            Material.IRON_SHOVEL
        );
        
        // Мотыга
        registerSmithingRecipe(
            "stone_hoe_to_iron_hoe",
            Material.STONE_HOE,
            Material.IRON_INGOT,
            Material.IRON_HOE
        );
    }

    private void registerIronToDiamondToolsRecipe() {
        // Меч
        registerSmithingRecipe(
            "iron_sword_to_diamond_sword",
            Material.IRON_SWORD,
            Material.DIAMOND,
            Material.DIAMOND_SWORD
        );
        
        // Топор
        registerSmithingRecipe(
            "iron_axe_to_diamond_axe",
            Material.IRON_AXE,
            Material.DIAMOND,
            Material.DIAMOND_AXE
        );
        
        // Кирка
        registerSmithingRecipe(
            "iron_pickaxe_to_diamond_pickaxe",
            Material.IRON_PICKAXE,
            Material.DIAMOND,
            Material.DIAMOND_PICKAXE
        );
        
        // Лопата
        registerSmithingRecipe(
            "iron_shovel_to_diamond_shovel",
            Material.IRON_SHOVEL,
            Material.DIAMOND,
            Material.DIAMOND_SHOVEL
        );
        
        // Мотыга
        registerSmithingRecipe(
            "iron_hoe_to_diamond_hoe",
            Material.IRON_HOE,
            Material.DIAMOND,
            Material.DIAMOND_HOE
        );
    }

    private void registerDiamondToNetheriteToolsRecipe() {
        // Меч
        registerSmithingRecipe(
            "diamond_sword_to_netherite_sword",
            Material.DIAMOND_SWORD,
            Material.NETHERITE_INGOT,
            Material.NETHERITE_SWORD
        );
        
        // Топор
        registerSmithingRecipe(
            "diamond_axe_to_netherite_axe",
            Material.DIAMOND_AXE,
            Material.NETHERITE_INGOT,
            Material.NETHERITE_AXE
        );
        
        // Кирка
        registerSmithingRecipe(
            "diamond_pickaxe_to_netherite_pickaxe",
            Material.DIAMOND_PICKAXE,
            Material.NETHERITE_INGOT,
            Material.NETHERITE_PICKAXE
        );
        
        // Лопата
        registerSmithingRecipe(
            "diamond_shovel_to_netherite_shovel",
            Material.DIAMOND_SHOVEL,
            Material.NETHERITE_INGOT,
            Material.NETHERITE_SHOVEL
        );
        
        // Мотыга
        registerSmithingRecipe(
            "diamond_hoe_to_netherite_hoe",
            Material.DIAMOND_HOE,
            Material.NETHERITE_INGOT,
            Material.NETHERITE_HOE
        );
    }

    private void registerSmithingRecipe(String recipeName, Material base, Material addition, Material result) {
        ItemStack resultItem = new ItemStack(result);
        
        NamespacedKey key = new NamespacedKey(plugin, recipeName);
        SmithingTransformRecipe recipe = new SmithingTransformRecipe(key, resultItem,
            new RecipeChoice.MaterialChoice(Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE), // Шаблон
            new RecipeChoice.MaterialChoice(base), // Базовый предмет (броня)
            new RecipeChoice.MaterialChoice(addition)); // Материал для улучшения
        
        Bukkit.addRecipe(recipe);
    }
    
    public PlayerUpgradeTracker getTracker() {
        return tracker;
    }
    
    public void registerSmithingUpgradeListener() {
        plugin.getServer().getPluginManager().registerEvents(new SmithingUpgradeListener(tracker), plugin);
    }
}