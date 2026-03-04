package com.frost007.mplcastlefight.scoreboard;

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import net.kyori.adventure.text.Component;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.jspecify.annotations.NonNull;

public class SB {

    private final Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();
    private final Objective objective;

    private byte c;
    private byte space = 1;
    private int last_entry = 0;

    public SB(String title, String objective, int maxValue) {
        this.objective = board.registerNewObjective(objective, "dummy", (title.replace("&", "§")));
        this.objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        this.objective.numberFormat(NumberFormat.blank());
        if (maxValue != -1) load(maxValue);
    }

    public void load(int maxValue) {
        c = (byte) (maxValue - 1);
    }

    public void addLine(String line) {
        if (line.isEmpty()) {
            addBlank();
            return;
        }
        objective.getScore(line.replace("&", "§")).setScore(c);
        c--;
    }

    public void addDynamicLine(String team, Component prefix, Component suffix) {
        String entry = getNextEntry()+"";
        if (board.getTeam(team) != null) {
            board.getTeam(team).unregister();
        }
        Team t = board.registerNewTeam(team);
        t.addEntry(entry);
        t.prefix(prefix);
        t.suffix(suffix);
        objective.getScore(entry).setScore(c);
        c--;
    }
    public void addDynamicLine(String team, String prefix, String suffix) {
        Team t = board.getTeam(team);
        if (t == null) {
            String entry = getNextEntry()+"";
            t = board.registerNewTeam(team);
            t.addEntry(entry);
            objective.getScore(entry).setScore(c);
            c--;
        }
        t.setPrefix((prefix.replace("&", "§")));
        t.setSuffix((suffix.replace("&", "§")));
    }

    public void setLine(String line) {
        objective.getScore(line.replace("&", "§")).setScore(c);
    }

    public void setDynamicLine(String team, String suffix) {
        board.getTeam(team).setSuffix((suffix.replace("&", "§")));
    }
    public void setDynamicLine(String team, Component suffix) {
        board.getTeam(team).suffix(suffix);
    }
    public void setDynamicLine(String team, String prefix, String suffix) {
        board.getTeam(team).setSuffix((suffix.replace("&", "§")));
        board.getTeam(team).setPrefix((prefix.replace("&", "§")));
    }    public void setDynamicLine(String team, Component prefix, Component suffix) {
        board.getTeam(team).suffix(suffix);
        board.getTeam(team).prefix(prefix);
    }

    public void addBlank() {
        objective.getScore((" " + " ".repeat(Math.max(0, 20 - space))).replace("&", "§")).setScore(c);
        c--;
        space++;
    }

    public SB sidebar(@NonNull String title) {
        objective.setDisplayName(title.replace("&", "§"));
        return this;
    }

    public SB blankLine() {
        addBlank();
        return this;
    }

    public SB dynamicLine(@NonNull String team, @NonNull Component prefix, @NonNull Component suffix) {
        addDynamicLine(team, prefix, suffix);
        return this;
    }

    public SB dynamicLine(@NonNull String team, @NonNull String prefix, @NonNull String suffix) {
        addDynamicLine(team, prefix, suffix);
        return this;
    }

    public SB line(@NonNull String line) {
        addLine(line);
        return this;
    }

    private ChatColor getNextEntry(){
        ChatColor next;
        if (last_entry < ChatColor.values().length) {
            next = ChatColor.values()[last_entry];
        } else {
            next = ChatColor.values()[ChatColor.values().length - 1];
        }
        last_entry++;
        return next;
    }

    public Scoreboard getBoard() {
        return board;
    }
}