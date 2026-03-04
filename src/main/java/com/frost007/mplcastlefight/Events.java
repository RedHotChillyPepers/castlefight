package com.frost007.mplcastlefight;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.event.player.PlayerPickupArrowEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.vehicle.VehicleEnterEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.persistence.PersistentDataType;

import com.frost007.mplcastlefight.npc.DefensiveTower;
import com.frost007.mplcastlefight.scoreboard.TeamType;
import static com.frost007.mplcastlefight.utils.ItemUtils.isKitItem;

import io.papermc.paper.event.player.PlayerPickItemEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.format.NamedTextColor;

public class Events implements Listener {
    private final MPLCastleFight pl;
    private long lastHumanKingDamageMessageTime = 0;
    private long lastMonsterKingDamageMessageTime = 0;

    public Events(MPLCastleFight pl) {
        this.pl = pl;
    }

    @EventHandler
    public void onLogin(AsyncPlayerPreLoginEvent e) {
        //todo
    }

    @EventHandler
    public void onPickup(PlayerPickItemEvent e) {
        if (preventAllInteractions(e.getPlayer())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onPickup(EntityPickupItemEvent event) {
        if (preventAllInteractions(event.getEntity())) {
            event.setCancelled(true);
            return;
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent e) {
        ItemStack itemStack = e.getItemDrop().getItemStack();
        if (preventAllInteractions(e.getPlayer()) || (itemStack.hasItemMeta() && itemStack.getItemMeta()
                .getPersistentDataContainer().getOrDefault(pl.KIT_ITEM_TAG, PersistentDataType.BOOLEAN, false)))
            e.setCancelled(true);
    }

    @EventHandler
    public void onPickupArrow(PlayerPickupArrowEvent e) {
        if (preventAllInteractions(e.getPlayer()))
            e.setCancelled(true);
    }

    @EventHandler
    public void onSwap(PlayerSwapHandItemsEvent e) {
        if (preventAllInteractions(e.getPlayer()))
            e.setCancelled(true);
    }

    @EventHandler
    public void onLogin(PlayerLoginEvent e) {
        if (pl.getGame().getState() == State.ENDING) {
            e.setKickMessage(ChatColor.RED + "Игра окончена. Сервер будет перезапущен.");
            e.setResult(PlayerLoginEvent.Result.KICK_OTHER);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        e.setQuitMessage(null);
        e.quitMessage(null);
        pl.playersAsSpectators.remove(e.getPlayer().getUniqueId());
        pl.playersChoices.remove(e.getPlayer().getUniqueId());
        try {
            if (e.getPlayer().isInsideVehicle()) {
                e.getPlayer().leaveVehicle();
            }
        } catch (Exception ex) {
            pl.getLogger().info("Events: Failed player leave vehicle - " + ex.getLocalizedMessage());
        }
        if (pl.getGame().getState().isIngame()) {
            pl.getGame().quitIngame(e.getPlayer());
        } else {
            pl.getGame().quitLobby(e.getPlayer());
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (preventAllInteractions(e.getPlayer())) {
            e.setCancelled(true);
            return;
        }
        if (e.getItem() != null && e.getClickedBlock() != null) {
            Block b = e.getClickedBlock().getRelative(e.getBlockFace());
            if (!isBlockInBorder(b)) {
                e.setCancelled(true);
                return;
            }
        }

        if (e.getAction().toString().contains("RIGHT") && e.getClickedBlock() != null
                && e.getClickedBlock().getType() == Material.ENCHANTING_TABLE) {
            e.setCancelled(true);
            handleEnchanting(e.getPlayer());
        }
    }

    private void handleEnchanting(Player player) {
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getType() == Material.AIR) {
            player.sendMessage(ChatColor.RED + "Возьмите предмет в руку!");
            return;
        }

        boolean isHuman = !pl.isTeamB(player);
        int mysticLevel = pl.getNpcManager().getNpcLevelByName("mystic", isHuman);

        int currentEnchCount = item.getEnchantments().size();
        int lapisCost = 2 + (currentEnchCount * 2);
        int xpCost = 3 + (currentEnchCount * 2);

        if (player.getLevel() < xpCost) {
            player.sendMessage(ChatColor.RED + "Недостаточно уровней! Нужен " + xpCost + " уровень.");
            return;
        }

        if (!hasLapis(player, lapisCost)) {
            player.sendMessage(ChatColor.RED + "Недостаточно лазурита! Нужно " + lapisCost + " шт.");
            return;
        }

        Enchantment randomEnch = getRandomEnchantment(item, mysticLevel);
        if (randomEnch == null) {
            player.sendMessage(ChatColor.RED + "Этот предмет нельзя зачаровать или на нем уже все возможные чары!");
            return;
        }

        // Calculate enchantment level based on Mystic level
        int minLevel = Math.max(1, mysticLevel);
        int maxLimit = randomEnch.getMaxLevel();
        int maxLevel = Math.min(maxLimit, mysticLevel + 1);

        int enchLevel;
        if (minLevel < maxLevel && (maxLevel + 1) > minLevel) {
            enchLevel = ThreadLocalRandom.current().nextInt(minLevel, maxLevel + 1);
        } else {
            enchLevel = Math.min(minLevel, maxLimit);
        }

        // Final safety clamp
        if (enchLevel < 1)
            enchLevel = 1;
        if (enchLevel > maxLimit)
            enchLevel = maxLimit;

        if (mysticLevel >= 4) {
            enchLevel = maxLimit;
        }

        // Limit Knockback to level 1
        if (randomEnch.equals(Enchantment.KNOCKBACK) || randomEnch.equals(Enchantment.WIND_BURST)
                || randomEnch.equals(Enchantment.DENSITY) || randomEnch.equals(Enchantment.BREACH)
        || randomEnch.equals(Enchantment.PUNCH)) {
            enchLevel = 1;
        }

        if (randomEnch == Enchantment.FIRE_ASPECT) {
            if (mysticLevel == 3) {
                enchLevel = 1;
            } else {
                enchLevel = Enchantment.FIRE_ASPECT.getMaxLevel();
            }
        }

        // Apply enchantment
        item.addUnsafeEnchantment(randomEnch, enchLevel);

        // Take cost
        player.setLevel(player.getLevel() - xpCost);
        removeLapis(player, lapisCost);

        Component message = Component.text("Предмет зачарован на ", NamedTextColor.GREEN)
                .append(Component.translatable(randomEnch));

        if (randomEnch.getMaxLevel() > 1) {
            message = message.append(Component.text(" " + enchLevel));
        }

        player.sendMessage(message.append(Component.text("!")));
        player.playSound(player.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1, 1);
    }

    private boolean hasLapis(Player player, int amount) {
        int count = 0;
        for (ItemStack is : player.getInventory().getContents()) {
            if (is != null && is.getType() == Material.LAPIS_LAZULI) {
                count += is.getAmount();
            }
        }
        return count >= amount;
    }

    private void removeLapis(Player player, int amount) {
        int toRemove = amount;
        ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack is = contents[i];
            if (is != null && is.getType() == Material.LAPIS_LAZULI) {
                if (is.getAmount() > toRemove) {
                    is.setAmount(is.getAmount() - toRemove);
                    toRemove = 0;
                    break;
                } else {
                    toRemove -= is.getAmount();
                    contents[i] = null;
                }
            }
            if (toRemove <= 0)
                break;
        }
        player.getInventory().setContents(contents);
    }

    List<Enchantment> uselessEnchants = List.of(
            Enchantment.SOUL_SPEED,
            Enchantment.FROST_WALKER,
            Enchantment.LOOTING,
            Enchantment.THORNS,
            Enchantment.SILK_TOUCH,
            Enchantment.SWEEPING_EDGE,
            Enchantment.FIRE_PROTECTION,
            Enchantment.PROJECTILE_PROTECTION,
            Enchantment.BANE_OF_ARTHROPODS,
            Enchantment.SWIFT_SNEAK,
            Enchantment.SMITE,
            Enchantment.RESPIRATION,
            Enchantment.AQUA_AFFINITY,
            Enchantment.DEPTH_STRIDER,
            Enchantment.FEATHER_FALLING,
            Enchantment.BLAST_PROTECTION,
            Enchantment.KNOCKBACK,
            Enchantment.PUNCH
        );

    Map<Enchantment, List<String>> uselessItemEnchantments = Map.of(
            Enchantment.MENDING, List.of("bow", "crossbow", "_sword", "_axe"),
            Enchantment.FORTUNE, List.of("_axe")
    );

    private Enchantment getRandomEnchantment(ItemStack item, int npcLevel) {
        List<Enchantment> applicable = new ArrayList<>();
        Map<Enchantment, Integer> existingEnchants = item.getEnchantments();

        for (Enchantment ench : Enchantment.values()) {
            // 1. Basic check if the item can receive this enchantment
            if (ench.canEnchantItem(item)) {
                // 2. Filter out already present enchantments (no upgrades as per request point
                // 1)
                if (existingEnchants.containsKey(ench)) {
                    continue;
                }

                // 3. Filter out curses (point 2)
                if (ench.isCursed() || uselessEnchants.contains(ench) || isItemUselessEnchantment(item, ench)) {
                    continue;
                }

                if (ench == Enchantment.FIRE_ASPECT && npcLevel < 3) {
                    continue;
                }

                // 4. Check for conflicts (covers Fortune vs Silk Touch etc, point 3)
                boolean conflicts = false;
                for (Enchantment existing : existingEnchants.keySet()) {
                    if (ench.conflictsWith(existing)) {
                        conflicts = true;
                        break;
                    }
                }

                if (!conflicts) {
                    applicable.add(ench);
                }
            }
        }

        if (applicable.isEmpty())
            return null;
        return applicable.get(ThreadLocalRandom.current().nextInt(applicable.size()));
    }

    private boolean isItemUselessEnchantment(ItemStack item, Enchantment ench) {
        List<String> itemNamePieces = uselessItemEnchantments.getOrDefault(ench, List.of());
        return itemNamePieces.stream().anyMatch(piece -> item.getType().name().toLowerCase().contains(piece));
    }

    @EventHandler
    public void onPearl(PlayerTeleportEvent e) {
        // e.getPlayer().setCooldown(Material.ENDER_PEARL,
        // pl.getGameConfig().pearlCooldown() * 20);
        if (e.getCause() == PlayerTeleportEvent.TeleportCause.ENDER_PEARL && !isBlockInBorder(e.getTo().getBlock())) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlaceWorldHeight(BlockPlaceEvent e) {
        if (!isBlockInBorder(e.getBlock())) {
            e.setCancelled(true);
        }
    }

    // Список блоков, защищенных от разрушения и взрыва
    private final List<Material> PROTECTED_BLOCKS = Arrays.asList(
        Material.ENCHANTING_TABLE, Material.BREWING_STAND, Material.SMITHING_TABLE,
        Material.GRINDSTONE, Material.ANVIL, Material.DAMAGED_ANVIL, Material.CHIPPED_ANVIL, 
        Material.FURNACE, Material.BLAST_FURNACE, Material.ENDER_CHEST
    );

    @EventHandler
    public void onBreak(BlockBreakEvent e) {
        if (!isBlockInBorder(e.getBlock())) {
            e.setCancelled(true);
            return;
        }
        Block block = e.getBlock();
        if (PROTECTED_BLOCKS.contains(block.getType())) {
            e.setCancelled(true);
            return;
        }
    }

    @EventHandler
    public void onEntityExplode(EntityExplodeEvent event) {
        // Сохраняем список блоков, которые должны быть разрушены
        List<Block> blocksToKeep = new ArrayList<>();
        
        for (Block block : event.blockList()) {
            if (PROTECTED_BLOCKS.contains(block.getType())) {
                blocksToKeep.add(block); // Запоминаем, какие блоки НЕ надо разрушать
            }
        }
        
        // Удаляем эти блоки из списка разрушаемых — взрыв останется, но блоки не пострадают
        event.blockList().removeAll(blocksToKeep);
        
        // Урон игрокам — остаётся! ✅
    }

    @EventHandler
    public void onBlockDropItem(BlockDropItemEvent event) {
        float totalExp = 0;
        for (Item itemEntity : event.getItems()) {
            ItemStack item = itemEntity.getItemStack();

            Material smelted = getSmeltedItem(item.getType());
            if (smelted != null) {
                // Заменяем сырой предмет на слиток
                itemEntity.setItemStack(new ItemStack(smelted, item.getAmount()));
                // Накапливаем опыт
                totalExp += getSmeltingExp(item.getType()) * item.getAmount();
            }
        }
        if (totalExp == 0) return;
        totalExp /= 2f;
        if (totalExp < 1) {
            totalExp = 1;
        }
        // Выдаём опыт игроку
        if (totalExp > 0) {
            Player player = event.getPlayer();
            float pitch = 0.8f + ThreadLocalRandom.current().nextFloat() * 0.4f;
            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.3f, pitch);
            player.giveExp((int) totalExp, true);
        }
    }

    private Material getSmeltedItem(Material rawMaterial) {
        return switch (rawMaterial) {
            case RAW_IRON -> Material.IRON_INGOT;
            case RAW_GOLD -> Material.GOLD_INGOT;
            case RAW_COPPER -> Material.COPPER_INGOT;
            case ANCIENT_DEBRIS -> Material.NETHERITE_SCRAP;
            default -> null;
        };
    }

    private float getSmeltingExp(Material rawMaterial) {
        return switch (rawMaterial) {
            case RAW_COPPER -> 0.5f;
            case RAW_IRON -> 0.7f; // 0.7 округлим до 1
            case RAW_GOLD -> 1f;
            case ANCIENT_DEBRIS -> 1.5f;
            default -> 0f;
        };
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        e.setJoinMessage(null);
        e.joinMessage(null);
        e.getPlayer().setGlowing(false);
        boolean wasInTeam = pl.scoreboardManager.teamA.hasPlayer(e.getPlayer());
        if (!wasInTeam) {
            wasInTeam = pl.scoreboardManager.teamB.hasPlayer(e.getPlayer());
        }
        if (!wasInTeam) {
            e.getPlayer().getEnderChest().clear();
        }
        if (pl.getGame().getState().isIngame()) {
            pl.getGame().joinIngame(e.getPlayer());
        } else {
            pl.getGame().joinLobby(e.getPlayer());
        }
    }

    @EventHandler
    public void onProjectileHit(ProjectileHitEvent e) {
        if (!(e.getEntity().getShooter() instanceof Player shooter))
            return;
        if (!(e.getHitEntity() instanceof Player hit))
            return;
        if (pl.isTeamB(shooter) && pl.isTeamB(hit)) {
            e.setCancelled(true);
            return;
        }
        if (!pl.isTeamB(shooter) && !pl.isTeamB(hit)) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onEntityDamageByEntity(EntityDamageByEntityEvent e) {
        if (preventAllInteractions(e.getEntity())) {
            e.setCancelled(true);
            return;
        }
    }

    @EventHandler
    public void onEntityDamage(EntityDamageByEntityEvent e) {
        if (preventAllInteractions(e.getEntity())) {
            e.setCancelled(true);
            return;
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onKingDamage(EntityDamageByEntityEvent e) {
        Entity victim = e.getEntity();
        if (!victim.getPersistentDataContainer().has(pl.getNpcManager().KING_KEY, PersistentDataType.BYTE)) {
            return;
        }

        Player attacker = null;
        if (e.getDamager() instanceof Player p) {
            attacker = p;
        } else if (e.getDamager() instanceof Projectile projectile && projectile.getShooter() instanceof Player p) {
            attacker = p;
        }

        if (attacker == null)
            return;

        String kingId = victim.getPersistentDataContainer().get(pl.getNpcManager().NPC_ID_KEY,
                PersistentDataType.STRING);
        if (kingId == null)
            return;

        boolean isKingTeamA = kingId.equalsIgnoreCase("teamA");
        boolean isKingTeamB = kingId.equalsIgnoreCase("teamB");
        boolean isAttackerTeamA = pl.isTeamA(attacker);
        boolean isAttackerTeamB = pl.isTeamB(attacker);
        DefensiveTower towerA = pl.getNpcManager().getTowerByTeam(TeamType.A);
        DefensiveTower towerB = pl.getNpcManager().getTowerByTeam(TeamType.B);

        // If human king attacked by human, or monster king attacked by zombie -> cancel
        if ((isKingTeamA && isAttackerTeamA) || (isKingTeamB && isAttackerTeamB) || 
        (towerA != null && !towerA.isDead() && isKingTeamA && isAttackerTeamB) || 
        (towerB != null && !towerB.isDead() && isKingTeamB && isAttackerTeamA)) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onKingGeneralDamage(EntityDamageEvent e) {
        if (preventAllInteractions(e.getEntity())) {
            return;
        }
        Entity victim = e.getEntity();
        if (!victim.getPersistentDataContainer().has(pl.getNpcManager().KING_KEY, PersistentDataType.BYTE)) {
            return;
        }

        String kingId = victim.getPersistentDataContainer().get(pl.getNpcManager().NPC_ID_KEY,
                PersistentDataType.STRING);
        if (kingId == null)
            return;

        boolean isKingTeamA = kingId.equalsIgnoreCase("teamA");
        long now = System.currentTimeMillis();

        if (isKingTeamA) {
            if (now - lastHumanKingDamageMessageTime >= 15 * 1000) {
                Component message = Component.text(pl.getGame().getTeamNamesManager().getTeamAKingTitle() + " " + pl.getGame().getTeamNamesManager().getTeamANameGenitive(), NamedTextColor.BLUE)
                        .append(Component.text(" атакован!", NamedTextColor.WHITE));
                Bukkit.broadcast(message);
                lastHumanKingDamageMessageTime = now;
            }
        } else {
            if (now - lastMonsterKingDamageMessageTime >= 15 * 1000) {
                Component message = Component.text(pl.getGame().getTeamNamesManager().getTeamBKingTitle() + " " + pl.getGame().getTeamNamesManager().getTeamBNameGenitive(), NamedTextColor.RED)
                        .append(Component.text(" атакован!", NamedTextColor.WHITE));
                Bukkit.broadcast(message);
                lastMonsterKingDamageMessageTime = now;
            }
        }
    }

    @EventHandler
    public void onZombieAttackPlayer(EntityDamageByEntityEvent e) {
        if (preventAllInteractions(e.getEntity())) {
            e.setCancelled(true);
            return;
        }
        if (!(e.getEntity() instanceof Player receiver))
            return;
        Player attacker = null;
        if (e.getDamager() instanceof Player player) {
            attacker = player;
        } else if (e.getDamager() instanceof Projectile projectile) {
            if (projectile.getShooter() instanceof Player player) {
                attacker = player;
            }
        }
        if (attacker == null || attacker == receiver)
            return;
        if ((pl.isTeamB(receiver) && pl.isTeamB(attacker)) || (!pl.isTeamB(receiver) && !pl.isTeamB(attacker))) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent e) {
        Player player = e.getEntity();
        if (player.getGameMode() == GameMode.SPECTATOR) {
            e.setCancelled(true);
            return;
        }

        pl.getServer().getScheduler().runTaskLater(pl, () -> {
            player.spigot().respawn();
            player.setGameMode(GameMode.SPECTATOR);
        }, 1);

        pl.addPlayerToDeath(player);
        int deathsCount = pl.getPlayerDeaths(player);
        int gameTimeMinutes = pl.getGame().getTimeNow() / 60;
        int secondsToRespawnRemain = calculateRespawnTime(gameTimeMinutes, deathsCount);
        long respawnTime = System.currentTimeMillis() + (secondsToRespawnRemain * 1000L);
        pl.playerRespawnTime.put(player.getUniqueId(), respawnTime);
        changeDeathMessage(e);
    }

    private void changeDeathMessage(PlayerDeathEvent e) {
        // внутри обработчика PlayerDeathEvent:
        Player victim = e.getPlayer();
        Player killer = victim.getKiller();
        
        // Проверяем, был ли урон нанесен от башни
        if (e.getEntity().getLastDamageCause() instanceof EntityDamageByEntityEvent damageEvent) {
            Entity damager = damageEvent.getDamager();
            if (damager != null && damager.getPersistentDataContainer().has(pl.getNpcManager().NPC_ID_KEY, org.bukkit.persistence.PersistentDataType.STRING)) {
                String npcId = damager.getPersistentDataContainer().get(pl.getNpcManager().NPC_ID_KEY, org.bukkit.persistence.PersistentDataType.STRING);
                if ("defensive_tower".equals(npcId)) {
                    // Игрок умер от башни, изменяем сообщение
                    com.frost007.mplcastlefight.npc.DefensiveTower defensiveTower = pl.getNpcManager().getDefensiveTower(damager);
                    String towerName = defensiveTower.getTowerEntity().getCustomName();
                    Component deathMessage = Component.join(
                        JoinConfiguration.noSeparators(),
                        victim.displayName(),
                        Component.text(" был убит ", NamedTextColor.WHITE),
                        Component.text(towerName, NamedTextColor.RED)
                    );
                    e.deathMessage(deathMessage);
                    
                    // Update player stats for death
                    if (pl.isDatabaseConnected()) {
                        pl.addPlayerToDeath(victim);
                    }
                    return;
                }
            }
        }

        if (killer != null && killer != victim) {
            int killingReward = ThreadLocalRandom.current()
                    .nextInt(pl.pvpConfig.minKillReward(), pl.pvpConfig.maxKillReward() + 1);

            pl.economy.addMoney(killer, killingReward);

            // Update player stats for kill and death
            if (pl.isDatabaseConnected()) {
                pl.addPlayerKill(killer);
                pl.addPlayerToDeath(victim);
            }

            Component rewardPart = Component.join(
                    JoinConfiguration.noSeparators(),
                    Component.text(" и получил ", NamedTextColor.WHITE),
                    Component.text(String.valueOf(killingReward), NamedTextColor.GREEN),
                    Component.text(" изумрудов", NamedTextColor.WHITE)
            );

            Component original = e.deathMessage();

            Component finalMessage;
            if (original != null) {
                // Дополняем существующее сообщение
                finalMessage = original.append(rewardPart);
            } else {
                // Создаём новое сообщение: "Убийца убил Жертву и получил X монет"
                finalMessage = Component.join(
                        JoinConfiguration.noSeparators(),
                        killer.displayName(),
                        Component.text(" убил ", NamedTextColor.WHITE),
                        victim.displayName(),
                        rewardPart
                );
            }

            e.deathMessage(finalMessage);
        } else {
            // Update player stats for death (when no killer exists)
            if (pl.isDatabaseConnected()) {
                pl.addPlayerToDeath(victim);
            }
        }
    }

    public int calculateRespawnTime(int gameTimeMinutes, int deathCount) {
        // Базовая формула
        int time = 5; // 5 секунд минимум

        // +1 секунда за каждые 10 минут игры
        time += (gameTimeMinutes / 10);

        // +2 секунды за каждую смерть
        time += (deathCount * 2);

        // Ограничение максимума (60 секунд)
        return Math.min(time, 60);
    }

    @EventHandler
    public void onFood(FoodLevelChangeEvent e) {
        if (preventAllInteractions(e.getEntity()) || (e.getEntity().getType() == EntityType.PLAYER
                && pl.isTeamB((Player) e.getEntity()) && pl.getGameConfig().zombiesDoNotStarve())) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCraft(CraftItemEvent e) {
        if (e.isCancelled())
            return;

        if (!pl.isTeamB((Player) e.getWhoClicked()) || !pl.isBlockCraftsOnlyForHuman()) {
            for (Material m : pl.getBlockedCrafts()) {
                if (m.equals(e.getRecipe().getResult().getType())) {
                    ((Player) e.getWhoClicked()).playSound(e.getWhoClicked().getLocation(),
                            Sound.BLOCK_NOTE_BLOCK_DIDGERIDOO, 1, 1);
                    e.setCancelled(true);
                    return;
                }
            }
        }
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent e) {
        // Detect King death and set flags
        if (e.getEntity().getPersistentDataContainer().has(pl.getNpcManager().KING_KEY, PersistentDataType.BYTE)) {
            String kingId = pl.getNpcManager().getNpcId(e.getEntity());
            if (kingId != null) {
                if (kingId.equalsIgnoreCase("teamA")) {
                    pl.getGame().teamAKingAlive = false;
                } else if (kingId.equalsIgnoreCase("teamB")) {
                    pl.getGame().teamBKingAlive = false;
                }
                pl.getGame().checkWin();
            }
            return;
        }

        e.getDrops().removeIf(itemStack -> itemStack.hasItemMeta() && itemStack.getItemMeta()
                .getPersistentDataContainer().getOrDefault(pl.KIT_ITEM_TAG, PersistentDataType.BOOLEAN, false));
        if (preventAllInteractions(e.getEntity())) {
            e.getDrops().clear();
            e.setDroppedExp(0);
            return;
        }
    }

    private boolean preventAllInteractions(Entity e) {
        boolean creativePlayersHasInteraction = pl.getGameConfig().creativePlayersCanInteractWithBlocks();
        if (e instanceof Player player && player.getGameMode() == GameMode.CREATIVE) {
            return !creativePlayersHasInteraction;
        }

        return pl.getGame().getState().preventAllInteractions()
                || e.getWorld().getUID().equals(pl.lobby().getWorld().getUID());
    }

    private boolean isBlockInBorder(Block b) {
        if (b == null)
            return false;
        double topY = pl.getGame().getWorld().getBorderTopY();
        double bottomY = pl.getGame().getWorld().getBorderBottomY();
        boolean isTopBorderFinishMove = pl.getGame().getWorld().isFinalMoveTopBorder;
        boolean isBottomBorderFinishMove = pl.getGame().getWorld().isFinalMoveBottomBorder;

        if (b.getY() > topY) {
            return !isTopBorderFinishMove;
        }

        if (b.getY() < bottomY) {
            return !isBottomBorderFinishMove;
        }

        return true;
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE) {
            return;
        }
        
        Block clickedBlock = event.getClickedBlock();
        if (clickedBlock == null || clickedBlock.getType() != Material.ENDER_CHEST) {
            return;
        }
        
        // Проверяем, пытается ли игрок открыть эндер-сундук на вражеской территории
        boolean isTeamBPlayer = pl.isTeamB(player);
        
        // Если игрок человек, а он на территории зомби (в радиусе спавна зомби),
        // или игрок зомби, а он на территории людей (в радиусе спавна людей) - запрещаем открытие
        if (isEnemyTerritory(player, isTeamBPlayer)) {
            event.setCancelled(true);
        }
    }
    
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player) {
            if (player.getGameMode() == GameMode.CREATIVE)
                return;
        }
        Inventory topInventory = event.getView().getTopInventory();
        ItemStack item = event.getCurrentItem();
        if (item == null || item.getType() == Material.AIR) {
            if (event.getHotbarButton() >= 0
                    && event.getHotbarButton() < event.getWhoClicked().getInventory().getSize()) {
                item = event.getWhoClicked().getInventory().getItem(event.getHotbarButton());
            }
        }

        if (item == null || item.getType() == Material.AIR)
            return;

        if (isKitItem(pl.KIT_ITEM_TAG, item, Material.WIND_CHARGE)) {
            if (topInventory.getType() != InventoryType.CRAFTING) {
                event.setCancelled(true);
                event.setResult(Event.Result.DENY);
            }
        }

        if (isKitItem(pl.KIT_ITEM_TAG, item, Material.BOW)) {
            List<InventoryType> allowedInventories = List.of(
                    InventoryType.CRAFTING, InventoryType.ANVIL,
                    InventoryType.ENCHANTING);
            if (!allowedInventories.contains(topInventory.getType())) {
                event.setCancelled(true);
                event.setResult(Event.Result.DENY);
            }
        }
    }
    
    // Метод для проверки, находится ли игрок на вражеской территории
    private boolean isEnemyTerritory(Player player, boolean isPlayerZombie) {
        Location playerLocation = player.getLocation();
        
        // Если игрок - зомби, то вражеская территория - это территория людей (вокруг спавна людей)
        // Если игрок - человек, то вражеская территория - это территория зомби (вокруг спавна зомби)
        if (isPlayerZombie) {
            Location humanSpawn = pl.getGame().getWorld().getTeamASpawn();
            // Проверяем, находится ли игрок в радиусе 50 блоков от спавна людей
            return playerLocation.distance(humanSpawn) <= 50.0;
        } else {
            Location zombieSpawn = pl.getGame().getWorld().getTeamBSpawn();
            // Проверяем, находится ли игрок в радиусе 50 блоков от спавна зомби
            return playerLocation.distance(zombieSpawn) <= 50.0;
        }
    }

    @EventHandler
    public void onVehicleEnter(VehicleEnterEvent e) {
        if (e.getEntered().getPersistentDataContainer().has(pl.getNpcManager().NPC_ID_KEY, PersistentDataType.STRING)) {
            e.setCancelled(true);
            return;
        }
        if (e.getEntered() instanceof Player player) {
            // Ваша логика проверки
            if (preventAllInteractions(player)) {
                e.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onPlayerUseItem(PlayerInteractEvent event) {
        if (preventAllInteractions(event.getPlayer())) {
            event.setCancelled(true);
            return;
        }
        Player player = event.getPlayer();
        ItemStack item = event.getItem();
        if (item == null || item.getType() == Material.AIR || (event.getAction() != Action.RIGHT_CLICK_AIR
                && event.getAction() != Action.RIGHT_CLICK_BLOCK)) {
            return;
        }
        if (item.getType() == Material.ENDER_PEARL) {
            if (!player.hasCooldown(item.getType())) {
                Bukkit.getScheduler().runTaskLater(pl,
                        () -> player.setCooldown(item.getType(), pl.getGameConfig().pearlCooldown() * 20), 1);
            } else {
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_DIDGERIDOO, 1, 1);
                int timeWhenCanUse = player.getCooldown(item.getType()) / 20;
                String formattedMessage = String.format("Использовать можно через: %02d:%02d", timeWhenCanUse / 60,
                        timeWhenCanUse % 60);
                player.sendActionBar(Component.text(formattedMessage, NamedTextColor.RED));
            }
        }
    }
    
    @EventHandler(priority = EventPriority.HIGH)
    public void onFallingBlockLand(EntityChangeBlockEvent event) {
        // Check if the entity is a falling block and it's an anvil
        if (event.getEntity() instanceof FallingBlock fallingBlock) {
            Material fallingMaterial = fallingBlock.getBlockData().getMaterial();
            
            // If it's an anvil or any of its variants (chipped, damaged), prevent the change
            if (fallingMaterial == Material.ANVIL ||
                fallingMaterial == Material.CHIPPED_ANVIL ||
                fallingMaterial == Material.DAMAGED_ANVIL) {
                
                // Prevent the falling anvil from changing the block it lands on
                // This stops the anvil from taking damage and transforming
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onPlayerItemDamage(org.bukkit.event.player.PlayerItemDamageEvent e) {
        if (preventAllInteractions(e.getPlayer())) {
            e.setCancelled(true);
            return;
        }

        ItemStack damagedItem = e.getItem();
        
        // Проверяем, является ли предмет броней
        if (isArmor(damagedItem.getType())) {
            // Отменяем повреждение предмета
            e.setCancelled(true);
            
            // Получаем метаданные предмета
            Damageable damageableMeta = (Damageable) damagedItem.getItemMeta();
            
            // Проверяем, достигло ли повреждение максимального значения
            int currentDamage = damageableMeta.getDamage();
            int maxDurability = damagedItem.getType().getMaxDurability();
            
            // Обновляем повреждение
            int newDamage = currentDamage + e.getDamage();
            
            // Проверяем, если прочность станет 1 или меньше (т.е. maxDurability - newDamage <= 1)
            // или повреждение станет больше или равно максимальному (предмет должен был сломаться)
            if (maxDurability - newDamage <= 1 || newDamage >= maxDurability) {
                // Клонируем предмет с прочностью 1 (т.е. предмет имеет 1 очко прочности из максимально возможных)
                ItemStack brokenItem = damagedItem.clone();
                Damageable brokenMeta = (Damageable) brokenItem.getItemMeta();
                brokenMeta.setDamage(maxDurability - 1); // 1 единица прочности осталась
                brokenItem.setItemMeta(brokenMeta);
                
                // Получаем эндер-сундук игрока
                Inventory enderChest = e.getPlayer().getEnderChest();
                
                // Пытаемся добавить предмет в эндер-сундук
                Map<Integer, ItemStack> overflow = enderChest.addItem(brokenItem);
                
                // Если эндер-сундук полон, дропаем предмет рядом с игроком
                if (!overflow.isEmpty()) {
                    for (ItemStack item : overflow.values()) {
                        e.getPlayer().getWorld().dropItemNaturally(e.getPlayer().getLocation(), item);
                    }
                }
                
                // Устанавливаем повреждение исходного предмета на maxDurability - 1 (1 прочность осталась)
                if (damagedItem.getType().toString().contains("_HELMET")) {
                    e.getPlayer().getInventory().setHelmet(null);
                } else if (damagedItem.getType().toString().contains("_CHESTPLATE")) {
                    e.getPlayer().getInventory().setChestplate(null);
                } else if (damagedItem.getType().toString().contains("_LEGGINGS")) {
                    e.getPlayer().getInventory().setLeggings(null);
                } else if (damagedItem.getType().toString().contains("_BOOTS")) {
                    e.getPlayer().getInventory().setBoots(null);
                }
            } else {
                // Обновляем прочность предмета только если он не достиг порога поломки
                damageableMeta.setDamage(newDamage);
                damagedItem.setItemMeta(damageableMeta);
            }
        }
    }
    
    // Вспомогательный метод для проверки, является ли предмет броней
    private boolean isArmor(Material material) {
        return material.name().endsWith("_HELMET") ||
               material.name().endsWith("_CHESTPLATE") ||
               material.name().endsWith("_LEGGINGS") ||
               material.name().endsWith("_BOOTS");
    }
}
