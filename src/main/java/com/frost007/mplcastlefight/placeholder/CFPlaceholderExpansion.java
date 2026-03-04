package com.frost007.mplcastlefight.placeholder;

import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.frost007.mplcastlefight.MPLCastleFight;
import com.frost007.mplcastlefight.scoreboard.ScoreboardManager;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;

public class CFPlaceholderExpansion extends PlaceholderExpansion {

    private final MPLCastleFight plugin;

    public CFPlaceholderExpansion(MPLCastleFight plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "cf";
    }

    @Override
    public @NotNull String getAuthor() {
        return plugin.getDescription().getAuthors().toString();
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer player, @NotNull String identifier) {
        ScoreboardManager scoreboardManager = plugin.getScoreboardManager();

        switch (identifier.toLowerCase()) {
            case "team_a_count", "teama_count", "team_a_size", "teama_size", "teama" -> {
                return String.valueOf(scoreboardManager.countTeamA());
            }
            case "team_b_count", "teamb_count", "team_b_size", "teamb_size", "teamb" -> {
                return String.valueOf(scoreboardManager.countTeamB());
            }
            case "cf_teama_count" -> {
                return String.valueOf(scoreboardManager.countTeamA());
            }
            case "cf_teamb_count" -> {
                return String.valueOf(scoreboardManager.countTeamB());
            }
            case "cf_team_a_name" -> {
                return plugin.getGame().getTeamNamesManager().getTeamAName();
            }
            case "cf_team_b_name" -> {
                return plugin.getGame().getTeamNamesManager().getTeamBName();
            }
            case "tab_teams_title" -> {
                if (!plugin.getGame().getState().isIngame()) {
                    return "";
                }
                String teamAName = plugin.getGame().getTeamNamesManager().getTeamAName();
                String teamBName = plugin.getGame().getTeamNamesManager().getTeamBName();
                int teamACount = scoreboardManager.countTeamA();
                int teamBCount = scoreboardManager.countTeamB();
                return "<blue>" + teamAName + ": " + teamACount + " <white>| <red>" + teamBName + ": " + teamBCount;
            }
            case "game_state" -> {
                if (plugin.getGame().getState().isIngame()) {
                    return "ingame";
                } else {
                    return "lobby";
                }
            }
            case "team_a_title" -> {
                String teamAName = plugin.getGame().getTeamNamesManager().getTeamAName();
                int teamACount = scoreboardManager.countTeamA();
                return "<blue>" + teamAName + ": " + teamACount;
            }
            case "team_b_title" -> {
                String teamBName = plugin.getGame().getTeamNamesManager().getTeamBName();
                int teamBCount = scoreboardManager.countTeamB();
                return "<red>" + teamBName + ": " + teamBCount;
            }
            case "team_spectator_title" -> {
                String teamSpectatorName = "Наблюдатели";
                int teamSpectatorCount = scoreboardManager.countSpectators();
                return "<white>" + teamSpectatorName + ": " + teamSpectatorCount;
            }
            case "player_team" -> {
                if (plugin.isTeamA(player)) {
                    return "teamA";
                }
                if (plugin.isTeamB(player)) {
                    return "teamB";
                }
                return "spectator";
            }
            default -> {
                return null;
            }
        }
    }
}