package com.frost007.mplcastlefight;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.jetbrains.annotations.Nullable;

import com.frost007.mplcastlefight.features.Feature;
import com.frost007.mplcastlefight.npc.DefensiveTower;
import com.frost007.mplcastlefight.scheduling.EndgameTimer;
import com.frost007.mplcastlefight.scheduling.StartTimer;
import com.frost007.mplcastlefight.scoreboard.TeamNamesManager;
import com.frost007.mplcastlefight.scoreboard.TeamType;
import com.frost007.mplcastlefight.world.GameWorld;
import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;

@SuppressWarnings("deprecation")
public class Game {
    private final MPLCastleFight pl;
    private BukkitRunnable currentTimer;
    private GameWorld world;
    private State state = State.WAITING;
    private final Set<Feature> activatedFeatures = new HashSet<>();
    private boolean started = false;
    private boolean adminSoloStarted = false;
    public boolean teamAKingAlive = true;
    public boolean teamBKingAlive = true;
    private UUID teamAKingUUID;
    private UUID teamBKingUUID;
    public BossBar teamAKingBossBar;
    public BossBar teamBKingBossBar;
    private TeamNamesManager teamNamesManager;

    public Game(MPLCastleFight pl) {
        this.pl = pl;
        createWorld();
        this.teamNamesManager = new TeamNamesManager(pl);
    }

    public void worldLoaded() {
        pl.capturePointManager.onWorldCreated();
        if (world == null)
            throw new IllegalStateException("World is null before worldLoaded!");
        world.getWorld().setGameRule(GameRule.SPECTATORS_GENERATE_CHUNKS, false);
        state = State.WAITING;
        if (pl.getGameConfig().playersNeeded() > 0) {
            if (!started) {
                if (Bukkit.getOnlinePlayers().size() >= pl.getGameConfig().playersNeeded()) {
                    startTimer(false);
                } else {
                    pl.scoreboardManager.updateStatus("ещё " + (pl.getGameConfig().playersNeeded() - Bukkit.getOnlinePlayers().size()));
                }
            }
        } else {
            pl.scoreboardManager.updateStatus("запуска");
        }
    }

    private void createWorld() {
        world = new GameWorld(this);
    }

