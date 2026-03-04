package com.frost007.mplcastlefight.database;

/**
 * ELO Rating Calculator for MPL Castle Fight
 * Implements standard ELO rating system with adjustments for game-specific factors
 */
public class EloCalculator {
    
    /**
     * Default K-factor for ELO calculations
     * Determines how much ratings change after each game
     */
    private static final int DEFAULT_K_FACTOR = 32;
    
    /**
     * Calculates the expected score for a player based on rating difference
     * @param playerRating Rating of the player
     * @param opponentRating Rating of the opponent
     * @return Expected score between 0 and 1 (probability of winning)
     */
    public static double getExpectedScore(int playerRating, int opponentRating) {
        return 1.0 / (1.0 + Math.pow(10, (opponentRating - playerRating) / 400.0));
    }
    
    /**
     * Updates ELO ratings for two players after a match
     * @param playerRating Current rating of the first player
     * @param opponentRating Current rating of the second player
     * @param playerWon True if the first player won, false otherwise
     * @param kFactor K-factor to use for calculation (higher means more volatile changes)
     * @return Array containing new ratings [playerNewRating, opponentNewRating]
     */
    public static int[] updateRatings(int playerRating, int opponentRating, boolean playerWon, int kFactor) {
        double expectedScore = getExpectedScore(playerRating, opponentRating);
        double opponentExpectedScore = getExpectedScore(opponentRating, playerRating);
        
        double playerActualScore = playerWon ? 1.0 : 0.0;
        double opponentActualScore = playerWon ? 0.0 : 1.0;
        
        int playerNewRating = (int) Math.round(playerRating + kFactor * (playerActualScore - expectedScore));
        int opponentNewRating = (int) Math.round(opponentRating + kFactor * (opponentActualScore - opponentExpectedScore));
        
        // Ensure ratings stay within reasonable bounds
        playerNewRating = Math.max(100, playerNewRating);
        opponentNewRating = Math.max(100, opponentNewRating);
        
        return new int[]{playerNewRating, opponentNewRating};
    }
    
    /**
     * Updates ELO ratings for two players using default K-factor
     * @param playerRating Current rating of the first player
     * @param opponentRating Current rating of the second player
     * @param playerWon True if the first player won, false otherwise
     * @return Array containing new ratings [playerNewRating, opponentNewRating]
     */
    public static int[] updateRatings(int playerRating, int opponentRating, boolean playerWon) {
        return updateRatings(playerRating, opponentRating, playerWon, DEFAULT_K_FACTOR);
    }
    
    /**
     * Updates ELO rating for a single player based on match result
     * @param playerRating Current rating of the player
     * @param averageOpponentRating Average rating of opponents
     * @param playerWon True if the player won, false otherwise
     * @param kFactor K-factor to use for calculation
     * @return New rating for the player
     */
    public static int updateSingleRating(int playerRating, int averageOpponentRating, boolean playerWon, int kFactor) {
        double expectedScore = getExpectedScore(playerRating, averageOpponentRating);
        double actualScore = playerWon ? 1.0 : 0.0;
        
        int newRating = (int) Math.round(playerRating + kFactor * (actualScore - expectedScore));
        
        // Ensure rating stays within reasonable bounds
        return Math.max(100, newRating);
    }
    
    /**
     * Updates ELO rating for a single player using default K-factor
     * @param playerRating Current rating of the player
     * @param averageOpponentRating Average rating of opponents
     * @param playerWon True if the player won, false otherwise
     * @return New rating for the player
     */
    public static int updateSingleRating(int playerRating, int averageOpponentRating, boolean playerWon) {
        return updateSingleRating(playerRating, averageOpponentRating, playerWon, DEFAULT_K_FACTOR);
    }
    
    /**
     * Calculates the rating adjustment based on match result
     * @param playerRating Current rating of the player
     * @param averageOpponentRating Average rating of opponents
     * @param playerWon True if the player won, false otherwise
     * @return Rating change (positive for win, negative for loss)
     */
    public static int calculateRatingChange(int playerRating, int averageOpponentRating, boolean playerWon) {
        double expectedScore = getExpectedScore(playerRating, averageOpponentRating);
        double actualScore = playerWon ? 1.0 : 0.0;
        
        return (int) Math.round(DEFAULT_K_FACTOR * (actualScore - expectedScore));
    }
    
    /**
     * Adjusts K-factor based on number of games played for more stable ratings
     * @param gamesPlayed Number of games the player has played
     * @param baseKFactor Base K-factor to adjust
     * @return Adjusted K-factor
     */
    public static int getAdjustedKFactor(int gamesPlayed, int baseKFactor) {
        if (gamesPlayed < 30) {
            // Higher K-factor for new players to allow faster rating adjustments
            return baseKFactor;
        } else if (gamesPlayed < 100) {
            // Medium K-factor for somewhat experienced players
            return (int) (baseKFactor * 0.75);
        } else {
            // Lower K-factor for experienced players to maintain stability
            return (int) (baseKFactor * 0.5);
        }
    }
    
    /**
     * Gets the adjusted K-factor using default base K-factor
     * @param gamesPlayed Number of games the player has played
     * @return Adjusted K-factor
     */
    public static int getAdjustedKFactor(int gamesPlayed) {
        return getAdjustedKFactor(gamesPlayed, DEFAULT_K_FACTOR);
    }
}