package com.frost007.mplcastlefight.scoreboard;

import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.bukkit.configuration.file.YamlConfiguration;

import com.frost007.mplcastlefight.MPLCastleFight;

public class TeamNamesManager {
    private List<List<String>> teamNamePairs;
    private List<String> teamAKingTitles;
    private List<String> teamBKingTitles;
    private Map<String, List<String>> declensions;
    
    private String teamAName;
    private String teamBName;
    private String teamAKingTitle;
    private String teamBKingTitle;
    private MPLCastleFight plugin;

    public TeamNamesManager(MPLCastleFight plugin) {
        this.plugin = plugin;
        loadConfiguration();
        selectRandomTeamNames();
    }

    public void loadConfiguration() {
        // Load the teamnames.yml configuration
        File configFile = new File(plugin.getDataFolder(), "teamnames.yml");
        if (!configFile.exists()) {
            plugin.saveResource("teamnames.yml", false);
        }

        YamlConfiguration config = YamlConfiguration.loadConfiguration(configFile);

        // Load team name pairs
        teamNamePairs = (List<List<String>>) config.getList("team_names.pairs");

        // Load king titles
        teamAKingTitles = config.getStringList("team_names.team_a_king_titles");
        teamBKingTitles = config.getStringList("team_names.team_b_king_titles");

        // Load declensions map - need to convert the Object values to List<String>
        Map<String, Object> rawDeclensions = config.getConfigurationSection("team_names.declensions").getValues(false);
        declensions = new java.util.HashMap<>();
        for (Map.Entry<String, Object> entry : rawDeclensions.entrySet()) {
            if (entry.getValue() instanceof List) {
                declensions.put(entry.getKey(), (List<String>) entry.getValue());
            }
        }
    }

    public void selectRandomTeamNames() {
        Random random = new Random();
        int index = random.nextInt(teamNamePairs.size());
        List<String> selectedPair = teamNamePairs.get(index);
        teamAName = selectedPair.get(0); // Right side for team A (Alliance)
        teamBName = selectedPair.get(1); // Left side for team B (Horde)
        
        // Select random king titles
        if (!teamAKingTitles.isEmpty()) {
            teamAKingTitle = teamAKingTitles.get(new Random().nextInt(teamAKingTitles.size()));
        } else {
            teamAKingTitle = "Король"; // Default fallback
        }
        
        if (!teamBKingTitles.isEmpty()) {
            teamBKingTitle = teamBKingTitles.get(new Random().nextInt(teamBKingTitles.size()));
        } else {
            teamBKingTitle = "Король"; // Default fallback
        }
    }

    public String getTeamAName() {
        return teamAName;
    }

    public String getTeamBName() {
        return teamBName;
    }

    public String getTeamAKingTitle() {
        return teamAKingTitle;
    }

    public String getTeamBKingTitle() {
        return teamBKingTitle;
    }

    // Methods for proper Russian declensions
    public String getTeamANameGenitive() {
        // Genitive case (кого? чего?) - needed for phrases like "victory of team X"
        return getDeclensionForm(teamAName, 1); // Index 1 for genitive form
    }

    public String getTeamBNameGenitive() {
        return getDeclensionForm(teamBName, 1); // Index 1 for genitive form
    }

    public String getTeamANameAccusative() {
        // Accusative case (кого? что?) - needed for phrases like "attack team X"
        return getDeclensionForm(teamAName, 2); // Index 2 for accusative form
    }

    public String getTeamBNameAccusative() {
        return getDeclensionForm(teamBName, 2); // Index 2 for accusative form
    }

    public String getTeamANameNominative() {
        // Nominative case (who? what?) - subject of sentence
        return getDeclensionForm(teamAName, 0); // Index 0 for nominative form
    }

    public String getTeamBNameNominative() {
        return getDeclensionForm(teamBName, 0); // Index 0 for nominative form
    }

    public String getTeamANameInstrumental() {
        // Instrumental case (with whom? with what?) - needed for phrases like "captured by team X"
        return getDeclensionForm(teamAName, 3); // Index 3 for instrumental form
    }

    public String getTeamBNameInstrumental() {
        return getDeclensionForm(teamBName, 3); // Index 3 for instrumental form
    }

    private String getDeclensionForm(String noun, int formIndex) {
        if (declensions != null && declensions.containsKey(noun)) {
            List<String> forms = declensions.get(noun);
            if (forms != null && forms.size() > formIndex) {
                return forms.get(formIndex);
            }
        }
        // Return the original noun if no declension is defined
        return noun;
    }
    
    public void reloadConfig() {
        loadConfiguration();
        selectRandomTeamNames();
    }
}