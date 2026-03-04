package com.frost007.mplcastlefight.npc;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

public class NpcMenu implements InventoryHolder {
    private final NpcManager npcManager;
    private final NpcData npcData;
    private final Entity entity;
    private Inventory inventory;
    private int upgradeButtonSlot = -1;

    public NpcMenu(NpcManager npcManager, NpcData npcData, Entity entity) {
        this.npcManager = npcManager;
        this.npcData = npcData;
        this.entity = entity;
    }

    public void open(Player player) {
        NpcConfig config = npcManager.getConfig();
        String name = entity.getCustomName() != null ? entity.getCustomName() : entity.getName();
        String title = config.getMenuTitle().replace("%npc_name%", name);
        title = ChatColor.translateAlternateColorCodes('&', title);

        int currentLevel = npcManager.getNpcLevel(entity);

        // Add items
        List<ShopItem> allItems = new ArrayList<>();
        for (int i = 1; i <= currentLevel; i++) {
            List<ShopItem> items = npcData.getItemsForLevel(i);
            if (items != null) {
                allItems.addAll(items);
            }
        }

        // Calculate size
        int itemCount = allItems.size();
        int rowsForItems = (int) Math.ceil(itemCount / 9.0);
        if (rowsForItems == 0)
            rowsForItems = 1;

        int totalRows = rowsForItems + 1;
        if (totalRows > 6)
            totalRows = 6;

        int size = totalRows * 9;
        inventory = Bukkit.createInventory(this, size, title);

        int slot = 0;
        for (ShopItem item : allItems) {
            if (slot >= inventory.getSize() - 9)
                break;

            ItemStack stack = new ItemStack(item.getMaterial());
            ItemMeta meta = stack.getItemMeta();
            if (meta != null) {
                List<String> lore = new ArrayList<>();
                String costText = ChatColor.WHITE + "Стоимость: " + ChatColor.GREEN + item.getCost() + " изумрудов";
                if (item.getRubyCost() > 0) {
                    costText += ", " + ChatColor.YELLOW + item.getRubyCost() + " рубинов";
                }
                lore.add(costText);
                
                // Add special description for king upgrade items
                if ("health_upgrade".equals(item.getId())) {
                    lore.add(ChatColor.GOLD + "Увеличивает здоровье короля на 20 HP");
                    lore.add(ChatColor.GRAY + "(Макс. 500 HP)");
                } else if ("armor_upgrade".equals(item.getId())) {
                    lore.add(ChatColor.GOLD + "Увеличивает броню корля на 1 ARM");
                    lore.add(ChatColor.GRAY + "(Макс. 40 ARM)");
                }
                
                meta.getPersistentDataContainer().set(new org.bukkit.NamespacedKey("mplcastlefight", "shop_item_id"),
                        org.bukkit.persistence.PersistentDataType.STRING, item.getId());
                meta.setLore(lore);

                if (item.getPotionType() != null && meta instanceof org.bukkit.inventory.meta.PotionMeta potionMeta) {
                    try {
                        org.bukkit.potion.PotionType type = org.bukkit.potion.PotionType.valueOf(item.getPotionType());
                        potionMeta.setBasePotionType(type);
                    } catch (IllegalArgumentException e) {
                        // ignore invalid input
                    }
                }

                stack.setItemMeta(meta);
            }
            inventory.setItem(slot++, stack);
        }

        // Upgrade button
        int nextLevelCost = npcData.getUpgradeCost(currentLevel);
        if (nextLevelCost >= 0) {
            upgradeButtonSlot = (totalRows - 1) * 9 + 4; // Center of last row

            ItemStack upgrade = new ItemStack(config.getUpgradeButtonMaterial());
            ItemMeta meta = upgrade.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', config.getUpgradeButtonName()));
                List<String> lore = new ArrayList<>();
                
                // Рассчитываем, сколько уже внесено и сколько осталось
                long deposit = npcManager.getNpcDeposit(entity);
                long needEmeralds = nextLevelCost - deposit;
                
                lore.add(ChatColor.GRAY + "Текущий уровень: " + currentLevel);
                lore.add(ChatColor.GRAY + "Следующий уровень: " + (currentLevel + 1));
                lore.add(ChatColor.WHITE + "Внесено: " + ChatColor.GREEN + deposit + "/" + nextLevelCost + " изумрудов");
                lore.add(ChatColor.WHITE + "Осталось: " + ChatColor.RED + needEmeralds + " изумрудов");
                
                meta.setLore(lore);
                upgrade.setItemMeta(meta);
            }
            inventory.setItem(upgradeButtonSlot, upgrade);
        } else {
            upgradeButtonSlot = -1;
        }

