package com.frost007.mplcastlefight.world;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameMode;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.WorldType;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.codehaus.plexus.util.FileUtils;
import org.jetbrains.annotations.NotNull;
import org.popcraft.chunky.api.ChunkyAPI;

import com.frost007.mplcastlefight.Game;
import com.frost007.mplcastlefight.State;
import com.sk89q.worldedit.math.BlockVector3;

import net.kyori.adventure.util.TriState;

public class GameWorld {
    private final Game game;
    private World world;
    private boolean loaded = false;
    private Location teamBSpawn;
    private Location teamASpawn;
    private double borderTopY;
    private double borderBottomY;
    private final double borderTopIncrement;
    private final double borderBottomIncrement;
    public boolean isFinalMoveTopBorder = false;
    public boolean isFinalMoveBottomBorder = false;

    public GameWorld(Game game) {
        this.game = game;
        this.borderTopY = game.getPl().getGameConfig().borderTopStartY();
        this.borderBottomY = game.getPl().getGameConfig().borderBottomStartY();
        int borderTopEndY = game.getPl().getGameConfig().borderTopEndY();
        int borderTopDuration = game.getPl().getGameConfig().borderTopShrinkingTime() * 60 * 20;
        this.borderTopIncrement = (this.borderTopY - borderTopEndY) / borderTopDuration;

        int borderBottomEndY = game.getPl().getGameConfig().borderBottomEndY();
        int borderBottomDuration = game.getPl().getGameConfig().borderBottomShrinkingTime() * 60 * 20;
        this.borderBottomIncrement = (borderBottomEndY - this.borderBottomY) / borderBottomDuration;
        createBestWorldByConditions();
    }

    private void createBestWorldByConditions() {
        do {
            cleanOldWorld();
            String flatSettings = """
                        {
                            "biome": "minecraft:plains",
                            "layers": [
                                {"block": "minecraft:bedrock", "height": 3},
                                {"block": "minecraft:stone", "height": 58},
                                {"block": "minecraft:dirt", "height": 3},
                                {"block": "minecraft:grass_block", "height": 1}
                            ],
                           "structures": {},
                           "lakes": false,
                           "features": true
                       }
                    """;

            WorldCreator wc = new WorldCreator("game")
                    .environment(World.Environment.NORMAL)
                    .type(WorldType.FLAT)
                    .generatorSettings(flatSettings)
                    .generateStructures(false)
                    .keepSpawnLoaded(TriState.FALSE);

            world = wc.createWorld();
        } while (false);// !isCenterOfWorldContainsGoodBiomes());
        world.getWorldBorder().setSize(game.getPl().getGameConfig().worldRadius() * 2);
        world.getWorldBorder().setCenter(0, 0);
        Bukkit.getScheduler().runTaskAsynchronously(game.getPl(), () -> {
            BaseInjector injector = new BaseInjector(game.getPl(), game.getPl().getNpcManager());
            int worldSize = (int) (world.getWorldBorder().getSize() / 2);
            // Always use X axis and place first base on +X, second base on -X
            // To make them face each other: if the schematic was saved with exit facing center,
            // the +X base (human) needs to face -X direction and -X base (monster) needs to face +X direction
            int humanX = worldSize - 100;  // Human base on +X
            int monsterX = -(worldSize - 100);  // Monster base on -X
            int z = 0;  // Fixed Z coordinate in the center
            
            BlockVector3 humanPasteLocation = BlockVector3.at(humanX, 1, z);
            BlockVector3 monsterPasteLocation = BlockVector3.at(monsterX, 1, z);
            
            String humansBaseSchematicFilename = game.getPl().getConfig().getString("humans-base-schematic-filename");
            injector.injectBase(humansBaseSchematicFilename, world, humanPasteLocation, true, this);
            Bukkit.getLogger().info("Human paste location: " + humanPasteLocation);
            // Monster base is on -X side
            injector.injectBase(humansBaseSchematicFilename, world, monsterPasteLocation, false, this);
            Bukkit.getLogger().info("Monster paste location: " + monsterPasteLocation);
            game.getPl().capturePointManager.generateAndPastePoints(world, humanPasteLocation, monsterPasteLocation);

            Bukkit.getScheduler().runTaskLater(game.getPl(), () -> {
                game.getPl().getLogger().info("Created new world " + world.getName());
                loadWorld();
            }, 1);
        });
    }

