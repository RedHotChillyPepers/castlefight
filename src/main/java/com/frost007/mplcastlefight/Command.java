package com.frost007.mplcastlefight;

import java.util.List;

import com.frost007.mplcastlefight.scoreboard.TeamType;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

public class Command implements CommandExecutor, TabCompleter {
    private final MPLCastleFight pl;

    public Command(MPLCastleFight pl) {
        this.pl = pl;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, org.bukkit.command.@NotNull Command command,
            @NotNull String label, @NotNull String[] args) {
        boolean admin = sender.hasPermission("cf.admin") || sender.isOp();
        if (!admin) {
            sender.sendMessage(ChatColor.RED + "У вас нет прав на использование этой команды");
            return false;
        }
        if (args.length == 0) {
            sender.sendMessage(" ");
            sender.sendMessage(
                    ChatColor.RED + " MPLCastleFight " + ChatColor.WHITE + "by Fr0st007_");
            sender.sendMessage(" ");
            sender.sendMessage("/cf start " + ChatColor.GRAY + "- принудительный запуск игры ");
            sender.sendMessage(
                    "/cf setmin <number> " + ChatColor.GRAY + "- установить минимум игроков для запуска игры ");
            sender.sendMessage(" ");
            sender.sendMessage("/cf makeA <игрок>" + ChatColor.GRAY + " - поместить игрока в команду А");
            sender.sendMessage("/cf makeB <игрок> <монстер>" + ChatColor.GRAY + " - поместить игрока в команду B");
            sender.sendMessage("/cf npc create <id>" + ChatColor.GRAY + " - создать NPC");
            sender.sendMessage("/cf tp <humans | monsters>" + ChatColor.GRAY + " - телепортация на базу");
            sender.sendMessage("/cf balance add <игрок> <сумма>" + ChatColor.GRAY + " - добавить изумруды");
            sender.sendMessage("/cf balance remove <игрок> <сумма>" + ChatColor.GRAY + " - убрать изумруды");
            sender.sendMessage("/cf ruby add <игрок> <сумма>" + ChatColor.GRAY + " - добавить рубинов");
            sender.sendMessage("/cf ruby remove <игрок> <сумма>" + ChatColor.GRAY + " - убрать рубинов");
            sender.sendMessage("/cf elo <игрок>" + ChatColor.GRAY + " - посмотреть ELO рейтинг игрока");
            sender.sendMessage("/cf elo-list <страница> <размер>" + ChatColor.GRAY + " - список игроков по ELO рейтингу");
            sender.sendMessage(" ");
            return true;
        }

        switch (args[0]) {
            case "balance" -> {
                if (args.length < 3) {
                    sender.sendMessage(
                            ChatColor.YELLOW + "/cf balance add <игрок> <сумма> " + ChatColor.GRAY + "- добавить изумруды");
                    sender.sendMessage(
                            ChatColor.YELLOW + "/cf balance remove <игрок> <сумма> " + ChatColor.GRAY + "- убрать изумруды");
                    return false;
                }
                if (args[1].equals("add")) {
                    Player player = Bukkit.getPlayer(args[2]);
                    pl.economy.addEmeralds(player, Integer.parseInt(args[3]));
                } else if (args[1].equals("remove")) {
                    Player player = Bukkit.getPlayer(args[2]);
                    pl.economy.subtractEmeralds(player, Integer.parseInt(args[3]));
                } else {
                    sender.sendMessage(ChatColor.RED + "Неверная команда");
                }
                return true;
            }
            case "ruby" -> {
                if (args.length < 3) {
                    sender.sendMessage(
                            ChatColor.YELLOW + "/cf scrap add <игрок> <сумма> " + ChatColor.GRAY + "- добавить рубинов");
                    sender.sendMessage(
                            ChatColor.YELLOW + "/cf scrap remove <игрок> <сумма> " + ChatColor.GRAY + "- убрать рубинов");
                    return false;
                }
                if (args[1].equals("add")) {
                    Player player = Bukkit.getPlayer(args[2]);
                    pl.economy.addRuby(player, Integer.parseInt(args[3]));
                } else if (args[1].equals("remove")) {
                    Player player = Bukkit.getPlayer(args[2]);
                    pl.economy.subtractRuby(player, Integer.parseInt(args[3]));
                } else {
                    sender.sendMessage(ChatColor.RED + "Неверная команда");
                }
                return true;
            }
            case "start" -> {
                startImmediatly(sender, true);
                return true;
            }
            case "setmin" -> {
                if (args.length != 2) {
                    sender.sendMessage(ChatColor.YELLOW + "/cf setmin <number>");
                    return true;
                }
                int min;
                try {
                    min = Integer.parseInt(args[1]);
                } catch (NumberFormatException e) {
                    sender.sendMessage(ChatColor.RED + "Нужно ввести число");
                    return true;
                }
                pl.getGameConfig().playersNeeded(min);
                pl.getGame().playersNeededChanged();
                sender.sendMessage(ChatColor.GREEN + "Установлено минимальное количество игроков: " + min);
                return true;
            }
            case "makeB" -> {
                if (args.length < 2) {
                    sender.sendMessage(ChatColor.YELLOW + "/cf makeB <игрок>");
                    return true;
                }
                Player p = Bukkit.getPlayer(args[1]);
                if (p == null) {
                    sender.sendMessage(ChatColor.RED + "Игрок с ником " + args[1] + " не найден");
                    return true;
                }

                pl.putPlayerToTeam(p, TeamType.B);
                return true;
            }
            case "makeA" -> {
                if (args.length != 2) {
                    sender.sendMessage(ChatColor.YELLOW + "/cf makeA <игрок>");
                    return true;
                }
                Player p = Bukkit.getPlayer(args[1]);
                if (p == null) {
                    sender.sendMessage(ChatColor.RED + "Игрок с ником " + args[1] + " не найден");
                    return true;
                }
                pl.putPlayerToTeam(p, TeamType.A);
                sender.sendMessage(ChatColor.GREEN + "Игрок " + args[1] + " сделан человеком");
                return true;
            }
            case "npc" -> {
                if (args.length < 3 || !args[1].equalsIgnoreCase("create")) {
                    sender.sendMessage(ChatColor.YELLOW + "/cf npc create <id>");
                    return true;
                }
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(ChatColor.RED + "Only players can use this command.");
                    return true;
                }
                String id = args[2];
                pl.getNpcManager().spawnNpc(id, player.getLocation(), true);
                sender.sendMessage(ChatColor.GREEN + "NPC spawned.");
            }
            case "tp" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(ChatColor.RED + "Only players can use this command.");
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage(ChatColor.YELLOW + "/cf tp <humans | monsters>");
                    return true;
                }
                if (pl.getGame().getWorld() == null || !pl.getGame().getWorld().isLoaded()) {
                    sender.sendMessage(ChatColor.RED + "Мир еще не загружен!");
                    return true;
                }

