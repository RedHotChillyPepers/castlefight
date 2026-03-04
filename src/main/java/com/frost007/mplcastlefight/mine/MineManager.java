package com.frost007.mplcastlefight.mine;

import com.fastasyncworldedit.core.Fawe;
import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.WorldEditException;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.function.pattern.RandomPattern;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.world.block.BlockTypes;
import com.frost007.mplcastlefight.MPLCastleFight;
import com.frost007.mplcastlefight.npc.NpcData;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Display.Billboard;
import org.bukkit.entity.Display.Brightness;
import org.bukkit.util.Transformation;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.Sound;

import java.util.HashMap;
import java.util.Map;

public class MineManager {
    private final MPLCastleFight plugin;
    private final MineConfig mineConfig;

    private final Map<Boolean, Location> corner1 = new HashMap<>(); // isHuman -> Location
    private final Map<Boolean, Location> corner2 = new HashMap<>();
    private final Map<Boolean, CuboidRegion> regions = new HashMap<>();
    private final Map<Boolean, TextDisplay> displays = new HashMap<>();
    private final Map<Boolean, Integer> remainingSeconds = new HashMap<>();
    private BukkitTask task;

    public MineManager(MPLCastleFight plugin, MineConfig mineConfig) {
        this.plugin = plugin;
        this.mineConfig = mineConfig;
    }

    public void registerCorner(boolean isHuman, int cornerNum, Location loc) {
        if (cornerNum == 1) {
            corner1.put(isHuman, loc);
        } else {
            corner2.put(isHuman, loc);
        }

        if (corner1.containsKey(isHuman) && corner2.containsKey(isHuman)) {
            Location l1 = corner1.get(isHuman);
            Location l2 = corner2.get(isHuman);

            BlockVector3 v1 = BlockVector3.at(l1.getBlockX(), l1.getBlockY(), l1.getBlockZ());
            BlockVector3 v2 = BlockVector3.at(l2.getBlockX(), l2.getBlockY(), l2.getBlockZ());

            regions.put(isHuman, new CuboidRegion(BukkitAdapter.adapt(l1.getWorld()), v1, v2));
            plugin.getLogger().info("Registered " + (isHuman ? "Human" : "Monster") + " mine region.");
        }
    }

    public void stopTasks() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        for (TextDisplay display : displays.values()) {
            if (display.isValid()) {
                display.remove();
            }
        }
        displays.clear();
    }

    public void startRefillTasks() {
        stopTasks(); // Ensure clean start

        task = new BukkitRunnable() {
            @Override
            public void run() {
                updateMine(true);
                updateMine(false);
            }
        }.runTaskTimer(plugin, 1L, 20L);
    }

    private void updateMine(boolean isHuman) {
        CuboidRegion region = regions.get(isHuman);
        if (region == null)
            return;

        int seconds = remainingSeconds.getOrDefault(isHuman, 0);
        if (seconds <= 0) {
            refillMine(isHuman);
            seconds = mineConfig.getSettings(isHuman).getRefillInterval();
        }

        seconds--;
        remainingSeconds.put(isHuman, seconds);

        Location loc = getDisplayLocation(region);
        switch (seconds) {
            case 4:
                loc.getWorld().playSound(loc, Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 1f);
                break;
            case 3:
                loc.getWorld().playSound(loc, Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 1f);
                break;
            case 2:
                loc.getWorld().playSound(loc, Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 1f);
                break;
            case 1:
                loc.getWorld().playSound(loc, Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 1f);
                break;
            case 0:
                loc.getWorld().playSound(loc, Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 2f);
                break;
            default:
                break;
        }

        updateDisplay(isHuman, seconds);
    }

    private void updateDisplay(boolean isHuman, int seconds) {
        CuboidRegion region = regions.get(isHuman);
        if (region == null)
            return;

        TextDisplay display = displays.get(isHuman);
        if (display == null || !display.isValid()) {
            Location spawnLoc = getDisplayLocation(region);
            display = (TextDisplay) spawnLoc.getWorld().spawnEntity(spawnLoc, EntityType.TEXT_DISPLAY);
            display.setBillboard(Billboard.CENTER);
            display.setBrightness(new Brightness(15, 15));
            display.setBackgroundColor(Color.fromARGB(0, 0, 0, 0)); // Transparent background

            // Scaled text
            Transformation transformation = display.getTransformation();
            transformation.getScale().set(2.0f, 2.0f, 2.0f);
            display.setTransformation(transformation);

            displays.put(isHuman, display);
        }

        int mins = seconds / 60;
        int secs = seconds % 60;
        String timeStr = String.format("%02d:%02d", mins, secs);

        display.text(Component.text("Обновление шахты: ", NamedTextColor.GRAY)
                .append(Component.text(timeStr, NamedTextColor.YELLOW)));
    }

    private Location getDisplayLocation(CuboidRegion region) {
        World world = BukkitAdapter.adapt(region.getWorld());
        double x = (region.getMinimumPoint().getBlockX() + region.getMaximumPoint().getBlockX()) / 2.0 + 0.5;
        double z = (region.getMinimumPoint().getBlockZ() + region.getMaximumPoint().getBlockZ()) / 2.0 + 0.5;
        double y = region.getMaximumPoint().getBlockY() + 5.5;
        return new Location(world, x, y, z);
    }

    public void refillMine(boolean isHuman) {
        CuboidRegion region = regions.get(isHuman);
        if (region == null)
            return;

        int level = getMinerLevel(isHuman);
        RandomPattern pattern = createRefillPattern(isHuman, level);

        try (EditSession editSession = Fawe.instance().getWorldEdit().newEditSession(region.getWorld())) {
            editSession.setBlocks((com.sk89q.worldedit.regions.Region) region,
                    (com.sk89q.worldedit.function.pattern.Pattern) pattern);
        } catch (WorldEditException e) {
            e.printStackTrace();
        }
    }

    private int getMinerLevel(boolean isHuman) {
        // This is tricky: we need the level of the "miner" NPC FOR THIS TEAM.
        // We'll iterate the entities and find the one that is a Miner and belongs to
        // this side.
        for (World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                String id = plugin.getNpcManager().getNpcId(entity);
                if ("miner".equals(id)) {
                    boolean npcIsHuman = plugin.getNpcManager().isNpcHuman(entity);
                    if (npcIsHuman == isHuman) {
                        return plugin.getNpcManager().getNpcLevel(entity);
                    }
                }
            }
        }
        return 1; // Default
    }

    private RandomPattern createRefillPattern(boolean isHuman, int level) {
        RandomPattern pattern = new RandomPattern();
        Map<Material, Integer> refillPattern = mineConfig.getSettings(isHuman).getRefillPattern(level);

        if (refillPattern != null && !refillPattern.isEmpty()) {
            for (Map.Entry<Material, Integer> entry : refillPattern.entrySet()) {
                pattern.add(BukkitAdapter.adapt(entry.getKey().createBlockData()), entry.getValue());
            }
        } else {
            // Fallback to default behavior if level or pattern is missing
            pattern.add(BlockTypes.STONE.getDefaultState(), 100);
        }
        return pattern;
    }

    public MineConfig getMineConfig() {
        return mineConfig;
    }
}
