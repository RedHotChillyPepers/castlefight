package com.frost007.mplcastlefight;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.jetbrains.annotations.NotNull;

import com.frost007.mplcastlefight.balancing.TeamBalancer;
import com.frost007.mplcastlefight.database.DatabaseManager;
import com.frost007.mplcastlefight.displays.TopDisplay;
import com.frost007.mplcastlefight.economy.VirtualEconomy;
import com.frost007.mplcastlefight.mine.MineConfig;
import com.frost007.mplcastlefight.mine.MineManager;
import com.frost007.mplcastlefight.npc.NpcConfig;
import com.frost007.mplcastlefight.npc.NpcListener;
import com.frost007.mplcastlefight.npc.NpcManager;
import com.frost007.mplcastlefight.placeholder.CFPlaceholderExpansion;
import com.frost007.mplcastlefight.pvp.PvpConfig;
import com.frost007.mplcastlefight.scoreboard.ScoreboardManager;
import com.frost007.mplcastlefight.scoreboard.TeamType;
import com.frost007.mplcastlefight.upgrade.SmithingUpgradeManager;
import com.frost007.mplcastlefight.world.CapturePointManager;

import net.skinsrestorer.api.SkinsRestorer;
import net.skinsrestorer.api.SkinsRestorerProvider;

public final class MPLCastleFight extends JavaPlugin implements Listener {
    private static MPLCastleFight instance;
    public float creeperExplosionPower = 5f;

    private final ThreadPoolExecutor singleThreadExecutor = (ThreadPoolExecutor) Executors.newFixedThreadPool(1);
    private SkinsRestorer skinsRestorerAPI;
    private final List<Location> zombiesSpawns = new ArrayList<>();
    private final List<PotionEffect> mobPotionEffects = new ArrayList<>();

    private List<Material> blockedCrafts = new ArrayList<>();

    private GameConfig gameConfig;
    private Game game;
    public final NamespacedKey KIT_ITEM_TAG = NamespacedKey.fromString("zombiegame:kit_item");

    private final List<TopDisplay> topDisplays = new ArrayList<>();
    public final NamespacedKey TOP_DISPLAY_TAG = NamespacedKey.fromString("zombiegame:top_display");
    private boolean blockCraftsOnlyForHuman = true;
    private YamlConfiguration strings;
    public ConcurrentMap<Player, CompassMode> compassModes = new ConcurrentHashMap<>();
    public ConcurrentMap<UUID, String> playersChoices = new ConcurrentHashMap<>();
    public Set<UUID> playersAsSpectators = Collections.synchronizedSet(new HashSet<>());
    private ConcurrentMap<UUID, Integer> playerDeaths = new ConcurrentHashMap<>(); // <UUID, Integer>
    public ConcurrentMap<UUID, Long> playerRespawnTime = new ConcurrentHashMap<>(); // <UUID, Integer>
    
    private DatabaseManager databaseManager;
    private TeamBalancer teamBalancer;
    public int freezeTicks = 3;
    public VirtualEconomy economy;

    public static MPLCastleFight getInstance() {
        return instance;
    }

    private NpcConfig npcConfig;
    private NpcManager npcManager;
    private MineConfig mineConfig;
    private MineManager mineManager;
    public PvpConfig pvpConfig;
    public ScoreboardManager scoreboardManager;
    public CapturePointManager capturePointManager;

    public NpcConfig getNpcConfig() {
        return npcConfig;
    }

    public ScoreboardManager getScoreboardManager() {
        return scoreboardManager;
    }

    public int getTeamASize() {
        return scoreboardManager.countTeamA();
    }

    public int getTeamBSize() {
        return scoreboardManager.countTeamB();
    }

    public NpcManager getNpcManager() {
        return npcManager;
    }

    public MineManager getMineManager() {
        return mineManager;
    }

