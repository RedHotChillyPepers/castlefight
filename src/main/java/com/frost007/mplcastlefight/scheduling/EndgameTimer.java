package com.frost007.mplcastlefight.scheduling;

import com.frost007.mplcastlefight.Game;
import com.frost007.mplcastlefight.GameTimer;
import org.bukkit.scheduler.BukkitRunnable;

public class EndgameTimer extends BukkitRunnable {
    private final Game game;
    private int counter = 15;

    public EndgameTimer(Game game) {
        this.game = game;
    }

    @Override
    public void run() {
        if(counter==0) {
            game.sendAllToLobby();
            cancel();
            return;
        }
        game.getPl().scoreboardManager.updateStatus(GameTimer.convertSecondsToTime(counter));
        counter--;
    }
}
