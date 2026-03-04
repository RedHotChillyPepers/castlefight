package com.frost007.mplcastlefight.economy;

import java.util.HashMap;
import java.util.Map;

import org.bukkit.entity.Player;

public class VirtualEconomy {
    private final Map<String, Integer> playerEmeralds = new HashMap<>();
    private final Map<String, Integer> playerRuby = new HashMap<>();

    public boolean hasBalance(Player player) {
        return playerEmeralds.containsKey(player.getUniqueId().toString());
    }

    public int getBalance(Player player) {
        return getEmeralds(player);
    }

    public int getEmeralds(Player player) {
        return playerEmeralds.getOrDefault(player.getUniqueId().toString(), 0);
    }

    public int getRuby(Player player) {
        return playerRuby.getOrDefault(player.getUniqueId().toString(), 0);
    }

    public void setBalance(Player player, int amount) {
        setEmeralds(player, amount);
    }

    public void setEmeralds(Player player, int amount) {
        playerEmeralds.put(player.getUniqueId().toString(), amount);
    }

    public void setRuby(Player player, int amount) {
        playerRuby.put(player.getUniqueId().toString(), amount);
    }

    public boolean addMoney(Player player, int amount) {
        return addEmeralds(player, amount);
    }

    public boolean addEmeralds(Player player, int amount) {
        if (amount < 0) return false;
        setEmeralds(player, getEmeralds(player) + amount);
        return true;
    }

    public boolean addRuby(Player player, int amount) {
        if (amount < 0) return false;
        setRuby(player, getRuby(player) + amount);
        return true;
    }

    public boolean subtractMoney(Player player, int amount) {
        return subtractEmeralds(player, amount);
    }

    public boolean subtractEmeralds(Player player, int amount) {
        if (amount < 0 || getEmeralds(player) < amount) return false;
        setEmeralds(player, getEmeralds(player) - amount);
        return true;
    }

    public boolean subtractRuby(Player player, int amount) {
        if (amount < 0 || getRuby(player) < amount) return false;
        setRuby(player, getRuby(player) - amount);
        return true;
    }
}