    private void cleanOldWorld() {
        if (world != null)
            Bukkit.unloadWorld(world, false);
        File f = new File(Bukkit.getWorldContainer() + File.separator + "game");
        if (f.exists() && f.isDirectory()) {
            try {
                FileUtils.deleteDirectory(f);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }

    public Location getMainZombiesSpawn() {
        return teamBSpawn;
    }

    public Location getTeamBSpawn() {
        // if (game.getState() == State.ENDING)
        // return world.getSpawnLocation();
        // if (game.getPl().getGameConfig().zombiesRespawnNearHuman()) {
        // return getRandomHumanLocation();
        // }
        return teamBSpawn;
    }

    private final List<UUID> lastRandomizedHuman = new ArrayList<>();

    private Location getRandomHumanLocation() {
        List<Player> players = new ArrayList<>(Bukkit.getOnlinePlayers());
        Collections.shuffle(players);
        players = players.stream()
                .filter(player -> !game.getPl().isTeamB(player) && player.getGameMode() == GameMode.SURVIVAL).toList();
        if (players.isEmpty())
            return world.getSpawnLocation();
        Player target;
        int tries = 0;
        do {
            tries++;
            target = players.get(ThreadLocalRandom.current().nextInt(players.size()));
        } while (lastRandomizedHuman.contains(target.getUniqueId()) && tries < 30);
        Location l;
        int worldSize = (int) (game.getWorld().getWorld().getWorldBorder().getSize() / 2);
        tries = 0;
        do {
            tries++;
            l = target.getLocation().clone()
                    .add((randomBoolean() ? 1 : -1) * randomInt(60, 80), 0,
                            (randomBoolean() ? 1 : -1) * randomInt(60, 80));
        } while ((Math.abs(l.getX()) > worldSize || Math.abs(l.getZ()) > worldSize) && tries < 30);
        if (tries == 30)
            return world.getSpawnLocation();
        return l.getWorld().getHighestBlockAt(l.getBlockX(), l.getBlockZ()).getRelative(BlockFace.UP).getLocation();
    }

    public World getWorld() {
        return world;
    }

    private void loadWorld() {
        game.setState(State.LOADING_WORLD);
        ChunkyAPI chunky = Bukkit.getServer().getServicesManager().load(ChunkyAPI.class);
        chunky.startTask("game", "square", 0, 0, game.getPl().getGameConfig().worldRadius(),
                game.getPl().getGameConfig().worldRadius(), "concentric");
        chunky.onGenerationComplete(event -> {
            if (event.world().equals("game"))
                game.getPl().getServer().getScheduler().runTask(game.getPl(), this::worldLoaded);
        });
        chunky.onGenerationProgress(event -> {
            if (event.world().equals("game"))
                worldLoadProgress(event.progress());
        });
        game.getPl().getLogger().info("World loading started");
    }

    private final List<Biome> allowedBiomes = Arrays.asList(
            Biome.FOREST, Biome.FLOWER_FOREST, Biome.TAIGA, Biome.OLD_GROWTH_PINE_TAIGA,
            Biome.OLD_GROWTH_SPRUCE_TAIGA, Biome.SNOWY_TAIGA, Biome.BIRCH_FOREST,
            Biome.OLD_GROWTH_BIRCH_FOREST, Biome.DARK_FOREST, Biome.PALE_GARDEN,
            Biome.JUNGLE, Biome.SPARSE_JUNGLE, Biome.BAMBOO_JUNGLE, Biome.SWAMP,
            Biome.SAVANNA);

    private boolean isCenterOfWorldContainsGoodBiomes() {
        // Проверяем чанки в зоне от -50 до 50 по X и Z
        // Чанк имеет размер 16x16, поэтому проверяем чанки от -4 до 3 (покрывает зону
        // от -64 до 48)
        game.getPl().getLogger()
                .info("Starting biome check for world " + world.getName() + " in area from -50 to 50 (X and Z)");

        int minChunkX = -4;
        int maxChunkX = 3;
        int minChunkZ = -4;
        int maxChunkZ = 3;

        game.getPl().getLogger().info("Checking chunks from (" + minChunkX + ", " + minChunkZ + ") to (" + maxChunkX
                + ", " + maxChunkZ + ")");
        game.getPl().getLogger().info("Allowed biomes: " + allowedBiomes);

        int totalChunks = 0;
        int checkedChunks = 0;
        Set<Biome> foundBiomes = new HashSet<>();

        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                totalChunks++;

                boolean hasAllowedBiome = false;

                for (Biome allowedBiome : allowedBiomes) {
                    if (world.getChunkAt(chunkX, chunkZ).contains(allowedBiome)) {
                        hasAllowedBiome = true;
                        foundBiomes.add(allowedBiome);
                        break;
                    }
                }

                if (!hasAllowedBiome) {
                    int x = chunkX * 16;
                    int z = chunkZ * 16;
                    Biome biome = world.getBiome(x, 60, z);
                    game.getPl().getLogger().info("Chunk at (" + chunkX + ", " + chunkZ + ", " + biome
                            + ") does not contain any allowed biomes");
                    game.getPl().getLogger().info("Recreating the world " + world.getName() + " because chunk at ("
                            + chunkX + ", " + chunkZ + ") does not contain any allowed biomes...");
                    return false;
                }

                checkedChunks++;
            }
        }

        game.getPl().getLogger().info("All biomes found in checked chunks: " + foundBiomes);
        game.getPl().getLogger().info("Biome check completed successfully. Checked " + checkedChunks + " out of "
                + totalChunks + " chunks. All chunks contain allowed biomes.");
        return true;
    }

