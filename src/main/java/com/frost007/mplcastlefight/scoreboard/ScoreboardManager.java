package com.frost007.mplcastlefight.scoreboard;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.jetbrains.annotations.Nullable;

import com.frost007.mplcastlefight.MPLCastleFight;
import com.sk89q.worldedit.util.formatting.text.format.TextColor;

public class ScoreboardManager {
    private String statusSuffix = "";
    public Team teamA;
    public Team teamB;
    private final Map<UUID, TeamType> playerTeams = new ConcurrentHashMap<>();
    public final Scoreboard mainScoreboard = Bukkit.getScoreboardManager().getMainScoreboard();
    private final MPLCastleFight plugin;
    private final ConcurrentMap<UUID, SB> playerScoreboards = new ConcurrentHashMap<>();

    public ScoreboardManager(MPLCastleFight plugin) {
        this.plugin = plugin;
        initializeTeams();
        startUpdater();
    }

    public void updateStatus(String suffix) {
        statusSuffix = suffix.isEmpty() ? suffix : "&f" + suffix;
    }

    private void initializeTeams() {
        teamA = mainScoreboard.getTeam("teamA");
        if (teamA != null)
            teamA.unregister();
        teamA = mainScoreboard.registerNewTeam("teamA");
        teamA.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.ALWAYS);
        teamA.setColor(ChatColor.BLUE);
        teamA.setPrefix(ChatColor.BLUE + "");