    @Override
    public void onEnable() {
        strings = new YamlConfiguration();
        try {
            File f = new File(getDataFolder() + File.separator + "strings.yml");
            if (!f.exists()) {
                f.getParentFile().mkdirs();
                saveResource("strings.yml", false);
            }
            strings.load(f);
        } catch (IOException e) {
            throw new RuntimeException(e);
        } catch (InvalidConfigurationException e) {
            throw new RuntimeException(e);
        }
        economy = new VirtualEconomy();
        instance = this;
        getServer().getMessenger().registerOutgoingPluginChannel(this, "BungeeCord");
        try {
            saveDefaultConfig();
            if (getConfig().contains("mob-effects")) {
                for (String line : getConfig().getStringList("mob-effects")) {
                    String[] data = line.split(" ");
                    String type = data[0];
                    int power = data.length == 1 ? 0 : Integer.valueOf(data[1]) - 1;
                    PotionEffectType t = PotionEffectType.getByName(type);
                    if (t == null) {
                        getLogger().warning("Нет эффекта с именем " + type);
                        continue;
                    }
                    mobPotionEffects.add(new PotionEffect(t, 260, power, false, false, true));
                }
            } else {
                mobPotionEffects.add(new PotionEffect(PotionEffectType.MINING_FATIGUE, 260, 1, false, false, true));
                mobPotionEffects.add(new PotionEffect(PotionEffectType.NIGHT_VISION, 260, 1, false, false, true));
            }
            blockCraftsOnlyForHuman = getConfig().getBoolean("block-crafts-only-for-human", true);
            gameConfig = new GameConfig(this, getConfig().getConfigurationSection("game"));
            pvpConfig = new PvpConfig(this);
            freezeTicks = gameConfig.borderWarningFreezeTime();
            creeperExplosionPower = gameConfig.creeperExplosionPower();
            if (getConfig().contains("blocked-crafts")) {
                getConfig().getStringList("blocked-crafts").forEach(s -> {
                    try {
                        blockedCrafts.add(Material.valueOf(s.toUpperCase()));
                    } catch (Throwable t) {
                        getLogger().warning("В списке blocked-crafts указан несуществующий предмет: " + s);
                    }
                });
            }
        } catch (Throwable t) {
            getLogger().warning("Не удалось загрузить конфиг:");
            t.printStackTrace();
            getLogger().warning("Плагин будет выключен.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        new BukkitRunnable() {
            private int counter = 0;

            @Override
            public void run() {
                try {
                    skinsRestorerAPI = SkinsRestorerProvider.get();
                    cancel();
                } catch (IllegalStateException e) {
                    counter++;
                    if (counter == 100) {
                        getLogger().warning("Не удалось получить API SkinsRestorer.");
                        cancel();
                    }
                }
            }
        }.runTaskTimer(this, 1, 1);
        scoreboardManager = new ScoreboardManager(this);
        capturePointManager = new CapturePointManager(this, scoreboardManager.teamA, scoreboardManager.teamB);
        getServer().getPluginManager().registerEvents(new Events(this), this);
        getServer().getPluginManager().registerEvents(capturePointManager, this);
        Command cmd = new Command(this);
        getCommand("cf").setExecutor(cmd);
        getCommand("cf").setTabCompleter(cmd);
        game = new Game(this);


        getServer().getScheduler().runTaskLater(this, () -> {
            try {
                loadTopDisplays();
            } catch (Throwable t) {
                t.printStackTrace();
            }
        }, 60);

        getServer().getScheduler().runTaskTimer(this, () -> topDisplays.forEach(TopDisplay::triggerUpdate), 200, 200);
        npcConfig = new NpcConfig(this);
        npcManager = new NpcManager(this, npcConfig);
        mineConfig = new MineConfig(this);
        mineManager = new MineManager(this, mineConfig);
        
        // Initialize database manager and team balancer
        try {
            databaseManager = new DatabaseManager(this);
            teamBalancer = new TeamBalancer(databaseManager);
        } catch (Exception e) {
            getLogger().severe("Failed to initialize database manager: " + e.getMessage());
            getLogger().info("Continuing without database functionality...");
            // Create a mock team balancer that uses fallback mechanisms if database fails
            teamBalancer = new TeamBalancer(null); // Will use fallback in TeamBalancer
        }
        
        getServer().getPluginManager().registerEvents(new NpcListener(this, npcManager), this);

        // Populate blocked crafts from NPCs and special items
        blockedCrafts.addAll(npcConfig.getAllSoldMaterials());
        blockedCrafts.add(Material.MACE);
        blockedCrafts.add(Material.TRIDENT);
        blockedCrafts.add(Material.ENCHANTING_TABLE);
        blockedCrafts.add(Material.BREWING_STAND);
        blockedCrafts.add(Material.ENDER_CHEST);
        blockedCrafts.add(Material.SMITHING_TABLE);
        blockedCrafts.add(Material.GRINDSTONE);
        blockedCrafts.add(Material.ANVIL);
        blockedCrafts.add(Material.FURNACE);
        blockedCrafts.add(Material.BLAST_FURNACE);
        blockedCrafts.add(Material.SHIELD);
        
        // Add armor types to blocked crafts
        blockedCrafts.add(Material.LEATHER_HELMET);
        blockedCrafts.add(Material.LEATHER_CHESTPLATE);
        blockedCrafts.add(Material.LEATHER_LEGGINGS);
        blockedCrafts.add(Material.LEATHER_BOOTS);
        blockedCrafts.add(Material.CHAINMAIL_HELMET);
        blockedCrafts.add(Material.CHAINMAIL_CHESTPLATE);
        blockedCrafts.add(Material.CHAINMAIL_LEGGINGS);
        blockedCrafts.add(Material.CHAINMAIL_BOOTS);
        blockedCrafts.add(Material.IRON_HELMET);
        blockedCrafts.add(Material.IRON_CHESTPLATE);
        blockedCrafts.add(Material.IRON_LEGGINGS);
        blockedCrafts.add(Material.IRON_BOOTS);
        blockedCrafts.add(Material.DIAMOND_HELMET);
        blockedCrafts.add(Material.DIAMOND_CHESTPLATE);
        blockedCrafts.add(Material.DIAMOND_LEGGINGS);
        blockedCrafts.add(Material.DIAMOND_BOOTS);
        blockedCrafts.add(Material.NETHERITE_HELMET);
        blockedCrafts.add(Material.NETHERITE_CHESTPLATE);
        blockedCrafts.add(Material.NETHERITE_LEGGINGS);
        blockedCrafts.add(Material.NETHERITE_BOOTS);
        blockedCrafts.add(Material.GOLDEN_HELMET);
        blockedCrafts.add(Material.GOLDEN_CHESTPLATE);
        blockedCrafts.add(Material.GOLDEN_LEGGINGS);
        blockedCrafts.add(Material.GOLDEN_BOOTS);
        blockedCrafts.add(Material.TURTLE_HELMET);
        
        // Add swords to blocked crafts
        blockedCrafts.add(Material.WOODEN_SWORD);
        blockedCrafts.add(Material.STONE_SWORD);
        blockedCrafts.add(Material.IRON_SWORD);
        blockedCrafts.add(Material.DIAMOND_SWORD);
        blockedCrafts.add(Material.NETHERITE_SWORD);
        blockedCrafts.add(Material.GOLDEN_SWORD);
        
        // Add axes to blocked crafts
        blockedCrafts.add(Material.WOODEN_AXE);
        blockedCrafts.add(Material.STONE_AXE);
        blockedCrafts.add(Material.IRON_AXE);
        blockedCrafts.add(Material.DIAMOND_AXE);
        blockedCrafts.add(Material.NETHERITE_AXE);
        blockedCrafts.add(Material.GOLDEN_AXE);
        
        // Add pickaxes to blocked crafts
        blockedCrafts.add(Material.WOODEN_PICKAXE);
        blockedCrafts.add(Material.STONE_PICKAXE);
        blockedCrafts.add(Material.IRON_PICKAXE);
        blockedCrafts.add(Material.DIAMOND_PICKAXE);
        blockedCrafts.add(Material.NETHERITE_PICKAXE);
        blockedCrafts.add(Material.GOLDEN_PICKAXE);
        
        // Add shovels to blocked crafts
        blockedCrafts.add(Material.WOODEN_SHOVEL);
        blockedCrafts.add(Material.STONE_SHOVEL);
        blockedCrafts.add(Material.IRON_SHOVEL);
        blockedCrafts.add(Material.DIAMOND_SHOVEL);
        blockedCrafts.add(Material.NETHERITE_SHOVEL);
        blockedCrafts.add(Material.GOLDEN_SHOVEL);
        
        // Add hoes to blocked crafts
        blockedCrafts.add(Material.WOODEN_HOE);
        blockedCrafts.add(Material.STONE_HOE);
        blockedCrafts.add(Material.IRON_HOE);
        blockedCrafts.add(Material.DIAMOND_HOE);
        blockedCrafts.add(Material.NETHERITE_HOE);
        blockedCrafts.add(Material.GOLDEN_HOE);
        
        // Регистрация кузнечных рецептов для улучшения брони
        SmithingUpgradeManager smithingManager = new SmithingUpgradeManager(this);
        smithingManager.registerSmithingRecipes();
        smithingManager.registerSmithingUpgradeListener(); // Регистрация слушателя для ограничений улучшений
        
        // Регистрация PlaceholderAPI расширения
        registerPlaceholderExpansion();
    }

    public void addPlayerToDeath(Player player) {
        int currentDeath = playerDeaths.getOrDefault(player.getUniqueId(), 0);
        currentDeath++;
        playerDeaths.put(player.getUniqueId(), currentDeath);
        
        // Update player stats for death
        if (databaseManager != null && isDatabaseConnected()) {
            databaseManager.updatePlayerStatsAfterCombat(player.getUniqueId(), player.getName(), false);
        }
    }
    
    /**
     * Record a kill for the killer player
     * @param killer The player who made the kill
     */
    public void addPlayerKill(Player killer) {
        // Update player stats for kill
        if (databaseManager != null && isDatabaseConnected()) {
            databaseManager.updatePlayerStatsAfterCombat(killer.getUniqueId(), killer.getName(), true);
        }
    }

    public int getPlayerDeaths(Player player) {
        return playerDeaths.getOrDefault(player.getUniqueId(), 0);
    }

    private String getCompassModeTitle(Player p) {
        return switch (compassModes.getOrDefault(p, CompassMode.AUTO)) {
            case AUTO -> strings.getString("general.compass-auto-mode-title");
            case MANUAL -> strings.getString("general.compass-manual-mode-title");
        };
    }

    public Location lobby() {
        String string = getConfig().getString("lobby", "world 0 100 0");
        return locationFromString(string);
    }

    public void saveTops() {
        for (String type : topValues) {
            if (!getConfig().contains("top." + type))
                continue;
            ConfigurationSection s = getConfig().getConfigurationSection("top." + type);
            Optional<TopDisplay> display = topDisplays.stream().filter(topDisplay -> topDisplay.getType().equals(type))
                    .findAny();
            if (display.isPresent()) {
                s.set("pos", locationToString(display.get().getPosition(), false));
                s.set("direction", display.get().getHorizontalRotation());
            } else {
                s.set("pos", null);
                s.set("direction", null);
            }
        }
        saveConfig();
    }

    public List<String> getLobbyScoreboardConfig() {
        return getConfig().getStringList("scoreboards.lobby");
    }

    public List<String> getIngameScoreboardConfig() {
        return getConfig().getStringList("scoreboards.ingame");
    }

    private final List<String> topValues = List.of("players_killed", "zombies_killed", "wins_as_player",
            "wins_as_zombie");

    private void loadTopDisplays() {
        if (!getConfig().contains("top"))
            return;
        for (String type : topValues) {
            if (!getConfig().contains("top." + type + ".pos")) {
                getLogger().info("Top " + type + " not found");
                continue;
            }
            Location l = locationFromString(getConfig().getString("top." + type + ".pos"));
            float direction = (float) getConfig().getDouble("top." + type + ".direction");
            topDisplays.add(new TopDisplay(this, type, l, direction));
        }
    }

    public Location locationFromString(String string) {
        String[] s = string.split(" ");
        World w = Bukkit.getWorld(s[0]);
        if (w == null) {
            w = Bukkit.getWorlds().get(0);
            Bukkit.getLogger()
                    .warning("World " + s[0] + " (which is set in config) not found! Using world " + w.getName());
        }
        if (s.length > 4) {
            return new Location(w, Double.parseDouble(s[1]), Double.parseDouble(s[2]), Double.parseDouble(s[3]),
                    Float.parseFloat(s[4]), Float.parseFloat(s[5]));
        } else {
            return new Location(w, Double.parseDouble(s[1]), Double.parseDouble(s[2]), Double.parseDouble(s[3]));
        }
    }

    public void syncPlayersWithMainScoreboardTeams() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            syncPlayerWithMainScoreboardTeam(player);
        }
    }

    public void syncPlayerWithMainScoreboardTeam(Player player) {
        // Синхронизируем конкретного игрока с командой в основном scoreboard для
        // корректной работы с сообщениями о смерти
        Scoreboard mainScoreboard = Bukkit.getScoreboardManager().getMainScoreboard();
        Team mainMonstersTeam = mainScoreboard.getTeam("teamB");
        Team mainPlayersTeam = mainScoreboard.getTeam("teamA");

        if (mainMonstersTeam != null && mainPlayersTeam != null) {
            if (isTeamB(player)) {
                if (!mainMonstersTeam.hasPlayer(player)) {
                    mainMonstersTeam.addPlayer(player);
                }
                if (mainPlayersTeam.hasPlayer(player)) {
                    mainPlayersTeam.removePlayer(player);
                }
            } else {
                if (!mainPlayersTeam.hasPlayer(player)) {
                    mainPlayersTeam.addPlayer(player);
                }
                if (mainMonstersTeam.hasPlayer(player)) {
                    mainMonstersTeam.removePlayer(player);
                }
            }
        }
    }

    public String locationToString(Location l, boolean shortDoubles) {
        List<String> data = new ArrayList<>();
        data.add(l.getWorld().getName());
        data.add(String.valueOf(shortDoubles ? l.getBlockX() : l.getX()));
        data.add(String.valueOf(shortDoubles ? l.getBlockY() : l.getY()));
        data.add(String.valueOf(shortDoubles ? l.getBlockZ() : l.getZ()));
        data.add(String.valueOf(shortDoubles ? (int) l.getYaw() : l.getYaw()));
        data.add(String.valueOf(shortDoubles ? (int) l.getPitch() : l.getPitch()));
        return String.join(" ", data);
    }

    public boolean isTeamA(OfflinePlayer p) {
        return scoreboardManager.teamA.hasPlayer(p);
    }

    public boolean isTeamB(OfflinePlayer p) {
        return scoreboardManager.teamB.hasPlayer(p);
    }

    public void putPlayerToTeam(Player player, TeamType teamType) {
        boolean hasPlayer = false;
        if (teamType == TeamType.A) {
            hasPlayer = scoreboardManager.teamA.hasPlayer(player);
        } else if (teamType == TeamType.B) {
            hasPlayer = scoreboardManager.teamB.hasPlayer(player);
        }
        scoreboardManager.assignPlayerToTeam(player, teamType);

        if (!hasPlayer) {
            player.getInventory().clear();
            player.setExp(0);
            player.setLevel(0);
        }

        for (PotionEffect e : new ArrayList<>(player.getActivePotionEffects())) {
            if (e.isInfinite())
                player.removePotionEffect(e.getType());
        }
        int hp = 20;
        if (game.getTimeNow() <= gameConfig.disableHumanHpBoostTime()) {
            hp = gameConfig.humanHpBoost();
        }
        player.getAttribute(Attribute.MAX_HEALTH).setBaseValue(hp);
        player.setHealth(hp);
        player.setSaturation(5);
        player.setFoodLevel(20);
        player.setGameMode(GameMode.SURVIVAL);
        Location loc = game.getWorld().getTeamASpawn();
        if (teamType == TeamType.B) {
            loc = game.getWorld().getTeamBSpawn();
        }
        player.teleportAsync(loc);

        // Синхронизируем игрока с командой в основном scoreboard
    }

    @Override
    public void onDisable() {
        topDisplays.forEach(TopDisplay::despawn);

        // Очищаем команды из основного scoreboard при выключении плагина
        scoreboardManager.onPluginDisable();
        
        // Close database connection
        if (databaseManager != null) {
            databaseManager.close();
        }

        singleThreadExecutor.shutdown();
        try {
            singleThreadExecutor.awaitTermination(1, TimeUnit.NANOSECONDS);
        } catch (InterruptedException e) {
        }
    }

    public Game getGame() {
        return game;
    }

    public GameConfig getGameConfig() {
        return gameConfig;
    }

    public YamlConfiguration getStrings() {
        return strings;
    }

    public List<Location> getZombiesSpawns() {
        return zombiesSpawns;
    }

    public List<PotionEffect> getMobPotionEffects() {
        return mobPotionEffects;
    }

    public List<TopDisplay> getTopDisplays() {
        return topDisplays;
    }

    public List<String> getTopValues() {
        return topValues;
    }

    public SkinsRestorer getSkinsRestorerAPI() {
        return skinsRestorerAPI;
    }

    public boolean isBlockCraftsOnlyForHuman() {
        return blockCraftsOnlyForHuman;
    }

    public List<Material> getBlockedCrafts() {
        return blockedCrafts;
    }
    
    public TeamBalancer getTeamBalancer() {
        return teamBalancer;
    }
    
    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }
    
    public boolean isDatabaseConnected() {
        try {
            return databaseManager != null && databaseManager.getConnection() != null && !databaseManager.getConnection().isClosed();
        } catch (Exception e) {
            return false;
        }
    }

    public void setFreezeTicks(int freezeTicks) {
        this.freezeTicks = freezeTicks;
    }

    public @NotNull String playerRespawnTimeFormatted(Player player) {
        long now = System.currentTimeMillis();
        long endTime = game.getPl().playerRespawnTime.getOrDefault(player.getUniqueId(), -1L);
        if (endTime == -1L) return "";
        long diff = endTime - now;
        if (diff < 0) return String.format("%02d:%02d", 0, 0);
        long totalSeconds = diff / 1000;
        long minutes = totalSeconds / 60;
        long seconds = totalSeconds % 60;

        return String.format("%02d:%02d", minutes, seconds);
    }

    private void registerPlaceholderExpansion() {
        // Проверяем, установлен ли PlaceholderAPI
        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new CFPlaceholderExpansion(this).register();
            getLogger().info("PlaceholderAPI расширение для CastleFight успешно зарегистрировано!");
        } else {
            getLogger().warning("PlaceholderAPI не найден! Расширение не будет зарегистрировано.");
        }
    }
}
