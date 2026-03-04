package com.frost007.mplcastlefight;

import org.bukkit.Bukkit;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.jetbrains.annotations.Nullable;

import com.frost007.mplcastlefight.scoreboard.TeamType;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

public class GameTimer extends BukkitRunnable {
    private final Game game;
    private int timeLeft;

    public GameTimer(Game game) {
        this.game = game;
        timeLeft = game.getPl().getGameConfig().gameTime() * 60;
    }

    @Override
    public void run() {
        if (timeLeft == 0) {
            game.draw();
            return;
        }
        String status = convertSecondsToTime(timeLeft);
        game.getPl().scoreboardManager.updateStatus(status);
        checkHpBoostEnd();
        if (!game.isAdminSoloStarted())
            game.checkWin();
        showRespawnTimersIfExists();
        updateBossBars();
        timeLeft--;// 1199 1198 ...
    }

    public void updateBossBars() {
        int radius = game.getPl().getGameConfig().getBossBarRadius();
        updateBossBar(game.getTeamAKing(), game.teamAKingBossBar, radius);
        updateBossBar(game.getTeamBKing(), game.teamBKingBossBar, radius);
    }

    private void updateBossBar(@Nullable LivingEntity king, BossBar bossBar, int radius) {
        if (king == null || king.isDead()) {
            if (bossBar != null) {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    player.hideBossBar(bossBar);
                }
            }
            return;
        }

        float progress = (float) (king.getHealth() / king.getAttribute(Attribute.MAX_HEALTH).getValue());
        bossBar.progress(Math.max(0.0f, Math.min(1.0f, progress)));

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getWorld().equals(king.getWorld())
                    && player.getLocation().distance(king.getLocation()) <= radius) {
                player.showBossBar(bossBar);
            } else {
                player.hideBossBar(bossBar);
            }
        }
    }

    private void showRespawnTimersIfExists() {
        long now = System.currentTimeMillis();
        for (Player player : Bukkit.getServer().getOnlinePlayers()) {
            long endTime = game.getPl().playerRespawnTime.getOrDefault(player.getUniqueId(), -1L);
            if (endTime == -1L) continue;
            long diff = endTime - now;
            if (diff > 0) {
                long totalSeconds = diff / 1000;
                long minutes = totalSeconds / 60;
                long seconds = totalSeconds % 60;

                String time = String.format("%02d:%02d", minutes, seconds);
                player.sendActionBar(Component.text("Возрождение через: " + time, NamedTextColor.RED));
            } else {
                try {
                    game.getPl().playerRespawnTime.remove(player.getUniqueId());
                    if (game.getPl().isTeamB(player)) {
                        game.getPl().putPlayerToTeam(player, TeamType.B);
                    } else {
                        game.getPl().putPlayerToTeam(player, TeamType.A);
                    }
                } catch (Exception ex) {
                    game.getPl().getLogger().info("Game.onPlayerDeath: Failed player leave vehicle - " + ex.getLocalizedMessage());
                    ex.printStackTrace();
                }
            }
        }
    }

    public int timeNow() {
        return (game.getPl().getGameConfig().gameTime() * 60) - timeLeft;
    }

    public int getTimeLeft() {
        return timeLeft;
    }

    boolean isHpBoostEnabled = true;
    private void checkHpBoostEnd() {
        if (game.getPl().getGameConfig().disableHumanHpBoostTime() > 0) {
            if (timeNow() >= game.getPl().getGameConfig().disableHumanHpBoostTime() && isHpBoostEnabled) {
                isHpBoostEnabled = false;
                game.endHumanHpBoost();
            }
        }
    }

    public static String convertSecondsToTime(int timeInSeconds) {
        int minutes = timeInSeconds / 60;
        int secondsLeft = timeInSeconds % 60;
        return String.format("%02d:%02d", minutes, secondsLeft);
    }
}