    public Location safeRandomNearLocation(Location origin) {
        int worldSize = (int) (game.getWorld().getWorld().getWorldBorder().getSize() / 2);
        if (Math.abs(origin.getX()) > worldSize || Math.abs(origin.getZ()) > worldSize) {
            return safeRandomNearLocation(origin.getWorld().getSpawnLocation());
        }
        Block block;
        int tries = 0;
        do {
            tries++;
            Location location = origin.clone().add(ThreadLocalRandom.current().nextInt(1, 15), 0,
                    ThreadLocalRandom.current().nextInt(1, 15));
            block = location.getWorld().getHighestBlockAt(location.getBlockX(), location.getBlockZ());
        } while (excludeBlocks.contains(block.getType()) && tries < 50);
        if (tries == 50)
            return safeRandomNearLocation(origin.clone().add(ThreadLocalRandom.current().nextInt(1, 5), 0,
                    ThreadLocalRandom.current().nextInt(1, 5)));
        return block.getRelative(BlockFace.UP).getLocation();
    }

    private void worldLoadProgress(float value) {
        if (game.getState() != State.LOADING_WORLD)
            return;
        int percent = (int) (value);
        game.getPl().scoreboardManager.updateStatus(percent + "%");
    }

    private void worldLoaded() {
        world.setGameRule(GameRule.ANNOUNCE_ADVANCEMENTS, false);
        world.setGameRule(GameRule.DISABLE_ELYTRA_MOVEMENT_CHECK, true);
        world.setGameRule(GameRule.LOCATOR_BAR, false);
        world.setGameRule(GameRule.DO_INSOMNIA, false);
        world.setGameRule(GameRule.KEEP_INVENTORY, true);
        if (!game.getPl().getGameConfig().allowedToSleep()) {
            world.setGameRule(GameRule.PLAYERS_SLEEPING_PERCENTAGE, 101);
        }
        world.setFullTime(1000);
        world.setStorm(false);
        world.setThundering(false);
        world.setDifficulty(Difficulty.HARD);
        if (teamBSpawn == null)
            teamBSpawn = calculateZombiesSpawn();
        if (teamASpawn == null)
            teamASpawn = calculateHumansSpawn();
        teamBSpawn.getChunk().setForceLoaded(true);
        teamASpawn.getChunk().setForceLoaded(true);
        loaded = true;
        game.worldLoaded();
        // world.setSpawnLocation(safeRandomNearLocation(world.getHighestBlockAt(0,
        // 0).getLocation()));
    }

