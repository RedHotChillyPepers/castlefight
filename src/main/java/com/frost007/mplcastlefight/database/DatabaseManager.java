package com.frost007.mplcastlefight.database;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;

import org.bukkit.configuration.file.YamlConfiguration;

import com.frost007.mplcastlefight.MPLCastleFight;

public class DatabaseManager {
    private MPLCastleFight plugin;
    private Connection connection;
    
    private String host;
    private int port;
    private String dbName;
    private String username;
    private String password;
    private int poolSize;
    private int connectionTimeout;
    private int idleTimeout;
    private int maxLifetime;
    
    public DatabaseManager(MPLCastleFight plugin) {
        this.plugin = plugin;
        loadConfig();
        connect();
        initializeTables();
    }
    
    private void loadConfig() {
        File configFile = new File(plugin.getDataFolder(), "database.yml");
        if (!configFile.exists()) {
            plugin.saveResource("database.yml", false);
        }
        
        YamlConfiguration config = YamlConfiguration.loadConfiguration(configFile);
        host = config.getString("database.host", "localhost");
        port = config.getInt("database.port", 3306);
        dbName = config.getString("database.name", "mplcastlefight_db");
        username = config.getString("database.username", "root");
        password = config.getString("database.password", "password");
        poolSize = config.getInt("database.pool-size", 10);
        connectionTimeout = config.getInt("database.connection-timeout", 30000);
        idleTimeout = config.getInt("database.idle-timeout", 600000);
        maxLifetime = config.getInt("database.max-lifetime", 1800000);
    }
    
    public void connect() {
        try {
            // Load the MariaDB driver explicitly
            Class.forName("org.mariadb.jdbc.Driver");
            
            if (connection != null && !connection.isClosed()) {
                return;
            }
            
            String url = String.format("jdbc:mariadb://%s:%d/%s", host, port, dbName);
            connection = DriverManager.getConnection(url, username, password);
        } catch (ClassNotFoundException e) {
            plugin.getLogger().log(Level.SEVERE, "MariaDB driver not found", e);
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to connect to database", e);
        }
    }
    
