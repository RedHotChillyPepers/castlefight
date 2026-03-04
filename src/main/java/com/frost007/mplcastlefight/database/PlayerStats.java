package com.frost007.mplcastlefight.database;

import java.util.UUID;

public class PlayerStats {
    private UUID uuid;
    private String username;
    private int kills;
    private int deaths;
    private int wins;
    private int losses;
    private int eloRating;
    
    public PlayerStats(UUID uuid, String username, int kills, int deaths, int wins, int losses) {
        this.uuid = uuid;
        this.username = username;
        this.kills = kills;
        this.deaths = deaths;
        this.wins = wins;
        this.losses = losses;
        this.eloRating = calculateEloRating(kills, deaths, wins, losses);
    }
    
    public PlayerStats(UUID uuid, String username, int kills, int deaths, int wins, int losses, int eloRating) {
        this.uuid = uuid;
        this.username = username;
        this.kills = kills;
        this.deaths = deaths;
        this.wins = wins;
        this.losses = losses;
        this.eloRating = eloRating;
    }
    
    // Calculate ELO rating based on player statistics
    private int calculateEloRating(int kills, int deaths, int wins, int losses) {
        // Base rating is 1000
        int baseRating = 1000;
        
        // Calculate kill-death ratio factor (with death penalty to prevent farming)
        double kdr = deaths == 0 ? kills : (double) kills / deaths;
        // Cap the KDR to prevent extremely high ratings from low deaths
        kdr = Math.min(kdr, 5.0);
        
        // Calculate win-loss ratio factor
        double wlr = losses == 0 ? wins : (double) wins / losses;
        // Cap the WLR to prevent extremely high ratings from low losses
        wlr = Math.min(wlr, 5.0);
        
        // Weighted calculation:
        // - KDR contributes 30% to rating
        // - WLR contributes 40% to rating  
        // - Total games contribute 30% to rating (to reward active players)
        int totalGames = wins + losses;
        
        // Normalize factors to reasonable ranges
        double kdrFactor = (kdr - 1.0) * 100; // Each 0.1 KDR above 1.0 adds 10 points
        double wlrFactor = (wlr - 1.0) * 125; // Each 0.1 WLR above 1.0 adds 12.5 points
        double gamesFactor = Math.log(totalGames + 1) * 50; // Logarithmic growth for games played
        
        // Apply weights and calculate final rating
        int rating = (int)(baseRating + 
                          (kdrFactor * 0.3) + 
                          (wlrFactor * 0.4) + 
                          (gamesFactor * 0.3));
        
        // Ensure rating doesn't drop below 100
        return Math.max(100, rating);
    }
    
    // Getters
    public UUID getUuid() {
        return uuid;
    }
    
    public String getUsername() {
        return username;
    }
    
    public int getKills() {
        return kills;
    }
    
    public int getDeaths() {
        return deaths;
    }
    
    public int getWins() {
        return wins;
    }
    
    public int getLosses() {
        return losses;
    }
    
    public int getEloRating() {
        return eloRating;
    }
    
    // Setters
    public void setKills(int kills) {
        this.kills = kills;
        this.eloRating = calculateEloRating(kills, deaths, wins, losses);
    }
    
    public void setDeaths(int deaths) {
        this.deaths = deaths;
        this.eloRating = calculateEloRating(kills, deaths, wins, losses);
    }
    
    public void setWins(int wins) {
        this.wins = wins;
        this.eloRating = calculateEloRating(kills, deaths, wins, losses);
    }
    
    public void setLosses(int losses) {
        this.losses = losses;
        this.eloRating = calculateEloRating(kills, deaths, wins, losses);
    }
    
    public void setEloRating(int eloRating) {
        this.eloRating = eloRating;
    }
    
    // Methods to increment stats
    public void addKill() {
        this.kills++;
        this.eloRating = calculateEloRating(kills, deaths, wins, losses);
    }
    
    public void addDeath() {
        this.deaths++;
        this.eloRating = calculateEloRating(kills, deaths, wins, losses);
    }
    
    public void addWin() {
        this.wins++;
        this.eloRating = calculateEloRating(kills, deaths, wins, losses);
    }
    
    public void addLoss() {
        this.losses++;
        this.eloRating = calculateEloRating(kills, deaths, wins, losses);
    }
    
    @Override
    public String toString() {
        return String.format("PlayerStats{uuid=%s, username='%s', kills=%d, deaths=%d, wins=%d, losses=%d, eloRating=%d}",
                uuid, username, kills, deaths, wins, losses, eloRating);
    }
}