    private final List<Material> excludeBlocks = List.of(Material.FIRE, Material.WATER, Material.LAVA,
            Material.MAGMA_BLOCK);

    private Location calculateZombiesSpawn() {
        int x = (randomBoolean() ? 1 : -1) * randomInt(100, 300);
        int z = (randomBoolean() ? 1 : -1) * randomInt(100, 300);
        Block b = world.getHighestBlockAt(x, z);
        int tries = 0;
        while (excludeBlocks.contains(b.getType()) && tries < 15) {
            b = world.getHighestBlockAt(x + randomInt(5, 20), z + randomInt(5, 20));
            tries++;
        }
        if (tries == 15)
            return calculateZombiesSpawn();
        return b.getRelative(BlockFace.UP).getLocation();
    }

    private Location calculateHumansSpawn() {
        int x = teamBSpawn.getBlockX() + ((randomBoolean() ? 1 : -1) * randomInt(140, 160));
        int z = teamBSpawn.getBlockZ() + ((randomBoolean() ? 1 : -1) * randomInt(140, 160));
        Block b = world.getHighestBlockAt(x, z);
        int tries = 0;
        while (excludeBlocks.contains(b.getType()) && tries < 15) {
            b = world.getHighestBlockAt(x + randomInt(4, 12), z + randomInt(4, 12));
            tries++;
        }
        if (tries == 15)
            return calculateHumansSpawn();
        return b.getRelative(BlockFace.UP).getLocation();
    }

    private boolean randomBoolean() {
        return ThreadLocalRandom.current().nextBoolean();
    }

    private int randomInt(int min, int max) {
        return ThreadLocalRandom.current().nextInt(min, max);
    }

    public boolean isLoaded() {
        return loaded;
    }

    public Game getGame() {
        return game;
    }

    public @NotNull Location getTeamASpawn() {
        return teamASpawn;
    }

    public void setTeamASpawn(Location humansSpawn) {
        this.teamASpawn = humansSpawn;
    }

    public void setTeamBSpawn(Location zombiesSpawn) {
        this.teamBSpawn = zombiesSpawn;
    }

    public void moveTopBorder() {
        int finalBorderTopHeight = game.getPl().getGameConfig().borderTopEndY();
        borderTopY -= this.borderTopIncrement;
        if (borderTopY < finalBorderTopHeight) {
            borderTopY = finalBorderTopHeight;
        }
    }

    public void finalMoveTopBorder() {
        borderTopY = game.getPl().getGameConfig().borderTopEndY();
        isFinalMoveTopBorder = true;
    }

    public void moveBottomBorder() {
        int finalBorderBottomHeight = game.getPl().getGameConfig().borderBottomEndY();
        borderBottomY += this.borderBottomIncrement;
        if (borderBottomY > finalBorderBottomHeight) {
            borderBottomY = finalBorderBottomHeight;
        }
    }

    public void finalMoveBottomBorder() {
        borderBottomY = game.getPl().getGameConfig().borderBottomEndY();
        isFinalMoveBottomBorder = true;
    }

    public double getBorderTopY() {
        return borderTopY;
    }

    public double getBorderBottomY() {
        return borderBottomY;
    }

    public boolean isBorderStopAtY() {
        return isFinalMoveTopBorder && isFinalMoveBottomBorder;
    }

    public boolean isTopBorderShrinking() {
        int startBorderTopHeight = game.getPl().getGameConfig().borderTopStartY();
        int finalBorderTopHeight = game.getPl().getGameConfig().borderTopEndY();
        return borderTopY != startBorderTopHeight && borderTopY != finalBorderTopHeight;
    }

    public boolean isBottomBorderShrinking() {
        int startBorderBottomHeight = game.getPl().getGameConfig().borderBottomStartY();
        int finalBorderBottomHeight = game.getPl().getGameConfig().borderBottomEndY();
        return borderBottomY != startBorderBottomHeight && borderBottomY != finalBorderBottomHeight;
    }

    public CapturePointManager getCapturePointManager() {
        return game.getPl().capturePointManager;
    }
}
