package com.frost007.mplcastlefight.world;

import java.io.File;
import java.io.FileInputStream;
import java.util.List;
import java.util.Map;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import com.fastasyncworldedit.core.Fawe;
import com.frost007.mplcastlefight.MPLCastleFight;
import com.frost007.mplcastlefight.npc.DefensiveTower;
import com.frost007.mplcastlefight.npc.NpcManager;
import com.sk89q.jnbt.CompoundTag;
import com.sk89q.jnbt.ListTag;
import com.sk89q.jnbt.StringTag;
import com.sk89q.jnbt.Tag;
import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.WorldEditException;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormat;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormats;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardReader;
import com.sk89q.worldedit.function.operation.Operation;
import com.sk89q.worldedit.function.operation.Operations;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.math.transform.AffineTransform;
import com.sk89q.worldedit.session.ClipboardHolder;
import com.sk89q.worldedit.world.block.BaseBlock;
import com.sk89q.worldedit.world.block.BlockTypes;

public class BaseInjector {
    private final MPLCastleFight plugin;
    private final NpcManager npcManager;

    public BaseInjector(MPLCastleFight plugin, NpcManager npcManager) {
        this.plugin = plugin;
        this.npcManager = npcManager;
    }

    public void injectBase(String schematicBaseFilename, World world, BlockVector3 pasteLocation, boolean isHuman,
            GameWorld gameWorld) {
        File clipboardDir = new File(Bukkit.getServer().getPluginManager()
                .getPlugin("WorldEdit").getDataFolder(), "schematics");
        Clipboard clipboard;

        File file = new File(clipboardDir, schematicBaseFilename);
        Bukkit.getLogger().info("DEBUG NPC: Schem file: " + file.getAbsolutePath() + " Exists: " + file.exists());
        ClipboardFormat format = ClipboardFormats.findByFile(file);
        if (format == null) {
            Bukkit.getLogger().warning("DEBUG NPC: Format is null for file: " + file.getAbsolutePath());
            return;
        }

        try (ClipboardReader reader = format.getReader(new FileInputStream(file))) {
            clipboard = reader.read();
            // 2. Define the transformation (rotation around the Y-axis)
            com.sk89q.worldedit.world.World adaptedWorld = BukkitAdapter.adapt(world);

            if (isHuman) {
                clipboard = clipboard.transform(new AffineTransform().rotateY(180));
            }

            try (EditSession editSession = Fawe.instance().getWorldEdit().newEditSession(adaptedWorld)) {
                try (ClipboardHolder clipboardHolder = new ClipboardHolder(clipboard)) {
                    Operation operation = clipboardHolder
                            .createPaste(editSession)
                            .to(pasteLocation)
                            // configure here
                            .build();
                    Operations.complete(operation);
                    processSignBlocks(clipboard, pasteLocation, world, editSession, isHuman, gameWorld);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void processSignBlocks(Clipboard clipboard, BlockVector3 pasteLocation, World world,
            EditSession editSession, boolean isTeamA, GameWorld gameWorld) {
        BlockVector3 origin = clipboard.getOrigin();
        BlockVector3 offset = pasteLocation.subtract(origin);

        for (BlockVector3 vector : clipboard.getRegion()) {
            BaseBlock block = clipboard.getFullBlock(vector);
            if (block.getNbtData() == null)
                continue;

            String[] lines = getSignLines(block.getNbtData());
            if (lines == null)
                continue;

            for (String line : lines) {
                if (line == null || line.trim().isEmpty())
                    continue;

                String text = line.trim().toLowerCase();
                boolean isHumanSpawn = text.equals("humansspawn");
                // boolean isMonsterSpawn = text.equals("monstersspawn");
                boolean isHumanKing = text.equals("humansking");
                // boolean isMonsterKing = text.equals("monstersking");
                boolean isCorner1 = text.equals("corner1");
                boolean isCorner2 = text.equals("corner2");
                boolean isDefTower = text.equals("deftower");

                plugin.getLogger().info("DEBUG SIGN: Raw line: '" + line + "' Parsed: '" + text + "'");

                if (isHumanSpawn || isHumanKing || isCorner1 || isCorner2 || isDefTower
                        || npcManager.getConfig().getNpcData(text, isTeamA) != null) {
                    // Calculate world position
                    BlockVector3 worldPos = vector.add(offset);
                    double x = worldPos.x() + 0.5;
                    double y = worldPos.y();
                    double z = worldPos.z() + 0.5;

                    // Calculate Yaw
                    float yaw = 0;
                    Map<com.sk89q.worldedit.registry.state.Property<?>, Object> states = block.getStates();
                    for (Map.Entry<com.sk89q.worldedit.registry.state.Property<?>, Object> entry : states.entrySet()) {
                        String key = entry.getKey().getName().toLowerCase();
                        String val = entry.getValue().toString().toLowerCase();

                        if (key.equals("rotation")) {
                            try {
                                int rotation = Integer.parseInt(val);
                                yaw = rotation * 22.5f;
                            } catch (NumberFormatException ignored) {
                            }
                        } else if (key.equals("facing")) {
                            switch (val) {
                                case "north" -> yaw = 180;
                                case "south" -> yaw = 0;
                                case "west" -> yaw = 90;
                                case "east" -> yaw = -90;
                            }
                        }
                    }

                    Location location = new Location(world, x, y, z, yaw, 0);

                    if (isHumanSpawn) {
                        if (isTeamA) {
                            gameWorld.setTeamASpawn(location);
                        } else {
                            gameWorld.setTeamBSpawn(location);
                        }
                    } else if (isHumanKing) {
                        if (isTeamA) {
                            plugin.getServer().getScheduler().runTask(plugin,
                                    () -> gameWorld.getGame()
                                            .setHumanKing(npcManager.spawnKing("teamA", location, gameWorld.getGame().getTeamNamesManager())));
                        } else {
                            plugin.getServer().getScheduler().runTask(plugin,
                                    () -> gameWorld.getGame()
                                            .setMonsterKing(npcManager.spawnKing("teamB", location, gameWorld.getGame().getTeamNamesManager())));
                        }
                    } else if (isCorner1) {
                        plugin.getMineManager().registerCorner(isTeamA, 1, location);
                    } else if (isCorner2) {
                        plugin.getMineManager().registerCorner(isTeamA, 2, location);
                    } else if (isDefTower) {
                        // Spawn defensive tower
                        plugin.getServer().getScheduler().runTask(plugin, () -> {
                            // Determine team type based on isHuman flag
                            com.frost007.mplcastlefight.scoreboard.TeamType teamType = isTeamA ? com.frost007.mplcastlefight.scoreboard.TeamType.A : com.frost007.mplcastlefight.scoreboard.TeamType.B;
                            
                            // Get tower data from config - we need to get the specific team configuration
                            com.frost007.mplcastlefight.npc.NpcData towerData;
                            if (isTeamA) {
                                towerData = npcManager.getConfig().getNpcData("defensive_tower", true); // teamA config
                                // If specific team config not found, try general config
                                if (towerData == null) {
                                    towerData = npcManager.getConfig().getNpcData("defensive_tower");
                                }
                            } else {
                                towerData = npcManager.getConfig().getNpcData("defensive_tower", false); // teamB config
                                // If specific team config not found, try general config
                                if (towerData == null) {
                                    towerData = npcManager.getConfig().getNpcData("defensive_tower");
                                }
                            }
                            
                            if (towerData != null) {
                                // Create defensive tower
                                DefensiveTower tower = new com.frost007.mplcastlefight.npc.DefensiveTower(plugin, npcManager, towerData, teamType, location);
                                // Регистрируем башню в менеджере напрямую с использованием IronGolem
                                npcManager.registerDefensiveTower(tower.getTowerEntity(), tower);
                            } else {
                                plugin.getLogger().warning("Could not find defensive tower configuration for team: " + (isTeamA ? "A" : "B"));
                            }
                        });
                    } else {
                        // It's an NPC
                        plugin.getServer().getScheduler().runTask(plugin,
                                () -> npcManager.spawnNpc(text, location, isTeamA));
                    }

                    // Remove sign
                    try {
                        editSession.setBlock(worldPos, BlockTypes.AIR.getDefaultState());
                    } catch (WorldEditException e) {
                        e.printStackTrace();
                    }
                    break; // Stop checking other lines on this sign
                }
            }
        }
    }

    private String[] getSignLines(CompoundTag tag) {
        Map<String, Tag> value = (Map) tag.getValue();
        String[] lines = new String[4];

        // 1.20+ format
        if (value.containsKey("front_text")) {
            Tag frontText = value.get("front_text");
            if (frontText instanceof CompoundTag ft) {
                if (ft.getValue().containsKey("messages")) {
                    Tag messages = ft.getValue().get("messages");
                    if (messages instanceof ListTag list) {
                        List<Tag> tags = list.getValue();
                        for (int i = 0; i < 4 && i < tags.size(); i++) {
                            lines[i] = parseJsonText(((StringTag) tags.get(i)).getValue());
                        }
                        return lines;
                    }
                }
            }
        }

        // Legacy format
        if (value.containsKey("Text1")) {
            lines[0] = parseJsonText(((StringTag) value.get("Text1")).getValue());
            lines[1] = parseJsonText(((StringTag) value.get("Text2")).getValue());
            lines[2] = parseJsonText(((StringTag) value.get("Text3")).getValue());
            lines[3] = parseJsonText(((StringTag) value.get("Text4")).getValue());
            return lines;
        }

        return null;
    }

    private String parseJsonText(String json) {
        if (json == null)
            return "";
        // Very basic parsing: remove quotes and "text": wrapper if simple
        // Usually: "{\"text\":\"Name\"}" or "\"Name\"" or "Name"
        // Let's rely on basic stripping for now or use ChatColor if needed but NPC IDs
        // shouldn't have colors usually.
        // If it starts with quote, remove them.
        String text = json;
        if (text.startsWith("\"") && text.endsWith("\"") && text.length() >= 2) {
            text = text.substring(1, text.length() - 1);
        }
        // If it looks like JSON object {"text":"..."}
        if (text.startsWith("{") && text.contains("\"text\":")) {
            int start = text.indexOf("\"text\":");
            if (start != -1) {
                start = text.indexOf("\"", start + 7);
                if (start != -1) {
                    start++;
                    int end = text.indexOf("\"", start);
                    if (end != -1) {
                        text = text.substring(start, end);
                    }
                }
            }
        }
        return text;
    }
}