        player.openInventory(inventory);
    }

    public void openTrainerMenu(Player player) {
        NpcConfig config = npcManager.getConfig();
        String name = entity.getCustomName() != null ? entity.getCustomName() : entity.getName();
        String title = config.getMenuTitle().replace("%npc_name%", name);
        title = ChatColor.translateAlternateColorCodes('&', title);

        int currentLevel = npcManager.getNpcLevel(entity);

        // Add items
        List<ShopItem> allItems = new ArrayList<>();
        for (int i = 1; i <= currentLevel; i++) {
            List<ShopItem> items = npcData.getItemsForLevel(i);
            if (items != null) {
                allItems.addAll(items);
            }
        }

        // Calculate size
        int itemCount = allItems.size();
        int rowsForItems = (int) Math.ceil(itemCount / 9.0);
        if (rowsForItems == 0)
            rowsForItems = 1;

        int totalRows = rowsForItems + 1;
        if (totalRows > 6)
            totalRows = 6;

        int size = totalRows * 9;
        inventory = Bukkit.createInventory(this, size, title);

        int slot = 0;
        for (ShopItem item : allItems) {
            if (slot >= inventory.getSize() - 9)
                break;

            ItemStack stack = new ItemStack(item.getMaterial());
            ItemMeta meta = stack.getItemMeta();
            if (meta != null) {
                List<String> lore = new ArrayList<>();
                String costText = ChatColor.WHITE + "Стоимость: " + ChatColor.GREEN + item.getCost() + " изумрудов";
                if (item.getRubyCost() > 0) {
                    costText += ", " + ChatColor.YELLOW + item.getRubyCost() + " рубинов";
                }
                lore.add(costText);
                
                // Add special description for king upgrade items
                if ("health_upgrade".equals(item.getId())) {
                    lore.add(ChatColor.GOLD + "Увеличивает здоровье корля на 20 HP");
                    lore.add(ChatColor.GRAY + "(Макс. 500 HP)");
                } else if ("armor_upgrade".equals(item.getId())) {
                    lore.add(ChatColor.GOLD + "Увеличивает броню корля на 1 ARM");
                    lore.add(ChatColor.GRAY + "(Макс. 30 ARM)");
                }
                
                meta.getPersistentDataContainer().set(new org.bukkit.NamespacedKey("mplcastlefight", "shop_item_id"),
                        org.bukkit.persistence.PersistentDataType.STRING, item.getId());
                meta.setLore(lore);

                if (item.getPotionType() != null && meta instanceof org.bukkit.inventory.meta.PotionMeta potionMeta) {
                    try {
                        org.bukkit.potion.PotionType type = org.bukkit.potion.PotionType.valueOf(item.getPotionType());
                        potionMeta.setBasePotionType(type);
                    } catch (IllegalArgumentException e) {
                        // ignore invalid input
                    }
                }

                stack.setItemMeta(meta);
            }
            inventory.setItem(slot++, stack);
        }

        // Add trainer-specific button for depositing both emeralds and scrap
        int emeraldDepositSlot = size - 5; // Center bottom slot

        // Combined deposit button showing both balances
        ItemStack combinedButton = new ItemStack(org.bukkit.Material.EMERALD);
        ItemMeta combinedMeta = combinedButton.getItemMeta();
        combinedMeta.setDisplayName(ChatColor.translateAlternateColorCodes('&', "&aПополнить баланс"));
        long emeraldBalance = npcManager.getTrainerEmeraldBalance(entity);
        long scrapBalance = npcManager.getTrainerRubyBalance(entity);
        combinedMeta.setLore(List.of(
            ChatColor.GRAY + "Баланс изумрудов: " + ChatColor.GREEN + emeraldBalance,
            ChatColor.GRAY + "Баланс рубинов: " + ChatColor.YELLOW + scrapBalance,
            "",
            ChatColor.YELLOW + "Нажми, чтобы пополнить"
        ));
        combinedButton.setItemMeta(combinedMeta);
        inventory.setItem(emeraldDepositSlot, combinedButton);

        player.openInventory(inventory);
    }

    public int getUpgradeButtonSlot() {
        return upgradeButtonSlot;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    public NpcData getNpcData() {
        return npcData;
    }

    public Entity getEntity() {
        return entity;
    }
}