                org.bukkit.Location targetLoc = null;
                if (args[1].equalsIgnoreCase("teamA")) {
                    targetLoc = pl.getGame().getWorld().getTeamASpawn();
                } else if (args[1].equalsIgnoreCase("teamB")) {
                    targetLoc = pl.getGame().getWorld().getTeamBSpawn();
                }

                if (targetLoc == null) {
                    sender.sendMessage(ChatColor.RED + "Точка спавна еще не установлена!");
                    return true;
                }

                player.teleport(targetLoc);
                sender.sendMessage(ChatColor.GREEN + "Телепортировано!");
                return true;
            }
            case "elo" -> {
                if (args.length < 2) {
                    sender.sendMessage(ChatColor.YELLOW + "/cf elo <игрок>");
                    return true;
                }
                
                String playerName = args[1];
                org.bukkit.OfflinePlayer targetPlayer = Bukkit.getOfflinePlayerIfCached(playerName);
                if (targetPlayer == null) {
                    targetPlayer = Bukkit.getOfflinePlayer(playerName);
                }
                
                if (targetPlayer == null || targetPlayer.getUniqueId() == null) {
                    sender.sendMessage(ChatColor.RED + "Игрок с ником " + playerName + " не найден");
                    return true;
                }
                
                com.frost007.mplcastlefight.database.PlayerStats stats = pl.getDatabaseManager().getPlayerStats(targetPlayer.getUniqueId(), playerName);
                sender.sendMessage(ChatColor.AQUA + "Статистика игрока " + ChatColor.WHITE + playerName + ChatColor.AQUA + ":");
                sender.sendMessage(ChatColor.GOLD + "ELO рейтинг: " + ChatColor.WHITE + stats.getEloRating());
                sender.sendMessage(ChatColor.GREEN + "Победы: " + ChatColor.WHITE + stats.getWins() +
                                  ChatColor.GRAY + " | " + ChatColor.RED + "Поражения: " + ChatColor.WHITE + stats.getLosses());
                sender.sendMessage(ChatColor.BLUE + "Убийства: " + ChatColor.WHITE + stats.getKills() +
                                  ChatColor.GRAY + " | " + ChatColor.DARK_RED + "Смерти: " + ChatColor.WHITE + stats.getDeaths());
                return true;
            }
            case "elo-list" -> {
                int page = 1;
                int pageSize = 10; // Default page size
                
                if (args.length >= 2) {
                    try {
                        page = Integer.parseInt(args[1]);
                        if (page < 1) page = 1;
                    } catch (NumberFormatException e) {
                        sender.sendMessage(ChatColor.RED + "Неверный номер страницы: " + args[1]);
                        return true;
                    }
                }
                
                if (args.length >= 3) {
                    try {
                        int requestedPageSize = Integer.parseInt(args[2]);
                        if (requestedPageSize >= 1 && requestedPageSize <= 50) { // Max 50 per page
                            pageSize = requestedPageSize;
                        } else {
                            sender.sendMessage(ChatColor.YELLOW + "Размер страницы должен быть от 1 до 50. Используется значение по умолчанию: 10");
                        }
                    } catch (NumberFormatException e) {
                        sender.sendMessage(ChatColor.RED + "Неверный размер страницы: " + args[2]);
                        return true;
                    }
                }
                
                java.util.List<com.frost007.mplcastlefight.database.PlayerStats> players =
                    pl.getDatabaseManager().getPlayersByEloPaginated(page, pageSize);
                int totalCount = pl.getDatabaseManager().getTotalPlayerCount();
                int totalPages = (int) Math.ceil((double) totalCount / pageSize);
                
                sender.sendMessage(ChatColor.AQUA + "=== Топ игроков по ELO (Страница " + page + "/" + totalPages + ") ===");
                
                if (players.isEmpty()) {
                    sender.sendMessage(ChatColor.YELLOW + "Нет игроков для отображения на этой странице.");
                } else {
                    for (int i = 0; i < players.size(); i++) {
                        com.frost007.mplcastlefight.database.PlayerStats stats = players.get(i);
                        int rank = (page - 1) * pageSize + i + 1;
                        sender.sendMessage(ChatColor.GOLD + String.format("%2d. %s%s %s- %d ELO",
                                rank,
                                ChatColor.WHITE,
                                stats.getUsername(),
                                ChatColor.GRAY,
                                stats.getEloRating()));
                    }
                }
                
                sender.sendMessage(ChatColor.AQUA + "Всего игроков: " + totalCount + " | Страниц: " + totalPages);
                return true;
            }
        }
        return false;
    }

    private void startImmediatly(@NotNull CommandSender sender, boolean isAdminStarted) {
        switch (pl.getGame().getState()) {
            case LOADING_WORLD -> sender.sendMessage(ChatColor.RED + "Мир еще не прогружен!");
            case WAITING -> {
                if (isAdminStarted) {
                    sender.sendMessage(ChatColor.GREEN + "Запуск игры!");
                    pl.getGame().setAdminStarted(true);
                    if (Bukkit.getOnlinePlayers().size() == 1) {
                        pl.getGame().setAdminSoloStarted(true);
                    }
                    pl.getGame().startTimer(true);
                } else {
                    int onlinePlayers = Bukkit.getOnlinePlayers().size();
                    int playersNeededForManualStart = pl.getGame()
                            .getPl().getGameConfig().playersNeededForManualStart();
                    if (playersNeededForManualStart > onlinePlayers) {
                        Component message = Component
                                .text("Необходимо еще " + (playersNeededForManualStart - onlinePlayers)
                                        + " игроков, чтобы запустить игру", NamedTextColor.RED);
                        sender.sendMessage(message);
                    } else {
                        sender.sendMessage(ChatColor.GREEN + "Запуск игры!");
                        pl.getGame().startTimer(true);
                    }
                }
            }
            case STARTING -> sender.sendMessage(ChatColor.RED + "Таймер уже запущен!");
            case INGAME, ENDING -> sender.sendMessage(ChatColor.RED + "Игра уже идёт!");
        }
    }

    private final List<String> args = List.of("start", "setmin", "makeA", "makeB", "npc", "tp", "balance", "scrap", "elo", "elo-list");

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender,
            org.bukkit.command.@NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 2 && (args[0].equals("makeB") || args[0].equals("makeA"))) {
            // Таб-комплит для имени игрока
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(args[1].toLowerCase()))
                    .toList();
        }
        if (args.length == 2 && (args[0].equals("balance") || args[0].equals("scrap"))) {
            return List.of("add", "remove");
        }
        if (args.length == 3 && (args[0].equals("balance") || args[0].equals("scrap"))) {
            // Таб-комплит для имени игрока
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(args[2].toLowerCase()))
                    .toList();
        }
        if (args.length == 2 && args[0].equals("npc")) {
            return List.of("create");
        }
        if (args.length == 2 && args[0].equals("tp")) {
            return List.of("teamA", "teamB");
        }
        if (args.length == 2 && args[0].equals("elo")) {
            // Таб-комплит для имени игрока
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(args[1].toLowerCase()))
                    .toList();
        }
        if (args.length == 2 && args[0].equals("elo-list")) {
            // Предложить начать ввод номера страницы
            return List.of("1", "2", "3", "4", "5");
        }
        if (args.length > 1)
            return null;
        return this.args.stream().filter(s -> s.toLowerCase().startsWith(args[0].toLowerCase())).toList();
    }
}
