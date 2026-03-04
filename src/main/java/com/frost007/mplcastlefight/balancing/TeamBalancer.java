package com.frost007.mplcastlefight.balancing;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.bukkit.entity.Player;

import com.frost007.mplcastlefight.database.DatabaseManager;
import com.frost007.mplcastlefight.database.PlayerStats;

/**
 * Class responsible for balancing teams based on ELO ratings
 */
public class TeamBalancer {
    
    private DatabaseManager databaseManager;
    
    public TeamBalancer(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }
    
    /**
     * Gets player statistics from the database
     *
     * @param player The player to get stats for
     * @return PlayerStats object or null if not found
     */
    private PlayerStats getPlayerStats(Player player) {
        try {
            if (databaseManager != null) {
                return databaseManager.getPlayerStats(player.getUniqueId(), player.getName());
            }
        } catch (Exception e) {
            // Return default stats if database query fails
            return new PlayerStats(player.getUniqueId(), player.getName(), 0, 0, 0, 0, 1000);
        }
        
        // Return default stats if database manager is null
        return new PlayerStats(player.getUniqueId(), player.getName(), 0, 0, 0, 0, 1000);
    }
    
    /**
     * Balances players into two teams based on their ELO ratings
     * Uses a greedy algorithm to minimize the rating difference between teams
     * 
     * @param players List of players to balance
     * @return Map containing two teams with balanced ratings
     */
    public Map<String, Set<Player>> balanceTeams(List<Player> players) {
        if (players == null || players.isEmpty()) {
            return createEmptyTeams();
        }
        
        // Get player ratings
        List<PlayerRating> playerRatings = new ArrayList<>();
        for (Player player : players) {
            // Try to get player stats from database, default to 1000 if not found
            PlayerStats stats = getPlayerStats(player);
            int rating = stats != null ? stats.getEloRating() : 1000;
            playerRatings.add(new PlayerRating(player, rating));
        }
        
        // Sort players by rating in descending order
        playerRatings.sort((a, b) -> Integer.compare(b.rating, a.rating));
        
        // Initialize teams
        Set<Player> teamA = new HashSet<>();
        Set<Player> teamB = new HashSet<>();
        int teamARating = 0;
        int teamBRating = 0;
        
        // Assign players using greedy approach - assign each player to the team with lower total rating
        for (PlayerRating playerRating : playerRatings) {
            if (teamARating <= teamBRating) {
                teamA.add(playerRating.player);
                teamARating += playerRating.rating;
            } else {
                teamB.add(playerRating.player);
                teamBRating += playerRating.rating;
            }
        }
        
        // Return the balanced teams
        Map<String, Set<Player>> teams = new HashMap<>();
        teams.put("A", teamA);
        teams.put("B", teamB);
        
        return teams;
    }
    
    /**
     * Alternative balancing method using a round-robin approach
     * Assigns highest rated players alternately to teams
     * 
     * @param players List of players to balance
     * @return Map containing two teams with balanced ratings
     */
    public Map<String, Set<Player>> balanceTeamsRoundRobin(List<Player> players) {
        if (players == null || players.isEmpty()) {
            return createEmptyTeams();
        }
        
        // Get player ratings
        List<PlayerRating> playerRatings = new ArrayList<>();
        for (Player player : players) {
            PlayerStats stats = getPlayerStats(player);
            int rating = stats != null ? stats.getEloRating() : 1000;
            playerRatings.add(new PlayerRating(player, rating));
        }
        
        // Sort players by rating in descending order
        playerRatings.sort((a, b) -> Integer.compare(b.rating, a.rating));
        
        // Initialize teams
        Set<Player> teamA = new HashSet<>();
        Set<Player> teamB = new HashSet<>();
        
        // Alternate assignment - higher rated players alternate teams
        for (int i = 0; i < playerRatings.size(); i++) {
            if (i % 2 == 0) {
                teamA.add(playerRatings.get(i).player);
            } else {
                teamB.add(playerRatings.get(i).player);
            }
        }
        
        // Return the balanced teams
        Map<String, Set<Player>> teams = new HashMap<>();
        teams.put("A", teamA);
        teams.put("B", teamB);
        
        return teams;
    }
    
    /**
     * Calculates the rating difference between two teams
     * 
     * @param teamA Players in team A
     * @param teamB Players in team B
     * @return Absolute difference in total team ratings
     */
    public int calculateRatingDifference(Set<Player> teamA, Set<Player> teamB) {
        int ratingA = 0;
        int ratingB = 0;
        
        for (Player player : teamA) {
            PlayerStats stats = getPlayerStats(player);
            ratingA += stats != null ? stats.getEloRating() : 1000;
        }
        
        for (Player player : teamB) {
            PlayerStats stats = getPlayerStats(player);
            ratingB += stats != null ? stats.getEloRating() : 1000;
        }
        
        return Math.abs(ratingA - ratingB);
    }
    
    /**
     * Gets average rating of a team
     * 
     * @param team Players in the team
     * @return Average rating of the team
     */
    public double getAverageRating(Set<Player> team) {
        if (team.isEmpty()) {
            return 1000.0; // Default rating
        }
        
        int totalRating = 0;
        for (Player player : team) {
            PlayerStats stats = getPlayerStats(player);
            totalRating += stats != null ? stats.getEloRating() : 1000;
        }
        
        return (double) totalRating / team.size();
    }
    
    
    /**
     * Creates empty teams map
     * 
     * @return Map with empty team sets
     */
    private Map<String, Set<Player>> createEmptyTeams() {
        Map<String, Set<Player>> teams = new HashMap<>();
        teams.put("A", new HashSet<>());
        teams.put("B", new HashSet<>());
        return teams;
    }
    
    /**
     * Private class to hold player-rating pairs
     */
    private static class PlayerRating {
        Player player;
        int rating;
        
        PlayerRating(Player player, int rating) {
            this.player = player;
            this.rating = rating;
        }
    }
}