        teamB = mainScoreboard.getTeam("teamB");
        if (teamB != null)
            teamB.unregister();
        teamB = mainScoreboard.registerNewTeam("teamB");
        teamB.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.ALWAYS);
        teamB.setColor(ChatColor.RED);
        teamB.setPrefix(ChatColor.RED + "");
    }

    public void assignPlayerToTeam(Player target, TeamType teamType) {
        String playerName = target.getName();
        UUID uuid = target.getUniqueId();

        // 1. Обновляем mainScoreboard (для таба и совместимости)
        teamA.removeEntry(playerName);
        teamB.removeEntry(playerName);

        if (teamType == TeamType.A) {
            teamA.addEntry(playerName);
            target.setDisplayName(teamA.getColor() + target.getName());
            target.setPlayerListName(target.getDisplayName());
        } else if (teamType == TeamType.B) {
            teamB.addEntry(playerName);
            target.setDisplayName(teamB.getColor() + target.getName());
            target.setPlayerListName(target.getDisplayName());
        }

        // 2. Сохраняем состояние
        if (teamType == TeamType.NONE) {
            playerTeams.remove(uuid);
            target.setDisplayName(TextColor.WHITE + target.getName());
            target.setPlayerListName(target.getDisplayName());
        } else {
            playerTeams.put(uuid, teamType);
        }

        // 3. Синхронизируем со ВСЕМИ онлайн-игроками
        syncPlayerToAllScoreboards(target, teamType);
    }

    private void syncPlayerToAllScoreboards(Player target, TeamType teamType) {
        String playerName = target.getName();

        for (Player viewer : Bukkit.getOnlinePlayers()) {
            Scoreboard board = viewer.getScoreboard();

            // Получаем или создаём команды в скорборде наблюдателя
            Team humanTeam = getOrCreateTeam(board, "teamA", ChatColor.BLUE);
            Team monsterTeam = getOrCreateTeam(board, "teamB", ChatColor.RED);

            // Убираем из обеих
            humanTeam.removeEntry(playerName);
            monsterTeam.removeEntry(playerName);

            // Добавляем в нужную
            if (teamType == TeamType.A) {
                humanTeam.addEntry(playerName);
            } else if (teamType == TeamType.B) {
                monsterTeam.addEntry(playerName);
            }
        }
    }

    private Team getOrCreateTeam(Scoreboard board, String name, ChatColor color) {
        Team team = board.getTeam(name);
        if (team == null) {
            team = board.registerNewTeam(name);
            team.setColor(color);
            team.setPrefix(color + "");
            team.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.ALWAYS);
        }
        return team;
    }

    public void setScoreboardForPlayer(Player player) {
        SB scoreboard = new SB(getScoreboardTitle(), "lobby", 5);
        player.setScoreboard(scoreboard.getBoard());
        playerScoreboards.put(player.getUniqueId(), scoreboard);

        // 🔥 Синхронизируем ВСЕХ текущих игроков в его скорборд
        syncAllPlayersToViewer(player);
    }

    private void syncAllPlayersToViewer(Player viewer) {
        Scoreboard board = viewer.getScoreboard();

        // Убедимся, что команды существуют
        Team humanTeam = getOrCreateTeam(board, "teamA", ChatColor.BLUE);
        Team monsterTeam = getOrCreateTeam(board, "teamB", ChatColor.RED);

        // Очистим старые записи (на всякий случай)
        humanTeam.getEntries().forEach(humanTeam::removeEntry);
        monsterTeam.getEntries().forEach(monsterTeam::removeEntry);

        // Добавим всех онлайн-игроков
        for (Player other : Bukkit.getOnlinePlayers()) {
            if (other.equals(viewer)) continue; // себя обработаем отдельно или вместе — не важно

            TeamType type = playerTeams.getOrDefault(other.getUniqueId(), TeamType.NONE);
            String name = other.getName();

            if (type == TeamType.A) {
                humanTeam.addEntry(name);
            } else if (type == TeamType.B) {
                monsterTeam.addEntry(name);
            }
            // если NONE — не добавляем никуда → белый ник
        }

        // Также добавим самого viewer'а, если он в команде
        TeamType selfType = playerTeams.getOrDefault(viewer.getUniqueId(), TeamType.NONE);
        String selfName = viewer.getName();
        if (selfType == TeamType.A) {
            humanTeam.addEntry(selfName);
        } else if (selfType == TeamType.B) {
            monsterTeam.addEntry(selfName);
        }
    }

    // 🔁 Обновление одного скорборда (команды + строки)
    private void updateSingleScoreboard(Player player, SB scoreboard) {
        switch (plugin.getGame().getState()) {
            case WAITING:
            case LOADING_WORLD:
            case STARTING: {
                setScoreboardLines(plugin.getLobbyScoreboardConfig(), scoreboard, player);
                break;
            }
            case INGAME:
            case ENDING:
                setScoreboardLines(plugin.getIngameScoreboardConfig(), scoreboard, player);
                break;
            default:
                break;
        }
        // 1. Обновляем команды
//        syncTeamsToBoard(scoreboard.getBoard());
    }

    public void setScoreboardLines(List<String> lines, SB scoreboard, Player player) {
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            scoreboard.dynamicLine("line" + i, setPlaceholders(line, player), "");
            player.setScoreboard(scoreboard.getBoard());
        }
    }

    private String setPlaceholders(String s, Player player) {
        HashMap<String, String> map = new HashMap<>();
        map.put("state", plugin.getGame().getState().scoreboardDisplayName() + (statusSuffix.isEmpty() ? statusSuffix : " " + statusSuffix));
        map.put("players", String.valueOf(Bukkit.getOnlinePlayers().size()));
        map.put("border_top_y", String.valueOf((int) plugin.getGame().getWorld().getBorderTopY()));
        map.put("border_bottom_y", String.valueOf((int) plugin.getGame().getWorld().getBorderBottomY()));
        map.put("world_border_radius", String.valueOf((int) (plugin.getGame().getWorld().getWorld().getWorldBorder().getSize() / 2)));
        map.put("teamA_king_name", plugin.getGame().getTeamNamesManager().getTeamAKingTitle());
        map.put("teamB_king_name", plugin.getGame().getTeamNamesManager().getTeamBKingTitle());
        map.put("teamA_king_hp", getHealthBar(plugin.getGame().getTeamAKing()));
        map.put("teamB_king_hp", getHealthBar(plugin.getGame().getTeamBKing()));
        map.put("emeralds", plugin.economy.getEmeralds(player) + " изумрудов");
        map.put("ruby", plugin.economy.getRuby(player) + " рубинов");
        map.put("capture_points_timer", plugin.getGame().getWorld().getCapturePointManager().getCapturePointsTimerInfo());
        if (plugin.playerRespawnTime.containsKey(player.getUniqueId())) {
            map.put("respawn_time", "Возрождение через: " + plugin.playerRespawnTimeFormatted(player));
        } else {
            map.put("respawn_time", "");
        }
        for (String key : map.keySet()) {
            String value = map.get(key);
            s = s.replace("%" + key + "%", value);
        }
        return s;
    }

    private String getHealthBar(@Nullable LivingEntity entity) {
        if (entity == null || entity.isDead()) {
            return ChatColor.RED + "Мёртв";
        }
        double health = entity.getHealth();
        double maxHealth = entity.getAttribute(Attribute.MAX_HEALTH).getValue();
        double percent = health / maxHealth;

        int totalBars = 6;
        int filledBars = (int) (percent * totalBars);

        StringBuilder bar = new StringBuilder();
        if (percent > 0.5) {
            bar.append(ChatColor.GREEN);
        } else if (percent > 0.2) {
            bar.append(ChatColor.YELLOW);
        } else {
            bar.append(ChatColor.RED);
        }

        bar.append("|".repeat(Math.max(0, filledBars)));
        bar.append(ChatColor.GRAY);
        bar.append("|".repeat(Math.max(0, totalBars - filledBars)));

        return bar.toString();
    }

    public int countTeamA() {
        int teamAPlayers = 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (playerTeams.getOrDefault(player.getUniqueId(), TeamType.NONE) == TeamType.A) {
                teamAPlayers++;
            }
        }
        return teamAPlayers;
    }

    public int countTeamB() {
        int teamBPlayers = 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (playerTeams.getOrDefault(player.getUniqueId(), TeamType.NONE) == TeamType.B) {
                teamBPlayers++;
            }
        }
        return teamBPlayers;
    }

    public int countSpectators() {
        int teamSpectatorPlayers = 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (playerTeams.getOrDefault(player.getUniqueId(), TeamType.NONE) == TeamType.NONE) {
                teamSpectatorPlayers++;
            }
        }
        return teamSpectatorPlayers;
    }

    // 🔄 Обновление всех скорбордов
    public void updateAllScoreboards() {
        for (Map.Entry<UUID, SB> entry : playerScoreboards.entrySet()) {
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player == null || !player.isOnline()) continue;

            updateSingleScoreboard(player, entry.getValue());
        }
    }

    // 🕒 Запуск обновления каждую секунду
    private void startUpdater() {
        new BukkitRunnable() {
            @Override
            public void run() {
                updateAllScoreboards();
            }
        }.runTaskTimer(plugin, 0L, 5L); // 1 секунда = 20 тиков
    }

    // Вызывать при выходе игрока
    public void removeScoreboard(Player player) {
        playerScoreboards.remove(player.getUniqueId());
    }

    private String getScoreboardTitle() {
        String scoreboardTitle = "Поле general.scoreboard-title в файле strings.yml не найдено!";
        if (plugin.getStrings().contains("general.scoreboard-title")) {
            scoreboardTitle = plugin.getStrings().getString("general.scoreboard-title", "&cБитва &fЗамков");
        }
        return scoreboardTitle;
    }

    public void onPluginDisable() {
        if (teamA != null && mainScoreboard.getTeam("teamA") != null) {
            teamA.unregister();
        }
        if (teamB != null && mainScoreboard.getTeam("teamB") != null) {
            teamB.unregister();
        }
    }
}