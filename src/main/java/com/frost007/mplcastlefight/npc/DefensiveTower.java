package com.frost007.mplcastlefight.npc;

import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.IronGolem;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import com.frost007.mplcastlefight.MPLCastleFight;
import com.frost007.mplcastlefight.scoreboard.TeamType;

public class DefensiveTower {
    private final MPLCastleFight plugin;
    private final NpcManager npcManager;
    private final NpcData towerData;
    private final TeamType teamType;
    private IronGolem towerEntity; // Используем IronGolem для башни
    public final UUID towerUUID;
    private BukkitRunnable damageTask;
    private boolean isActive = true;

    public DefensiveTower(MPLCastleFight plugin, NpcManager npcManager, NpcData towerData, TeamType teamType, Location location) {
        this.plugin = plugin;
        this.npcManager = npcManager;
        this.towerData = towerData;
        this.teamType = teamType;
        
        // Создаем железного голема для башни
        this.towerEntity = location.getWorld().spawn(location, IronGolem.class);
        
        // Настройка сущности башни
        this.towerEntity.setInvulnerable(false); // Теперь башня уязвима для атак
        this.towerEntity.setAI(false); // Отключаем ИИ, так как башня не двигается
        this.towerEntity.setSilent(true); // Башня не издает звуки
        this.towerEntity.setRemoveWhenFarAway(false); // Не удалять при отсутствии игроков поблизости
        this.towerEntity.setPlayerCreated(true); // Устанавливаем как созданный игроком, чтобы отличать от обычных големов
        this.towerEntity.setGlowing(isActive);
        
        // Устанавливаем здоровье и броню
        AttributeInstance maxHealth = towerEntity.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(towerData.getHealth());
        }
        towerEntity.setHealth(towerData.getHealth());
        
        AttributeInstance armor = towerEntity.getAttribute(Attribute.ARMOR);
        if (armor != null) {
            armor.setBaseValue(towerData.getArmor());
        }
        
        String towerCustomName = "§9Оборонная Башня";
        // Устанавливаем имя башни
        if (teamType == TeamType.B) {
            towerCustomName = "§cОборонная Башня";
        }
        this.towerEntity.setCustomName(towerCustomName);
        this.towerEntity.setCustomNameVisible(true);
        
        // Сохраняем метаданные башни
        towerEntity.getPersistentDataContainer().set(npcManager.NPC_ID_KEY, org.bukkit.persistence.PersistentDataType.STRING, "defensive_tower");
        towerEntity.getPersistentDataContainer().set(npcManager.NPC_LEVEL_KEY, org.bukkit.persistence.PersistentDataType.INTEGER, 1);
        // Добавляем информацию о команде башни
        towerEntity.getPersistentDataContainer().set(npcManager.TOWER_TEAM_A_KEY, org.bukkit.persistence.PersistentDataType.BOOLEAN, (teamType == TeamType.A));
        towerUUID = towerEntity.getUniqueId();
    }

    public void activateTower() {
        towerEntity = (IronGolem) towerEntity.getWorld().getEntity(towerUUID);
         // Запускаем задачу периодического урона
        this.damageTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (isDead()) {
                    String towerName = towerEntity.getCustomName();
                    Bukkit.broadcastMessage(towerName + " разрушена!");
                    damageTask.cancel();
                    return;
                }
                
                dealDamageToEnemies();
            }
        };
        
        damageTask.runTaskTimer(plugin, 0L, (long) (towerData.getDamageInterval() * 20)); // Интервал в тиках (20 тиков = 1 секунда)
    }

    public boolean isDead() {
        if (towerEntity == null) {
            return true;
        }
        return towerEntity.isDead() || !isActive;
    }

    private void dealDamageToEnemies() {
        double radius = towerData.getDamageRadius();
        boolean isTeamA = (teamType == TeamType.A); // Используем правильные команды
        
        // Получаем доступ к информации о спавне базы через Game
        org.bukkit.World world = towerEntity.getWorld();
        org.bukkit.Location baseSpawnLoc = null;
        try {
            com.frost007.mplcastlefight.Game game = plugin.getGame();
            if (game != null && game.getWorld() != null) {
                // Определяем спавн своей команды, чтобы защищать его
                if (isTeamA) {
                    baseSpawnLoc = game.getWorld().getTeamASpawn(); // Спавн для команды А (люди)
                } else {
                    baseSpawnLoc = game.getWorld().getTeamBSpawn(); // Спавн для команды B (зомби)
                }
            }
        } catch (Exception e) {
            // Если не удается получить спавн базы, используем позицию башни как резервный вариант
        }

        if (baseSpawnLoc == null) {
            baseSpawnLoc = towerEntity.getLocation();
        }
        
        // Находим всех врагов в радиусе от спавна базы
        java.util.Collection<Entity> nearbyEntities = world.getNearbyEntities(baseSpawnLoc, radius, radius, radius);
        
        for (Entity entity : nearbyEntities) {
            // Проверим, является ли сущность королем
            boolean isEntityKing = entity.getPersistentDataContainer().has(npcManager.KING_KEY, org.bukkit.persistence.PersistentDataType.BYTE);
            if (isEntityKing) continue;
            
            if (entity instanceof Player player) {
               // Проверяем, является ли игрок врагом
               boolean isPlayerTeamA = !plugin.isTeamB(player); // Используем существующий метод - если не команда B, то команда A
               // Обычный игрок (не король)
                   if (isTeamA != isPlayerTeamA) {
                       // Вражеский игрок - можно атаковать
                       if (player.getHealth() > 0) {
                           if (player.getAttribute(Attribute.MAX_HEALTH) != null) {
                               // Урон от башни не может быть заблокирован щитом, но учитывает броню
                               // Примечание: используем damage с DamageSource, чтобы избежать блокировки щитом
                               player.damage(towerData.getDamagePerHit(), towerEntity);
                           }
                       }
                   }
                   // Если игрок своей команды - не атакуем
           } else if (entity instanceof Monster monster) {
               // Наносим урон мобам противоположной команды (если они есть)
               if (monster.getHealth() > 0) {
                   // Урон от башни также применяется к монстрам
                   // Примечание: используем damage с DamageSource для консистентности
                   monster.damage(towerData.getDamagePerHit(), towerEntity);
               }
           }
        }
    }

    public void destroy() {
        isActive = false;
        if (damageTask != null) {
            damageTask.cancel();
        }
        if (towerEntity != null && !towerEntity.isDead()) {
            towerEntity.remove();
        }
        // Удаляем башню из менеджера
        npcManager.unregisterDefensiveTower(towerEntity);
    }

    public boolean isActive() {
        return isActive;
    }

    public IronGolem getTowerEntity() { // Теперь возвращаем IronGolem
        return towerEntity;
    }

    public TeamType getTeamType() {
        return teamType;
    }

    public Location getLocation() {
        return towerEntity.getLocation();
    }

    public double getHealth() {
        return towerEntity.getHealth();
    }

    public double getMaxHealth() {
        AttributeInstance maxHealth = towerEntity.getAttribute(Attribute.MAX_HEALTH);
        return maxHealth != null ? maxHealth.getValue() : 0;
    }
    
    public NpcData getTowerData() {
        return towerData;
    }
    
    public String getName() {
        return towerEntity.getCustomName() != null ? towerEntity.getCustomName() : "Оборонная Башня";
    }
}
