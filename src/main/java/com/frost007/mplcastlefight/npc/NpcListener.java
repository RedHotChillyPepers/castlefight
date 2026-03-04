package com.frost007.mplcastlefight.npc;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.AbstractVillager;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import com.frost007.mplcastlefight.MPLCastleFight;
import com.frost007.mplcastlefight.mine.MineConfig;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

public class NpcListener implements Listener {
    private final MPLCastleFight plugin;
    private final NpcManager npcManager;
    // Карта для отслеживания ожидающих апгрейдов: игрок -> житель
    private final Map<UUID, Entity> pendingUpgrades = new HashMap<>();
    private final NamespacedKey KEY_DEPOSIT_AMOUNT;

    public NpcListener(MPLCastleFight plugin, NpcManager npcManager) {
        this.plugin = plugin;
        this.npcManager = npcManager;
        this.KEY_DEPOSIT_AMOUNT = new NamespacedKey(plugin, "key_deposit_amount");
    }

    private List<String> blockOpenNpcIdMenu = List.of(
        "defensive_tower",
        "teamA",
        "teamB"
    );

    @EventHandler
    public void onNpcInteract(PlayerInteractEntityEvent event) {
        Entity entity = event.getRightClicked();
        if (entity.getPersistentDataContainer().has(npcManager.KING_KEY, PersistentDataType.BYTE)) {
            event.setCancelled(true);
            return;
        }

        String id = npcManager.getNpcId(entity);
        if (id == null) {
            if (entity instanceof AbstractVillager) {
                event.setCancelled(true);
            }
            return; // Not our NPC
        }

        if (blockOpenNpcIdMenu.contains(id)) {
            event.setCancelled(true);
            return;
        }

        event.setCancelled(true); // Don't open vanilla trades or anything
        Player player = event.getPlayer();
        boolean isHuman = npcManager.isNpcHuman(entity);

        boolean isTeamBPlayer = npcManager.getPlugin().isTeamB(player);
        // Human player interacting with Monster NPC (not human) OR Zombie player
        // interacting with Human NPC
        if ((!isTeamBPlayer && !isHuman) || (isTeamBPlayer && isHuman)) {
            return;
        }

        NpcData data = npcManager.getConfig().getNpcData(id, isHuman);

        if (data != null) {
            NpcMenu menu = new NpcMenu(npcManager, data, entity);
            // Check if this is a trainer NPC and open the appropriate menu
            String npcId = npcManager.getNpcId(entity);
            if ("kingtrainer".equals(npcId)) {
                menu.openTrainerMenu(player);
            } else {
                menu.open(player);
            }
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof NpcMenu holder))
            return;

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR)
            return;

        Player player = (Player) event.getWhoClicked();
        int rawSlot = event.getRawSlot();
        int invSize = event.getInventory().getSize();

        // Check if the click is in the player's inventory (selling)
        if (rawSlot >= invSize) {
            String npcId = npcManager.getNpcId(holder.getEntity());
            if ("miner".equals(npcId)) {
                if (event.getClick().isLeftClick()) {
                    handleSell(player, clicked);
                    event.setCancelled(true);
                }
            }
            return;
        }

        event.setCancelled(true);
        // Check if this is a trainer NPC and if the player clicked on the deposit buttons
        String npcId = npcManager.getNpcId(holder.getEntity());
        if ("kingtrainer".equals(npcId)) {
            // Calculate the slots for the deposit buttons
            int inventorySize = holder.getInventory().getSize();
            int emeraldDepositSlot = inventorySize - 5; // Center bottom slot

            if (rawSlot == emeraldDepositSlot) {
                openTrainerDepositMenu(player, holder.getEntity());
            } else {
                // Shop Item Purchase Click
                handlePurchase(player, holder, clicked, event.isShiftClick());
            }
        } else {
            // Upgrade Button Click
            if (rawSlot == holder.getUpgradeButtonSlot()) {
                handleUpgrade(player, holder);
            } else {
                // Shop Item Purchase Click
                handlePurchase(player, holder, clicked, event.isShiftClick());
            }
        }
    }

    private void handleSell(Player player, ItemStack item) {
        boolean isZombie = npcManager.getPlugin().isTeamB(player);
        MineConfig.TeamSettings settings = npcManager.getPlugin().getMineManager().getMineConfig()
                .getSettings(!isZombie);

        int pricePerUnit = settings.getPrice(item.getType());
        if (pricePerUnit <= 0)
            return;

        int amount = item.getAmount();
        int totalEmeralds = pricePerUnit * amount;

        item.setAmount(0); // Remove items from player inventory

        // Use VirtualEconomy to deposit the emeralds
        npcManager.getPlugin().economy.addMoney(player, totalEmeralds);
    }

    private void handleUpgrade(Player player, NpcMenu holder) {
        Entity entity = holder.getEntity();
        openTopUpMenu(player, entity);
    }

    public void openTopUpMenu(Player player, Entity entity) {
        String id = npcManager.getNpcId(entity);
        NpcData data = npcManager.getConfig().getNpcData(id);
        if (data == null) return;
        int currentLevel = npcManager.getNpcLevel(entity);
        long deposit = npcManager.getNpcDeposit(entity);
        long needEmeralds = data.getUpgradeCost(currentLevel) - deposit;
        String invTitle = "До ур. " + (currentLevel + 1) + " Ост. " + needEmeralds;
        Inventory inv = Bukkit.createInventory(null, 9, invTitle);

        int[] amounts = {5, 10, 25, 50, 100, 250, 500, 1000, 2500};
        for (int i = 0; i < amounts.length; i++) {
            ItemStack item = new ItemStack(Material.EMERALD);
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName("§6" + amounts[i] + " монет");
            meta.setLore(List.of("§7Нажми, чтобы перевести"));
            meta.getPersistentDataContainer().set(KEY_DEPOSIT_AMOUNT, PersistentDataType.BOOLEAN, true);
            item.setItemMeta(meta);
            inv.setItem(i, item);
        }

        player.openInventory(inv);
        pendingUpgrades.put(player.getUniqueId(), entity);
    }

    @EventHandler
    public void onTopUpInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) return;

        boolean hasKeyDepositAmount = clicked.getItemMeta()
                .getPersistentDataContainer().getOrDefault(KEY_DEPOSIT_AMOUNT, PersistentDataType.BOOLEAN, false);
        if (!hasKeyDepositAmount) return;
        event.setCancelled(true);

        // Извлекаем сумму
        int amount;
        try {
            String displayName = clicked.getItemMeta().getDisplayName();
            amount = Integer.parseInt(ChatColor.stripColor(displayName).replace(" монет", ""));
        } catch (NumberFormatException e) {
            return;
        }

        // Получаем торговца (например, из кэша по игроку)
        Entity entity = pendingUpgrades.get(player.getUniqueId()); // ← реализуйте этот метод
        if (entity == null) return;

        int playerCoins = plugin.economy.getBalance(player);
        if (playerCoins < amount) {
            player.sendMessage("§cНедостаточно монет!");
            return;
        }

        // Переводим монеты
        plugin.economy.subtractMoney(player, amount);
        npcManager.addDeposit(entity, amount);
        NpcData data = npcManager.getConfig().getNpcData(npcManager.getNpcId(entity));
        if (data == null) return;

        // Проверяем, можно ли улучшить
        int currentLevel = npcManager.getNpcLevel(entity);
        int cost = data.getUpgradeCost(currentLevel);
        long currentDeposit = npcManager.getNpcDeposit(entity);
        if (currentDeposit >= cost) {
            Entity newEntity = npcManager.levelUpNpc(entity);
            player.sendMessage(Component.text("Уровень NPC повышен!", NamedTextColor.GREEN));
            // Re-open menu to refresh with NEW NPC entity
            new NpcMenu(npcManager, data, newEntity).open(player);
            return;
        }
        event.getView().setTitle("До ур. " + (currentLevel + 1) + " Ост. " + (cost - currentDeposit));
    }

    public void openTrainerDepositMenu(Player player, Entity entity) {
        String invTitle = "Пополнить баланс тренера";
        Inventory inv = Bukkit.createInventory(null, 18, invTitle); // Increased size to accommodate both resource types

        // Define amounts for deposits
        int[] amounts = {5, 10, 25, 50, 100, 250, 500, 1000, 2500};

        // Fill upper row with emerald deposit options (materials: EMERALD)
        for (int i = 0; i < amounts.length; i++) {
            ItemStack item = new ItemStack(Material.EMERALD);
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName("§a" + amounts[i] + " изумрудов");
            meta.setLore(List.of("§7Нажми, чтобы пополнить", "§7изумрудами"));
            meta.getPersistentDataContainer().set(new NamespacedKey(plugin, "trainer_deposit_amount_emerald"), PersistentDataType.BOOLEAN, true);
            item.setItemMeta(meta);
            inv.setItem(i, item);
        }

        // Fill lower row with scrap deposit options (materials: ANVIL)
        for (int i = 0; i < amounts.length; i++) {
            ItemStack item = new ItemStack(Material.ANVIL);
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName("§e" + amounts[i] + " рубинов");
            meta.setLore(List.of("§7Нажми, чтобы пополнить", "§7рубинов"));
            meta.getPersistentDataContainer().set(new NamespacedKey(plugin, "trainer_deposit_amount_scrap"), PersistentDataType.BOOLEAN, true);
            item.setItemMeta(meta);
            inv.setItem(i + 9, item); // Place in second row (slots 9-17)
        }

        player.openInventory(inv);
        // Store the entity for later processing (both types will use the same entity)
        pendingEmeraldDeposits.put(player.getUniqueId(), entity);
        pendingScrapDeposits.put(player.getUniqueId(), entity);
    }

    private final Map<UUID, Entity> pendingEmeraldDeposits = new HashMap<>();
    private final Map<UUID, Entity> pendingScrapDeposits = new HashMap<>();

    @EventHandler
    public void onTrainerDepositInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) return;

        // Check for emerald deposit
        boolean isEmeraldDeposit = clicked.getItemMeta()
                .getPersistentDataContainer().getOrDefault(new NamespacedKey(plugin, "trainer_deposit_amount_emerald"), PersistentDataType.BOOLEAN, false);
        // Check for scrap deposit
        boolean isScrapDeposit = clicked.getItemMeta()
                .getPersistentDataContainer().getOrDefault(new NamespacedKey(plugin, "trainer_deposit_amount_scrap"), PersistentDataType.BOOLEAN, false);

        if (!isEmeraldDeposit && !isScrapDeposit) return;
        event.setCancelled(true);

        // Извлекаем сумму
        int amount;
        try {
            String displayName = clicked.getItemMeta().getDisplayName();
            String amountStr = ChatColor.stripColor(displayName).replace(" изумрудов", "").replace(" рубинов", "");
            amount = Integer.parseInt(amountStr);
        } catch (NumberFormatException e) {
            return;
        }

        // Получаем тренера (теперь оба типа используют один и тот же сущность)
        Entity entity = pendingEmeraldDeposits.get(player.getUniqueId());
        if (entity == null) {
            entity = pendingScrapDeposits.get(player.getUniqueId());
        }
        if (entity == null) return;

        // Проверяем, достаточно ли у игрока ресурсов и выполняем пополнение
        if (isEmeraldDeposit) {
            int playerEmeralds = plugin.economy.getEmeralds(player);
            if (playerEmeralds < amount) {
                player.sendMessage("§cНедостаточно изумрудов!");
                return;
            }

            // Снимаем изумруды с игрока и добавляем их в баланс тренера
            plugin.economy.subtractEmeralds(player, amount);
            npcManager.addTrainerEmeraldBalance(entity, amount);
            player.sendMessage("§aПополнено §6" + amount + " §aизумрудов на баланс тренера.");
        } else if (isScrapDeposit) {
            int playerRubies = plugin.economy.getRuby(player);
            if (playerRubies < amount) {
                player.sendMessage("§cНедостаточно рубинов!");
                return;
            }

            // Снимаем лом с игрока и добавляем его в баланс тренера
            plugin.economy.subtractRuby(player, amount);
            npcManager.addTrainerRubyBalance(entity, amount);
            player.sendMessage("§aПополнено §e" + amount + " §aрубинов на баланс тренера.");
        }
    }

    private void handlePurchase(Player player, NpcMenu holder, ItemStack clicked, boolean isShiftClick) {
        // Identify item
        if (!clicked.hasItemMeta())
            return;
        String itemId = clicked.getItemMeta().getPersistentDataContainer()
                .get(new NamespacedKey("mplcastlefight", "shop_item_id"), PersistentDataType.STRING);

        if (itemId == null)
            return;

        // Find ShopItem definition
        // We need to search through all levels up to current
        NpcData data = holder.getNpcData();
        int currentLevel = npcManager.getNpcLevel(holder.getEntity());

        ShopItem shopItem = null;
        for (int i = 1; i <= currentLevel; i++) {
            List<ShopItem> items = data.getItemsForLevel(i);
            if (items == null)
                continue;
            for (ShopItem si : items) {
                if (si.getId().equals(itemId)) {
                    shopItem = si;
                    break;
                }
            }
            if (shopItem != null)
                break;
        }

        if (shopItem == null) {
            player.sendMessage(Component.text("Ошибка товара.", NamedTextColor.RED));
            return;
        }

        // Special handling for king trainer items
        String npcId = npcManager.getNpcId(holder.getEntity());
        if ("kingtrainer".equals(npcId)) {
            handleTrainerPurchase(player, holder, shopItem);
            return;
        }

        int emeraldCostPerItem = shopItem.getCost();
        int scrapCostPerItem = shopItem.getRubyCost(); // Get scrap cost if defined in config
        int totalEmeralds = countEmeralds(player);
        int totalScraps = countScraps(player); // Count scraps for the player

        if (totalEmeralds < emeraldCostPerItem || totalScraps < scrapCostPerItem) {
            if (emeraldCostPerItem > 0) {
                player.sendMessage(Component.text("Недостаточно изумрудов! Нужно: " + emeraldCostPerItem, NamedTextColor.RED));
            }
            if (scrapCostPerItem > 0) {
                player.sendMessage(Component.text("Недостаточно рубинов! Нужно: " + scrapCostPerItem, NamedTextColor.RED));
            }
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1, 1);
            return;
        }

        int amountToBuy = 1;
        if (isShiftClick) {
            int maxStack = shopItem.getMaterial().getMaxStackSize();
            int maxWithEmeralds = emeraldCostPerItem != 0 ? totalEmeralds / emeraldCostPerItem : Integer.MAX_VALUE;
            int maxWithScraps = scrapCostPerItem != 0 ? totalScraps / scrapCostPerItem : Integer.MAX_VALUE;
            amountToBuy = Math.min(maxStack, Math.min(maxWithEmeralds, maxWithScraps));
        }

        int totalEmeraldCost = emeraldCostPerItem * amountToBuy;
        int totalScrapCost = scrapCostPerItem * amountToBuy;

        if (npcManager.getPlugin().economy.subtractEmeralds(player, totalEmeraldCost) &&
            npcManager.getPlugin().economy.subtractRuby(player, totalScrapCost)) {
            ItemStack stack = new ItemStack(shopItem.getMaterial(), amountToBuy);
            if (shopItem.getPotionType() != null
                    && stack.getItemMeta() instanceof org.bukkit.inventory.meta.PotionMeta potionMeta) {
                try {
                    org.bukkit.potion.PotionType type = org.bukkit.potion.PotionType.valueOf(shopItem.getPotionType());
                    potionMeta.setBasePotionType(type);
                    stack.setItemMeta(potionMeta);
                } catch (IllegalArgumentException e) {
                    // ignore
                }
            }

            Map<Integer, ItemStack> leftovers = player.getInventory().addItem(stack);
            if (!leftovers.isEmpty()) {
                for (ItemStack leftover : leftovers.values()) {
                    player.getWorld().dropItemNaturally(player.getLocation(), leftover);
                }
            }
        }
    }

    private void handleTrainerPurchase(Player player, NpcMenu holder, ShopItem shopItem) {
        // Get the king from the game (for the player's team)
        org.bukkit.entity.LivingEntity king = getKingForPlayer(player);
        if (king == null) {
            player.sendMessage(Component.text("Не удалось найти корля для улучшения.", NamedTextColor.RED));
            return;
        }

        Entity trainer = holder.getEntity();

        // Handle special trainer items for king upgrades
        if (shopItem.getId().equals("health_upgrade")) {
            // Check trainer's balance before upgrading health
            int emeraldCost = shopItem.getCost();
            int scrapCost = shopItem.getRubyCost();
            
            long trainerEmeraldBalance = npcManager.getTrainerEmeraldBalance(trainer);
            long trainerRubyBalance = npcManager.getTrainerRubyBalance(trainer);
            
            if (trainerEmeraldBalance < emeraldCost || trainerRubyBalance < scrapCost) {
                if (emeraldCost > 0) {
                    player.sendMessage(Component.text("Недостаточно изумрудов у тренера! Нужно: " + emeraldCost, NamedTextColor.RED));
                }
                if (scrapCost > 0) {
                    player.sendMessage(Component.text("Недостаточно рубинов у тренера! Нужно: " + scrapCost, NamedTextColor.RED));
                }
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1, 1);
                return;
            }

            // Increase king's health by 20 points, with a max of 1000
            org.bukkit.attribute.AttributeInstance healthAttr = king.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH);
            if (healthAttr != null) {
                double currentMaxHealth = healthAttr.getValue();
                double newMaxHealth = currentMaxHealth + 20.0;
                
                // Cap at 500 health
                if (newMaxHealth > 500.0) {
                    newMaxHealth = 500.0;
                    player.sendMessage(Component.text("Здоровье корля достигло максимального значения (500 HP)", NamedTextColor.GOLD));
                    return;
                } else {
                    player.sendMessage(Component.text("Здоровье корля увеличено!", NamedTextColor.GREEN));
                }
                
                healthAttr.setBaseValue(newMaxHealth);
                // Heal king to full if his current health is less than new max health
                king.setHealth(king.getHealth() + 20);

                // Subtract resources from trainer's balance after successful upgrade
                npcManager.subtractFromTrainerBalance(trainer, emeraldCost, scrapCost);
                
                // Reopen the trainer menu to reflect updated balances
                new NpcMenu(npcManager, npcManager.getConfig().getNpcData(npcManager.getNpcId(trainer)), trainer).openTrainerMenu(player);
                return;
            }
        } else if (shopItem.getId().equals("armor_upgrade")) {
            // Check trainer's balance before upgrading armor
            int emeraldCost = shopItem.getCost();
            int scrapCost = shopItem.getRubyCost();
            
            long trainerEmeraldBalance = npcManager.getTrainerEmeraldBalance(trainer);
            long trainerRubyBalance = npcManager.getTrainerRubyBalance(trainer);
            
            if (trainerEmeraldBalance < emeraldCost || trainerRubyBalance < scrapCost) {
                if (emeraldCost > 0) {
                    player.sendMessage(Component.text("Недостаточно изумрудов у тренера! Нужно: " + emeraldCost, NamedTextColor.RED));
                }
                if (scrapCost > 0) {
                    player.sendMessage(Component.text("Недостаточно рубинов у тренера! Нужно: " + scrapCost, NamedTextColor.RED));
                }
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1, 1);
                return;
            }

            // Increase king's armor by 1 point, with a max of 30
            org.bukkit.attribute.AttributeInstance armorAttr = king.getAttribute(org.bukkit.attribute.Attribute.ARMOR);
            if (armorAttr != null) {
                double currentArmor = armorAttr.getValue();
                double newArmor = currentArmor + 1.0;
                
                // Cap at 30 armor
                if (newArmor > 30.0) {
                    newArmor = 30.0;
                    player.sendMessage(Component.text("Броня корля достигла максимального значения (30 ARM)", NamedTextColor.GOLD));
                    return;
                } else {
                    player.sendMessage(Component.text("Броня корля увеличена!", NamedTextColor.GREEN));
                }
                
                armorAttr.setBaseValue(newArmor);

                // Subtract resources from trainer's balance after successful upgrade
                npcManager.subtractFromTrainerBalance(trainer, emeraldCost, scrapCost);
                
                // Reopen the trainer menu to reflect updated balances
                new NpcMenu(npcManager, npcManager.getConfig().getNpcData(npcManager.getNpcId(trainer)), trainer).openTrainerMenu(player);
                return;
            }
        } else if (shopItem.getId().contains("_armor_set")) {
           // Check if king already has better armor equipped
           if (hasBetterArmorEquipped(king, shopItem.getId())) {
               player.sendMessage(Component.text("У корля уже есть лучшая броня!", NamedTextColor.RED));
               return;
           }
           
           // Handle armor set purchases for king - the equipArmorSetToKing method will handle reopening the menu
           equipArmorSetToKing(player, king, shopItem, holder.getEntity());
           return;
        } else {
            // For other items, fall back to normal purchase handling
            int emeraldCostPerItem = shopItem.getCost();
            int scrapCostPerItem = shopItem.getRubyCost();
            
            // Check trainer's balance instead of player's balance
            long trainerEmeraldBalance = npcManager.getTrainerEmeraldBalance(trainer);
            long trainerRubyBalance = npcManager.getTrainerRubyBalance(trainer);

            if (trainerEmeraldBalance < emeraldCostPerItem || trainerRubyBalance < scrapCostPerItem) {
                if (emeraldCostPerItem > 0) {
                    player.sendMessage(Component.text("Недостаточно изумрудов у тренера! Нужно: " + emeraldCostPerItem, NamedTextColor.RED));
                }
                if (scrapCostPerItem > 0) {
                    player.sendMessage(Component.text("Недостаточно рубинов у тренера! Нужно: " + scrapCostPerItem, NamedTextColor.RED));
                }
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1, 1);
                return;
            }

            // Subtract resources from trainer's balance instead of player's balance
            if (npcManager.subtractFromTrainerBalance(trainer, emeraldCostPerItem, scrapCostPerItem)) {
                ItemStack stack = new ItemStack(shopItem.getMaterial());
                if (shopItem.getPotionType() != null
                        && stack.getItemMeta() instanceof org.bukkit.inventory.meta.PotionMeta potionMeta) {
                    try {
                        org.bukkit.potion.PotionType type = org.bukkit.potion.PotionType.valueOf(shopItem.getPotionType());
                        potionMeta.setBasePotionType(type);
                        stack.setItemMeta(potionMeta);
                    } catch (IllegalArgumentException e) {
                        // ignore
                    }
                }

                Map<Integer, ItemStack> leftovers = player.getInventory().addItem(stack);
                if (!leftovers.isEmpty()) {
                    for (ItemStack leftover : leftovers.values()) {
                        player.getWorld().dropItemNaturally(player.getLocation(), leftover);
                    }
                }
            }
            
            // Reopen the trainer menu to reflect updated balances
            new NpcMenu(npcManager, npcManager.getConfig().getNpcData(npcManager.getNpcId(trainer)), trainer).openTrainerMenu(player);
        }
    }

   /**
    * Проверяет, есть ли у корля уже лучшая или такая же броня, чем предлагаемая
    */
   private boolean hasBetterArmorEquipped(org.bukkit.entity.LivingEntity king, String requestedArmorSetId) {
       // Get the armor level of the requested armor set
       int requestedLevel = getArmorSetLevel(requestedArmorSetId);
       if (requestedLevel == -1) return false; // Unknown armor set

       // Check the current armor of the king to determine its level
       org.bukkit.inventory.EntityEquipment equipment = king.getEquipment();
       if (equipment == null) return false;

       ItemStack chestplate = equipment.getChestplate();
       if (chestplate == null) return false; // No armor equipped

       int currentLevel = getArmorLevel(chestplate.getType());
       // Return true if current armor is better or equal to requested armor
       return currentLevel >= requestedLevel;
   }

   /**
    * Возвращает уровень брони по ID набора
    */
   private int getArmorSetLevel(String armorSetId) {
       switch (armorSetId) {
           case "leather_armor_set": return 1;
           case "chainmail_armor_set": return 2;
           case "iron_armor_set": return 3;
           case "diamond_armor_set": return 4;
           case "netherite_armor_set": return 5;
           default: return -1;
       }
   }

   /**
    * Возвращает уровень брони по материалу
    */
   private int getArmorLevel(Material material) {
       switch (material) {
           case LEATHER_CHESTPLATE: return 1;
           case CHAINMAIL_CHESTPLATE: return 2;
           case IRON_CHESTPLATE: return 3;
           case DIAMOND_CHESTPLATE: return 4;
           case NETHERITE_CHESTPLATE: return 5;
           default: return 0;
       }
   }

   private org.bukkit.entity.LivingEntity getKingForPlayer(Player player) {
       // Get the king entity for the player's team
       boolean isPlayerZombie = npcManager.getPlugin().isTeamB(player);
       org.bukkit.World world = player.getWorld();
       
       for (Entity entity : world.getEntities()) {
           if (entity instanceof org.bukkit.entity.LivingEntity livingEntity &&
               entity.getPersistentDataContainer().has(npcManager.KING_KEY, PersistentDataType.BYTE)) {
               // Determine if this king belongs to the same team as the player
               boolean isKingZombie = !(entity.getType() == org.bukkit.entity.EntityType.VILLAGER);
               if (isPlayerZombie == isKingZombie) {
                   return livingEntity;
               }
           }
       }
       return null;
   }

   private void equipArmorSetToKing(Player player, org.bukkit.entity.LivingEntity king, ShopItem shopItem, Entity trainer) {
       // Process payment - check and subtract resources from trainer's balance before equipping armor
       int emeraldCost = shopItem.getCost();
       int scrapCost = shopItem.getRubyCost();
       
       // Check trainer's balance before proceeding
       long trainerEmeraldBalance = npcManager.getTrainerEmeraldBalance(trainer);
       long trainerRubyBalance = npcManager.getTrainerRubyBalance(trainer);
       
       if (trainerEmeraldBalance < emeraldCost || trainerRubyBalance < scrapCost) {
           player.sendMessage(Component.text("Недостаточно ресурсов у тренера для покупки!", NamedTextColor.RED));
           if (emeraldCost > 0) {
               player.sendMessage(Component.text("Нужно: " + emeraldCost + " изумрудов (доступно: " + trainerEmeraldBalance + ")", NamedTextColor.RED));
           }
           if (scrapCost > 0) {
               player.sendMessage(Component.text("Нужно: " + scrapCost + " рубинов (доступно: " + trainerRubyBalance + ")", NamedTextColor.RED));
           }
           return;
       }

       // Determine the armor material based on the shop item ID
       Material material;
       if (shopItem.getId().equals("leather_armor_set")) {
           material = Material.LEATHER_CHESTPLATE;
       } else if (shopItem.getId().equals("chainmail_armor_set")) {
           material = Material.CHAINMAIL_CHESTPLATE;
       } else if (shopItem.getId().equals("iron_armor_set")) {
           material = Material.IRON_CHESTPLATE;
       } else if (shopItem.getId().equals("diamond_armor_set")) {
           material = Material.DIAMOND_CHESTPLATE;
       } else if (shopItem.getId().equals("netherite_armor_set")) {
           material = Material.NETHERITE_CHESTPLATE;
       } else {
           player.sendMessage(Component.text("Неизвестный тип брони", NamedTextColor.RED));
           return;
       }

       // Determine the color for the armor based on the team
       org.bukkit.Color color = npcManager.getPlugin().isTeamB(player) ? org.bukkit.Color.RED : org.bukkit.Color.BLUE;

       // Create the complete armor set using the NpcManager method
       ItemStack[] armorSet = npcManager.createCompleteKingArmorSet(material, color);

       // Equip the armor set to the king
       org.bukkit.inventory.EntityEquipment equipment = king.getEquipment();
       if (equipment != null) {
           equipment.setHelmet(armorSet[0]);
           equipment.setChestplate(armorSet[1]);
           equipment.setLeggings(armorSet[2]);
           equipment.setBoots(armorSet[3]);

           equipment.setHelmetDropChance(0f);
           equipment.setChestplateDropChance(0f);
           equipment.setLeggingsDropChance(0f);
           equipment.setBootsDropChance(0f);
       }

       player.sendMessage(Component.text("Король был экипирован новым комплектом брони!", NamedTextColor.GREEN));

       // Actually subtract resources from trainer's balance after successful equipment
       npcManager.subtractFromTrainerBalance(trainer, emeraldCost, scrapCost);
       
       // Reopen the trainer menu to reflect updated balances
       new NpcMenu(npcManager, npcManager.getConfig().getNpcData(npcManager.getNpcId(trainer)), trainer).openTrainerMenu(player);
   }

    private int countEmeralds(Player player) {
        return npcManager.getPlugin().economy.getEmeralds(player);
    }
    
    private int countScraps(Player player) {
        return npcManager.getPlugin().economy.getRuby(player);
    }
    
    @EventHandler
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        Entity entity = event.getEntity();
        Entity damager = event.getDamager();
        // Проверяем, является ли сущность башней (любая сущность с меткой башни)
        String npcId = entity.getPersistentDataContainer().get(npcManager.NPC_ID_KEY, PersistentDataType.STRING);
        if (npcId != null && npcId.equals("defensive_tower") && damager instanceof Player player) {
            // Получаем объект DefensiveTower из менеджера
            com.frost007.mplcastlefight.npc.DefensiveTower tower = npcManager.getDefensiveTower(entity);
            if (tower != null) {
                // Проверяем, может ли игрок нанести урон этой башне (разные команды)
                boolean isPlayerTeamA = !npcManager.getPlugin().isTeamB(player); // Если не команда B, то команда A
                boolean isTowerTeamA = (tower.getTeamType() == com.frost007.mplcastlefight.scoreboard.TeamType.A);
                if (isPlayerTeamA == isTowerTeamA) {
                    // Игрок не может нанести урон этой башне (своей команды)
                    event.setCancelled(true);
                }
            } else {
                // Объект башни не найден в менеджере
                event.setCancelled(true);
            }
        }
        // Вторая проверка не нужна, так как башня отслеживается через ArmorStand для регистрации
    }
}
