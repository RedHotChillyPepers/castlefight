package com.frost007.mplcastlefight.scheduling;

import com.frost007.mplcastlefight.Game;
import com.frost007.mplcastlefight.GameTimer;
import com.frost007.mplcastlefight.State;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Sound;
import org.bukkit.scheduler.BukkitRunnable;

public class StartTimer extends BukkitRunnable {
    private final Game game;
    private int counter;
    private final boolean isManualStart;

    public StartTimer(Game game, int counter, boolean isManualStart) {
        this.game = game;
        this.counter = counter;
        this.isManualStart = isManualStart;
    }

    public int getCounter() {
        return counter;
    }

    @Override
    public void run() {
        boolean isCanManualStarting = isManualStart &&
            game.getPl().getGameConfig().playersNeededForManualStart() <= Bukkit.getOnlinePlayers().size();
        boolean isCanAutoStarting = game.getPl().getGameConfig().playersNeeded() <= Bukkit.getOnlinePlayers().size();

        if(!game.isAdminStarted() && !isCanAutoStarting && !isCanManualStarting) {
            Component broadcastMessage = Component
                    .text("Игроков недостаточно для старта игры. Запуск отменён", NamedTextColor.RED);
            Bukkit.broadcast(broadcastMessage);
            cancel();
            game.setState(State.WAITING);
            game.getPl().scoreboardManager.updateStatus("ещё "+(game.getPl().getGameConfig().playersNeeded()-Bukkit.getOnlinePlayers().size()));
            return;
        }
        if(counter==0) {
            cancel();
            game.start();
            return;
        }
        if(counter<6) {
            Bukkit.getOnlinePlayers().forEach(player -> {
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 1, 1);
                player.sendTitle(ChatColor.YELLOW+""+counter, "", 0, 30, 5);
            });
        }
        game.getPl().scoreboardManager.updateStatus(GameTimer.convertSecondsToTime(counter));
        counter--;
    }
}