    public void disconnect() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                plugin.getLogger().info("Disconnected from MariaDB database.");
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Error disconnecting from database", e);
        }
    }
    
    public Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                connect();
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Error checking connection status", e);
            connect();
        }
        return connection;
    }
    
    private void initializeTables() {
        try (Connection conn = getConnection()) {
            // Create players_stats table
            String createTableSQL = """
                CREATE TABLE IF NOT EXISTS players_stats (
                    uuid VARCHAR(36) PRIMARY KEY,
                    username VARCHAR(16) NOT NULL,
                    kills INT DEFAULT 0,
                    deaths INT DEFAULT 0,
                    wins INT DEFAULT 0,
                    losses INT DEFAULT 0,
                    elo_rating INT DEFAULT 1000,
                    last_updated TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )
                """;
            
            try (Statement stmt = conn.createStatement()) {
                stmt.execute(createTableSQL);
                plugin.getLogger().info("Players stats table initialized successfully.");
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to initialize database tables", e);
        }
    }
    
    /**
     * Get player stats from database, or create default entry if player doesn't exist
     * @param uuid Player UUID
     * @param username Player username
     * @return PlayerStats object
     */
    public PlayerStats getPlayerStats(UUID uuid, String username) {
        String sql = "SELECT * FROM players_stats WHERE uuid = ?";
        
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, uuid.toString());
            
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new PlayerStats(
                        UUID.fromString(rs.getString("uuid")),
                        rs.getString("username"),
                        rs.getInt("kills"),
                        rs.getInt("deaths"),
                        rs.getInt("wins"),
                        rs.getInt("losses"),
                        rs.getInt("elo_rating")
                    );
                } else {
                    // Player doesn't exist, create default entry
                    return createPlayerStats(uuid, username);
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to get player stats for " + uuid, e);
            // Return default stats if database query fails
            return new PlayerStats(uuid, username, 0, 0, 0, 0);
        }
    }
    
    /**
     * Create a new player stats entry in the database
     * @param uuid Player UUID
     * @param username Player username
     * @return PlayerStats object
     */
    public PlayerStats createPlayerStats(UUID uuid, String username) {
        String sql = "INSERT INTO players_stats (uuid, username, kills, deaths, wins, losses, elo_rating) VALUES (?, ?, 0, 0, 0, 0, 1000)";
        
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, uuid.toString());
            stmt.setString(2, username);
            
            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected > 0) {
                plugin.getLogger().info("Created new player stats for " + username);
                return new PlayerStats(uuid, username, 0, 0, 0, 0, 1000);
            } else {
                plugin.getLogger().warning("Failed to create player stats for " + username);
                return new PlayerStats(uuid, username, 0, 0, 0, 0, 1000);
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to create player stats for " + username, e);
            return new PlayerStats(uuid, username, 0, 0, 0, 0, 1000);
        }
    }
    
    /**
     * Update player stats in the database
     * @param stats PlayerStats object to update
     */
    public void updatePlayerStats(PlayerStats stats) {
        String sql = "UPDATE players_stats SET username = ?, kills = ?, deaths = ?, wins = ?, losses = ?, elo_rating = ?, last_updated = CURRENT_TIMESTAMP WHERE uuid = ?";
        
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, stats.getUsername());
            stmt.setInt(2, stats.getKills());
            stmt.setInt(3, stats.getDeaths());
            stmt.setInt(4, stats.getWins());
            stmt.setInt(5, stats.getLosses());
            stmt.setInt(6, stats.getEloRating());
            stmt.setString(7, stats.getUuid().toString());
            
            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected == 0) {
                plugin.getLogger().warning("No player stats were updated for " + stats.getUsername());
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to update player stats for " + stats.getUsername(), e);
        }
    }
    
    /**
     * Update player stats after a game result
     * @param uuid Player UUID
     * @param won Whether the player won the game
     */
    public void updatePlayerStatsAfterGame(UUID uuid, String username, boolean won) {
        PlayerStats stats = getPlayerStats(uuid, username);
        
        if (won) {
            stats.addWin();
        } else {
            stats.addLoss();
        }
        
        updatePlayerStats(stats);
    }
    
    /**
     * Update player ELO ratings after a game using proper ELO calculation
     * @param winners List of winner player UUIDs
     * @param losers List of loser player UUIDs
     */
    public void updateEloRatingsAfterGame(List<UUID> winners, List<UUID> losers) {
        try {
            // Get average team ratings
            double avgWinnerRating = 0;
            for (UUID uuid : winners) {
                PlayerStats stats = getPlayerStats(uuid, "Unknown"); // Username will be retrieved from DB
                avgWinnerRating += stats.getEloRating();
            }
            avgWinnerRating = winners.isEmpty() ? 1000 : avgWinnerRating / winners.size();
            
            double avgLoserRating = 0;
            for (UUID uuid : losers) {
                PlayerStats stats = getPlayerStats(uuid, "Unknown");
                avgLoserRating += stats.getEloRating();
            }
            avgLoserRating = losers.isEmpty() ? 1000 : avgLoserRating / losers.size();
            
            // Update individual player ratings and stats
            for (UUID uuid : winners) {
                PlayerStats stats = getPlayerStats(uuid, "Unknown");
                int newRating = EloCalculator.updateSingleRating(stats.getEloRating(), (int)avgLoserRating, true);
                // Increment wins first, then set the ELO rating calculated by the ELO algorithm
                stats.addWin();
                stats.setEloRating(newRating);
                updatePlayerStats(stats);
            }
            
            for (UUID uuid : losers) {
                PlayerStats stats = getPlayerStats(uuid, "Unknown");
                int newRating = EloCalculator.updateSingleRating(stats.getEloRating(), (int)avgWinnerRating, false);
                // Increment losses first, then set the ELO rating calculated by the ELO algorithm
                stats.addLoss();
                stats.setEloRating(newRating);
                updatePlayerStats(stats);
            }
        } catch (Exception e) {
            plugin.getLogger().log(java.util.logging.Level.SEVERE, "Failed to update ELO ratings after game", e);
        }
    }
    
    /**
     * Update player stats after a kill or death
     * @param uuid Player UUID
     * @param isKill Whether the event was a kill (true) or death (false)
     */
    public void updatePlayerStatsAfterCombat(UUID uuid, String username, boolean isKill) {
        PlayerStats stats = getPlayerStats(uuid, username);
        
        if (isKill) {
            stats.addKill();
        } else {
            stats.addDeath();
        }
        
        updatePlayerStats(stats);
    }
    
    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Error closing database connection", e);
        }
    }

    /**
     * Get all player stats ordered by ELO rating (descending)
     * @return List of PlayerStats objects sorted by ELO rating
     */
    public java.util.List<PlayerStats> getAllPlayersByElo() {
        java.util.List<PlayerStats> players = new java.util.ArrayList<>();
        String sql = "SELECT * FROM players_stats ORDER BY elo_rating DESC";
        
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            
            while (rs.next()) {
                PlayerStats stats = new PlayerStats(
                    UUID.fromString(rs.getString("uuid")),
                    rs.getString("username"),
                    rs.getInt("kills"),
                    rs.getInt("deaths"),
                    rs.getInt("wins"),
                    rs.getInt("losses"),
                    rs.getInt("elo_rating")
                );
                players.add(stats);
            }
        } catch (SQLException e) {
            plugin.getLogger().log(java.util.logging.Level.SEVERE, "Failed to get all player stats", e);
        }
        return players;
    }

    /**
     * Get paginated list of player stats ordered by ELO rating
     * @param page Page number (starting from 1)
     * @param pageSize Number of players per page
     * @return List of PlayerStats objects for the requested page
     */
    public java.util.List<PlayerStats> getPlayersByEloPaginated(int page, int pageSize) {
        java.util.List<PlayerStats> players = new java.util.ArrayList<>();
        int offset = (page - 1) * pageSize;
        String sql = "SELECT * FROM players_stats ORDER BY elo_rating DESC LIMIT ? OFFSET ?";
        
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, pageSize);
            stmt.setInt(2, offset);
            
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    PlayerStats stats = new PlayerStats(
                        UUID.fromString(rs.getString("uuid")),
                        rs.getString("username"),
                        rs.getInt("kills"),
                        rs.getInt("deaths"),
                        rs.getInt("wins"),
                        rs.getInt("losses"),
                        rs.getInt("elo_rating")
                    );
                    players.add(stats);
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().log(java.util.logging.Level.SEVERE, "Failed to get paginated player stats", e);
        }
        return players;
    }

    /**
     * Get total count of players in the database
     * @return Total number of players
     */
    public int getTotalPlayerCount() {
        String sql = "SELECT COUNT(*) AS total FROM players_stats";
        int count = 0;
        
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            
            if (rs.next()) {
                count = rs.getInt("total");
            }
        } catch (SQLException e) {
            plugin.getLogger().log(java.util.logging.Level.SEVERE, "Failed to get total player count", e);
        }
        return count;
    }
}