    public void endHumanHpBoost() {
        Bukkit.broadcastMessage(ChatColor.GOLD + "\n Двойное здоровье людей завершилось! \n");
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1, 1);
            if (p.getHealth() > 20)
                p.setHealth(20);
            p.getAttribute(Attribute.MAX_HEALTH).setBaseValue(20);
        }
    }

    public void joinLobby(Player p) {
        p.getAttribute(Attribute.MAX_HEALTH).setBaseValue(20);
        p.setHealth(20);
        p.setFoodLevel(20);
        p.setExp(0);
        p.setLevel(0);
        p.setGameMode(GameMode.ADVENTURE);
        p.getInventory().clear();
        p.setShoulderEntityLeft(null);
        p.setShoulderEntityRight(null);
        new ArrayList<>(p.getActivePotionEffects()).forEach(effect -> p.removePotionEffect(effect.getType()));
        pl.scoreboardManager.setScoreboardForPlayer(p);
        p.teleportAsync(pl.lobby());
        if (pl.getGameConfig().playersNeeded() > 0 && !started) {
            if (world.isLoaded()) {
                if (pl.getGameConfig().playersNeeded() <= Bukkit.getOnlinePlayers().size()
                        && (currentTimer == null || currentTimer.isCancelled()))
                    startTimer(false);
            }
            if (state == State.WAITING)
                pl.scoreboardManager.updateStatus("ещё " + (pl.getGameConfig().playersNeeded() - Bukkit.getOnlinePlayers().size()));
        }
        broadcastJoinMessage(p);
    }

    public void broadcastJoinMessage(Player player) {
        Component message = Component.text("[+] ", NamedTextColor.GREEN)
                .append(Component.text(player.getDisplayName())
                        .clickEvent(ClickEvent.suggestCommand("/tell " + player.getName() + " "))
                        .hoverEvent(HoverEvent.showEntity(HoverEvent.ShowEntity.showEntity(
                                player.getType().getKey(),
                                player.getUniqueId(),
                                Component.text(player.getName())))))
                .append(Component.text(" присоединился к игре", NamedTextColor.WHITE));
        Bukkit.broadcast(message);
    }

    public void joinIngame(Player p) {
        pl.scoreboardManager.setScoreboardForPlayer(p);
        if (pl.scoreboardManager.teamB.hasPlayer(p)) {
            if (pl.playerRespawnTime.getOrDefault(p.getUniqueId(), -1L) >= 0) {
                makeSpectatorBeforeRespawn(p);
            } else {
                pl.putPlayerToTeam(p, TeamType.B);
            }
            return;
        }

        if (pl.scoreboardManager.teamA.hasPlayer(p)) {
            if (pl.playerRespawnTime.getOrDefault(p.getUniqueId(), -1L) >= 0) {
                makeSpectatorBeforeRespawn(p);
            } else {
                pl.putPlayerToTeam(p, TeamType.A);
            }
            return;
        }

        if (getTimeNow() > pl.getGameConfig().joinAsSpectatorAfterTime()) {
            p.setGameMode(GameMode.SPECTATOR);
            p.getAttribute(Attribute.MAX_HEALTH).setBaseValue(20);
            p.setHealth(20);
            p.setFoodLevel(20);
            p.getInventory().clear();
            new ArrayList<>(p.getActivePotionEffects()).forEach(effect -> p.removePotionEffect(effect.getType()));
            p.setSaturation(5);
            Location loc;
            if (new Random().nextBoolean()) {
                loc = world.getTeamASpawn();
            } else {
                loc = world.getTeamBSpawn();
            }
            p.teleportAsync(loc);
            return;
        }
        p.getAttribute(Attribute.MAX_HEALTH).setBaseValue(pl.getGameConfig().humanHpBoost());
        p.setHealth(pl.getGameConfig().humanHpBoost());
        p.setFoodLevel(20);
        p.getInventory().clear();
        new ArrayList<>(p.getActivePotionEffects()).forEach(effect -> p.removePotionEffect(effect.getType()));
        p.setSaturation(5);
        if (pl.scoreboardManager.countTeamA() < pl.scoreboardManager.countTeamB()) {
            pl.putPlayerToTeam(p, TeamType.A);
        } else {
            pl.putPlayerToTeam(p, TeamType.B);
        }
    }

    public void makeSpectatorBeforeRespawn(Player player) {
        player.setGameMode(GameMode.SPECTATOR);
    }

    public void playersNeededChanged() {
        if (started)
            return;
        if (state.isIngame())
            return;
        if (!world.isLoaded())
            return;
        if (pl.getGameConfig().playersNeeded() < 1) {
            cancelCurrentTimer();
            pl.scoreboardManager.updateStatus("запуска");
            return;
        }
        switch (state) {
            case WAITING -> {
                if (Bukkit.getOnlinePlayers().size() >= pl.getGameConfig().playersNeeded())
                    startTimer(false);
                else
                    pl.scoreboardManager.updateStatus("ещё " + (pl.getGameConfig().playersNeeded() - Bukkit.getOnlinePlayers().size()));
            }
            case STARTING -> {
                if (Bukkit.getOnlinePlayers().size() < pl.getGameConfig().playersNeeded()) {
                    cancelCurrentTimer();
                    state = State.WAITING;
                    pl.scoreboardManager.updateStatus("ещё " + (pl.getGameConfig().playersNeeded() - Bukkit.getOnlinePlayers().size()));
                }
            }
            default -> {
            }
        }
    }

    public void quitLobby(Player p) {
        Bukkit.broadcastMessage(ChatColor.RED + "[-] " + p.getDisplayName() + ChatColor.WHITE + " покинул игру");
        pl.getServer().getScheduler().runTaskLater(pl, () -> {
            if (pl.getGameConfig().playersNeeded() > 0 && !started) {
                if (state == State.WAITING) {
                    pl.scoreboardManager.updateStatus("ещё " + (pl.getGameConfig().playersNeeded() - Bukkit.getOnlinePlayers().size()));
                } else if (state == State.STARTING) {
                    if (pl.getGameConfig().playersNeeded() > Bukkit.getOnlinePlayers().size()) {
                        cancelCurrentTimer();
                        state = State.WAITING;
                        pl.scoreboardManager.updateStatus("ещё " + (pl.getGameConfig().playersNeeded() - Bukkit.getOnlinePlayers().size()));
                    }
                }
            }
        }, 1);
    }

    public void quitIngame(Player p) {
        if (p.getGameMode() == GameMode.SPECTATOR)
            return;
        Bukkit.broadcastMessage(ChatColor.RED + "[-] " + p.getDisplayName() + ChatColor.WHITE + " покинул игру");
        pl.scoreboardManager.removeScoreboard(p);
        pl.getServer().getScheduler().runTaskLater(pl, () -> {
            if (state == State.INGAME && !isAdminSoloStarted())
                checkWin();
        }, 1);
    }

    public void draw() {
        Bukkit.broadcastMessage(ChatColor.RED + "Ничья. Все вышли");
        gameEnd();
    }

    public void checkWin() {
        int teamAPlayersCount = pl.scoreboardManager.countTeamA();
        int teamBPlayersCount = pl.scoreboardManager.countTeamB();

        if (teamAPlayersCount == 0 && teamBPlayersCount == 0) {
            draw();
            return;
        }

        // Monsters win if human king is dead or all humans are dead
        if (!teamAKingAlive || teamAPlayersCount == 0) {
            teamBWin();
            gameEnd();
            return;
        }

        // Humans win if monster king is dead
        if (!teamBKingAlive || teamBPlayersCount == 0) {
            teamAWin();
            gameEnd();
            return;
        }
    }

    public int countAllPlayersInGame() {
        int players = 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getGameMode() != GameMode.SPECTATOR) {
                players++;
            }
        }
        return players;
    }

    public void teamBWin() {
        Bukkit.broadcastMessage(ChatColor.RED + "\n Победила " + teamNamesManager.getTeamBName() + "!\n ");
        Bukkit.getOnlinePlayers()
                .forEach(player -> player.sendTitle(ChatColor.RED + "Победила команда " + teamNamesManager.getTeamBName() + "!", "", 5, 60, 5));
        
        // Collect players for ELO calculation
        java.util.List<java.util.UUID> winners = pl.scoreboardManager.teamB.getPlayers().stream().map(player -> player.getUniqueId()).toList();
        java.util.List<java.util.UUID> losers = pl.scoreboardManager.teamA.getPlayers().stream().map(player -> player.getUniqueId()).toList();
        
        // Update ELO ratings after game
        if (pl.getDatabaseManager() != null && pl.isDatabaseConnected()) {
            pl.getDatabaseManager().updateEloRatingsAfterGame(winners, losers);
        }
    }

    public void teamAWin() {
        Bukkit.broadcastMessage(ChatColor.BLUE + "\n Победил " + teamNamesManager.getTeamAName() + "!\n ");
        Bukkit.getOnlinePlayers()
                .forEach(player -> player.sendTitle(ChatColor.BLUE + "Победила команда " + teamNamesManager.getTeamAName() + "!", "", 5, 60, 5));
        
        // Collect players for ELO calculation
        java.util.List<java.util.UUID> winners = pl.scoreboardManager.teamA.getPlayers().stream().map(player -> player.getUniqueId()).toList();
        java.util.List<java.util.UUID> losers = pl.scoreboardManager.teamB.getPlayers().stream().map(player -> player.getUniqueId()).toList();
        
        // Update ELO ratings after game
        if (pl.getDatabaseManager() != null && pl.isDatabaseConnected()) {
            pl.getDatabaseManager().updateEloRatingsAfterGame(winners, losers);
        }
    }

    public void startTimer(boolean isManualStarting) {
        state = State.STARTING;
        cancelCurrentTimer();
        currentTimer = new StartTimer(this, pl.getGameConfig().startTimerTime(), isManualStarting);
        currentTimer.runTaskTimer(pl, 20, 20);
        pl.scoreboardManager.updateStatus("");
    }

    public void start() {
        state = State.INGAME;
        world.getWorld().setFullTime(0);
        Bukkit.getOnlinePlayers()
                .forEach(player -> player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1, 1));
        Bukkit.broadcastMessage(" \n" + ChatColor.RED + " Игра началась!\n ");

        Set<Player> teamA = new HashSet<>();
        Set<Player> teamB = new HashSet<>();

        // Collect players who are not spectators
        List<Player> playersToBalance = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getGameMode() != GameMode.SPECTATOR) {
                playersToBalance.add(player);
            }
        }

        // Use ELO-based team balancing
        if (pl.getTeamBalancer() != null) {
            // Balance teams based on ELO ratings
            Map<String, Set<Player>> balancedTeams = pl.getTeamBalancer().balanceTeams(playersToBalance);
            teamA.addAll(balancedTeams.get("A"));
            teamB.addAll(balancedTeams.get("B"));
        } else {
            // Fallback to equal distribution if balancer is not available
            // Распределить игроков поровну на 2 команды
            for (Player player : playersToBalance) {
                if (teamA.size() < teamB.size()) {
                    teamA.add(player);
                } else {
                    teamB.add(player);
                }
            }
        }

        for (Player player : teamA) {
            pl.putPlayerToTeam(player, TeamType.A);
        }

        for (Player player : teamB) {
            pl.putPlayerToTeam(player, TeamType.B);
        }

        cancelCurrentTimer();
        currentTimer = new GameTimer(this);

        currentTimer.runTaskTimer(pl, 20, 20);
        pl.getMineManager().startRefillTasks();
        pl.capturePointManager.startCaptureTicker();
        for(DefensiveTower tower : pl.getNpcManager().getAllDefensiveTowers()) {
            tower.activateTower();
        }
    }

    public void gameEnd() {
        if (state == State.ENDING)
            return;
        cancelCurrentTimer();
        state = State.ENDING;
        currentTimer = new EndgameTimer(this);
        currentTimer.runTaskTimer(pl, 20, 20);
        for (Player onlinePlayers : Bukkit.getOnlinePlayers()) {
            try {
                if (onlinePlayers.isInsideVehicle()) {
                    onlinePlayers.leaveVehicle();
                }
            } catch (Exception ex) {
                pl.getLogger().info("Game.gameEnd: Failed player leave vehicle - " + ex.getLocalizedMessage());
            }
        }
    }

    public void sendAllToLobby() {
        new Thread(() -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                try {
                    if (p.isInsideVehicle()) {
                        p.leaveVehicle();
                    }
                } catch (Exception ex) {
                    pl.getLogger()
                            .info("Game.sendAllToLobby: Failed player leave vehicle - " + ex.getLocalizedMessage());
                }
                ByteArrayDataOutput o = ByteStreams.newDataOutput();
                o.writeUTF("Connect");
                o.writeUTF(pl.getGameConfig().lobbyServer());
                p.sendPluginMessage(pl, "BungeeCord", o.toByteArray());
                try {
                    Thread.sleep(3);
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
            }
        }).start();
        pl.getServer().getScheduler().runTaskLater(pl, () -> {
            Bukkit.getOnlinePlayers().forEach(player -> player.kickPlayer("Игра окончена"));
            Bukkit.shutdown();
        }, 100);
    }

    private void cancelCurrentTimer() {
        if (currentTimer != null && !currentTimer.isCancelled())
            currentTimer.cancel();
    }

    public MPLCastleFight getPl() {
        return pl;
    }

    public State getState() {
        return state;
    }

    public GameWorld getWorld() {
        return world;
    }

    public void setState(State state) {
        this.state = state;
    }

    public void setHumanKing(LivingEntity king) {
        this.teamAKingUUID = king.getUniqueId();
        this.teamAKingBossBar = BossBar.bossBar(
                Component.text(teamNamesManager.getTeamAKingTitle() + " " + teamNamesManager.getTeamANameGenitive(), NamedTextColor.BLUE),
                1.0f,
                BossBar.Color.BLUE,
                BossBar.Overlay.PROGRESS);
    }

    public void setMonsterKing(LivingEntity king) {
        this.teamBKingUUID = king.getUniqueId();
        this.teamBKingBossBar = BossBar.bossBar(
                Component.text(teamNamesManager.getTeamBKingTitle() + " " + teamNamesManager.getTeamBNameGenitive(), NamedTextColor.RED),
                1.0f,
                BossBar.Color.RED,
                BossBar.Overlay.PROGRESS);
    }

    public @Nullable LivingEntity getTeamAKing() {
        try {
            return (LivingEntity) getWorld().getWorld().getEntity(teamAKingUUID);
        } catch (Exception ignored) {
        }
        return null;
    }

    public @Nullable LivingEntity getTeamBKing() {
        try {
            return (LivingEntity) getWorld().getWorld().getEntity(teamBKingUUID);
        } catch (Exception ignored) {
        }
        return null;
    }

    public void setAdminStarted(boolean isAdminStarted) {
        this.started = isAdminStarted;
    }

    public void setAdminSoloStarted(boolean isAdminSoloStarted) {
        this.adminSoloStarted = isAdminSoloStarted;
    }

    public boolean isAdminSoloStarted() {
        return adminSoloStarted;
    }

    public boolean isAdminStarted() {
        return started;
    }

    public int getCurrentTime() {
        int time = -1;
        switch (state) {
            case INGAME:
                if (currentTimer instanceof GameTimer) {
                    time = ((GameTimer) currentTimer).getTimeLeft();
                }
                break;
            case STARTING:
                if (currentTimer instanceof StartTimer) {
                    time = ((StartTimer) currentTimer).getCounter();
                }
                break;
            default:
                break;
        }
        return time;
    }

    public int getTimeNow() {
        if (currentTimer instanceof GameTimer) {
            return ((GameTimer) currentTimer).timeNow();
        }
        return -1;
    }
    
    public TeamNamesManager getTeamNamesManager() {
        return teamNamesManager;
    }
}
