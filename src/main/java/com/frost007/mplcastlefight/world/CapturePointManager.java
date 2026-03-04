package com.frost007.mplcastlefight.world;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockFormEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.Team;

import com.fastasyncworldedit.core.Fawe;
import com.frost007.mplcastlefight.MPLCastleFight;
import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormat;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormats;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardReader;
import com.sk89q.worldedit.function.mask.BlockTypeMask;
import com.sk89q.worldedit.function.operation.Operation;
import com.sk89q.worldedit.function.operation.Operations;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.session.ClipboardHolder;
import com.sk89q.worldedit.world.World;
import com.sk89q.worldedit.world.block.BlockState;
import com.sk89q.worldedit.world.block.BlockTypes;

public class CapturePointManager implements Listener {
    private final MPLCastleFight plugin;

    private final List<BlockVector3[]> protectedRegions = new ArrayList<>();
    private final List<CapturePoint> capturePoints = new ArrayList<>();
    private BukkitRunnable captureTicker;
    private final String schematicFilename = "capture_point.schem";
    private final Team teamA;
    private final Team teamB;
    private List<Map<String, String>> capturePointNames;

    public CapturePointManager(MPLCastleFight plugin, Team teamA, Team teamB) {
        this.plugin = plugin;
        this.teamA = teamA;
        this.teamB = teamB;
        this.capturePointNames = plugin.pvpConfig.getCapturePointNames();
    }

    public void onWorldCreated() {
        for (CapturePoint capturePoint : capturePoints) {
            capturePoint.createBossBar();
        }
    }

    public void generateAndPastePoints(org.bukkit.World bukkitWorld, BlockVector3 teamALoc, BlockVector3 teamBLoc) {
        protectedRegions.clear();
        capturePoints.clear(); // сброс старых точек

        World weWorld = BukkitAdapter.adapt(bukkitWorld);
        List<Location> locations = generateCapturePoints(bukkitWorld, teamALoc, teamBLoc);

        for (int i = 0; i < locations.size(); i++) {
            Location loc = locations.get(i);
            BlockVector3 pastePos = BlockVector3.at(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
            BlockVector3[] bounds = pasteSchematic(weWorld, pastePos);
            if (bounds != null) {
                protectedRegions.add(bounds);

                // Вычисляем центр зоны (среднее между min и max)
                BlockVector3 min = bounds[0];
                BlockVector3 max = bounds[1];
                Location center = new Location(
                        bukkitWorld,
                        (min.x() + max.x()) / 2.0,
                        (min.y() + max.y()) / 2.0,
                        (min.z() + max.z()) / 2.0
                );

                // Получаем имя точки захвата, если индекс меньше размера списка
                Map<String, String> pointNameMap = null;
                if (i < capturePointNames.size()) {
                    pointNameMap = capturePointNames.get(i);
                } else {
                    // Если точек больше, чем заданных имён, используем последнее имя
                    pointNameMap = capturePointNames.get(Math.min(i, capturePointNames.size() - 1));
                }

                capturePoints.add(new CapturePoint(bounds, center, pointNameMap));
                Bukkit.getLogger().info("Вставлена точка захвата: " + pastePos + " с именем: " + (pointNameMap != null ? pointNameMap.get("name") : "без имени"));
            }
        }

    }

    // ======================
    // ГЕНЕРАЦИЯ ПОЗИЦИЙ
    // ======================

    private List<Location> generateCapturePoints(org.bukkit.World world, BlockVector3 teamALoc, BlockVector3 teamBLoc) {
        List<Location> points = new ArrayList<>();
        
        // Point at coordinates 0,0
        Location center = getSurfaceLocation(world, 0.0, 0.0);
        points.add(center);

        Location teamAPointPositiveZ = getSurfaceLocation(world, 150, 100);
        Location teamAPointNegativeZ = getSurfaceLocation(world, 150, -100);
        Location teamBPointPositiveZ = getSurfaceLocation(world, -150, 100);
        Location teamBPointNegativeZ = getSurfaceLocation(world, -150, -100);
        points.add(teamAPointPositiveZ);
        points.add(teamAPointNegativeZ);
        points.add(teamBPointPositiveZ);
        points.add(teamBPointNegativeZ);
        
        return points;
    }

    private Location getSurfaceLocation(org.bukkit.World world, double rawX, double rawZ) {
        int blockX = (int) Math.floor(rawX);
        int blockZ = (int) Math.floor(rawZ);
        return new Location(world, blockX, 1, blockZ);
    }

    // ======================
    // ВСТАВКА СХЕМЫ
    // ======================

    private BlockVector3[] pasteSchematic(World world, BlockVector3 pasteLocation) {
        File clipboardDir = new File(Bukkit.getServer().getPluginManager()
                .getPlugin("WorldEdit").getDataFolder(), "schematics");
        File file = new File(clipboardDir, schematicFilename);

        if (!file.exists()) {
            Bukkit.getLogger().warning("Schematic not found: " + file.getAbsolutePath());
            return null;
        }

        ClipboardFormat format = ClipboardFormats.findByFile(file);
        if (format == null) {
            Bukkit.getLogger().warning("Unknown schematic format: " + schematicFilename);
            return null;
        }

        try (ClipboardReader reader = format.getReader(new FileInputStream(file))) {
            Clipboard clipboard = reader.read();

            try (EditSession editSession = Fawe.instance().getWorldEdit().newEditSession(world)) {
                Operation operation = new ClipboardHolder(clipboard)
                        .createPaste(editSession)
                        .to(pasteLocation)
                        .build();
                Operations.complete(operation);
            }

            // Рассчитываем реальные границы в мире
            BlockVector3 min = clipboard.getMinimumPoint();
            BlockVector3 max = clipboard.getMaximumPoint();
            BlockVector3 origin = clipboard.getOrigin();

            BlockVector3 offset = BlockVector3.at(
                    min.x() - origin.x(),
                    min.y() - origin.y(),
                    min.z() - origin.z()
            );

            BlockVector3 worldMin = pasteLocation.add(offset);
            BlockVector3 worldMax = pasteLocation.add(max.subtract(origin));

            BlockVector3 finalMin = BlockVector3.at(
                    Math.min(worldMin.x(), worldMax.x()),
                    Math.min(worldMin.y(), worldMax.y()),
                    Math.min(worldMin.z(), worldMax.z())
            );
            BlockVector3 finalMax = BlockVector3.at(
                    Math.max(worldMin.x(), worldMax.x()),
                    Math.max(worldMin.y(), worldMax.y()),
                    Math.max(worldMin.z(), worldMax.z())
            );

            return new BlockVector3[]{finalMin, finalMax};

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private void recolorCapturePoint(CapturePoint point, Team owner) {
        World we = BukkitAdapter.adapt(point.center.getWorld());
        BlockVector3 min = point.bounds[0];
        BlockVector3 max = point.bounds[1];

        CuboidRegion region = new CuboidRegion(min, max);

        try (EditSession editSession = Fawe.instance().getWorldEdit().newEditSession(we)) {
            // === ЗАМЕНА ВСЕЙ ШЕРСТИ НА БЕЛУЮ ===
            BlockTypeMask woolMask = new BlockTypeMask(editSession,
                    BlockTypes.WHITE_WOOL,
                    BlockTypes.ORANGE_WOOL,
                    BlockTypes.MAGENTA_WOOL,
                    BlockTypes.LIGHT_BLUE_WOOL,
                    BlockTypes.YELLOW_WOOL,
                    BlockTypes.LIME_WOOL,
                    BlockTypes.PINK_WOOL,
                    BlockTypes.GRAY_WOOL,
                    BlockTypes.LIGHT_GRAY_WOOL,
                    BlockTypes.CYAN_WOOL,
                    BlockTypes.PURPLE_WOOL,
                    BlockTypes.BLUE_WOOL,
                    BlockTypes.BROWN_WOOL,
                    BlockTypes.GREEN_WOOL,
                    BlockTypes.RED_WOOL,
                    BlockTypes.BLACK_WOOL
            );
            BlockState woolPattern = getWoolPattern(owner);
            editSession.replaceBlocks(region, woolMask, woolPattern);

            // === ЗАМЕНА ВСЕГО БЕТОНА НА БЕЛЫЙ ===
            BlockTypeMask concreteMask = new BlockTypeMask(editSession,
                    BlockTypes.WHITE_CONCRETE,
                    BlockTypes.ORANGE_CONCRETE,
                    BlockTypes.MAGENTA_CONCRETE,
                    BlockTypes.LIGHT_BLUE_CONCRETE,
                    BlockTypes.YELLOW_CONCRETE,
                    BlockTypes.LIME_CONCRETE,
                    BlockTypes.PINK_CONCRETE,
                    BlockTypes.GRAY_CONCRETE,
                    BlockTypes.LIGHT_GRAY_CONCRETE,
                    BlockTypes.CYAN_CONCRETE,
                    BlockTypes.PURPLE_CONCRETE,
                    BlockTypes.BLUE_CONCRETE,
                    BlockTypes.BROWN_CONCRETE,
                    BlockTypes.GREEN_CONCRETE,
                    BlockTypes.RED_CONCRETE,
                    BlockTypes.BLACK_CONCRETE
            );
            BlockState concretePattern = getConcretePattern(owner);
            editSession.replaceBlocks(region, concreteMask, concretePattern);

            // === ЗАМЕНА ВСЕГО СУХОГО БЕТОНА НА БЕЛЫЙ ===
            BlockTypeMask concretePowderMask = new BlockTypeMask(editSession,
                    BlockTypes.WHITE_CONCRETE_POWDER,
                    BlockTypes.ORANGE_CONCRETE_POWDER,
                    BlockTypes.MAGENTA_CONCRETE_POWDER,
                    BlockTypes.LIGHT_BLUE_CONCRETE_POWDER,
                    BlockTypes.YELLOW_CONCRETE_POWDER,
                    BlockTypes.LIME_CONCRETE_POWDER,
                    BlockTypes.PINK_CONCRETE_POWDER,
                    BlockTypes.GRAY_CONCRETE_POWDER,
                    BlockTypes.LIGHT_GRAY_CONCRETE_POWDER,
                    BlockTypes.CYAN_CONCRETE_POWDER,
                    BlockTypes.PURPLE_CONCRETE_POWDER,
                    BlockTypes.BLUE_CONCRETE_POWDER,
                    BlockTypes.BROWN_CONCRETE_POWDER,
                    BlockTypes.GREEN_CONCRETE_POWDER,
                    BlockTypes.RED_CONCRETE_POWDER,
                    BlockTypes.BLACK_CONCRETE_POWDER
            );
            BlockState concretePowderPattern = getConcretePowderPattern(owner);
            editSession.replaceBlocks(region, concretePowderMask, concretePowderPattern);
            Operations.completeBlindly(editSession.commit());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private BlockState getWoolPattern(Team owner) {
        // Создаем целевой блок (паттерн)
        if (owner == teamA) {
            return BlockTypes.BLUE_WOOL.getDefaultState(); // или любой другой цвет
        } else if (owner == teamB) {
            return BlockTypes.RED_WOOL.getDefaultState(); // или любой другой цвет
        }
        return BlockTypes.WHITE_WOOL.getDefaultState(); // или любой другой цвет
    }

    private BlockState getConcretePattern(Team owner) {
        // Создаем целевой блок (паттерн)
        if (owner == teamA) {
            return BlockTypes.BLUE_CONCRETE.getDefaultState(); // или любой другой цвет
        } else if (owner == teamB) {
            return BlockTypes.RED_CONCRETE.getDefaultState(); // или любой другой цвет
        }
        return BlockTypes.WHITE_CONCRETE.getDefaultState(); // или любой другой цвет
    }

    private BlockState getConcretePowderPattern(Team owner) {
        // Создаем целевой блок (паттерн)
        if (owner == teamA) {
            return BlockTypes.BLUE_CONCRETE_POWDER.getDefaultState(); // или любой другой цвет
        } else if (owner == teamB) {
            return BlockTypes.RED_CONCRETE_POWDER.getDefaultState(); // или любой другой цвет
        }
        return BlockTypes.WHITE_CONCRETE_POWDER.getDefaultState(); // или любой другой цвет
    }

    // ===== ЗАЩИТА ОТ ИЗМЕНЕНИЙ =====

    @EventHandler
    public void onBlockForm(BlockFormEvent event) {
        Material newType = event.getNewState().getType();

        // Проверяем, формируется ли обсидиан или стон (лавакаст)
        if (newType != Material.OBSIDIAN && newType != Material.STONE && newType != Material.COBBLESTONE && newType != Material.WITHER_SKELETON_SKULL) {
            return; // Не нас интересует
        }

        // Если эта позиция в защищённой зоне — отменяем формирование
        if (isInsideProtectedRegion(event.getNewState().getLocation())) {
            event.setCancelled(true);
            return;
        }
    }

    List<Material> ALLOW_BLOCKS = List.of(
        Material.COBWEB, Material.TNT, Material.RAIL, Material.ACTIVATOR_RAIL,
        Material.DETECTOR_RAIL, Material.POWERED_RAIL
    );

    @EventHandler
    public void onEntityExplode(EntityExplodeEvent event) {
        // Сохраняем список блоков, которые должны быть разрушены
        List<Block> blocksToKeep = new ArrayList<>();
        
        for (Block block : event.blockList()) {
            if (isInsideProtectedRegion(block.getLocation())) {
                Material blockType = block.getType();
                // Allow TNT to explode in protected regions
                if (!ALLOW_BLOCKS.contains(blockType)) {
                    blocksToKeep.add(block); // Запоминаем, какие блоки НЕ надо разрушать
                }
            }
        }
        
        // Удаляем эти блоки из списка разрушаемых — взрыв останется, но блоки не пострадают
        event.blockList().removeAll(blocksToKeep);
        
        // Урон игрокам — остаётся! ✅
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent e) {
        if (isInsideProtectedRegion(e.getBlock().getLocation())) {
            Material blockType = e.getBlock().getType();
            // Allow breaking specific blocks in protected regions
            if (!ALLOW_BLOCKS.contains(blockType)) {
                e.setCancelled(true);
                e.getPlayer().sendMessage("§cЭта зона защищена!");
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent e) {
        if (isInsideProtectedRegion(e.getBlock().getLocation())) {
            Material blockType = e.getBlock().getType();
            // Allow placing specific blocks in protected regions
            if (!ALLOW_BLOCKS.contains(blockType)) {
                e.setCancelled(true);
                e.getPlayer().sendMessage("§cЭта зона защищена!");
            }
        }
    }



    public boolean isInsideProtectedRegion(Location loc) {
        BlockVector3 pos = BlockVector3.at(loc.getBlockX(), 0, loc.getBlockZ());
        for (BlockVector3[] region : protectedRegions) {
            if (pos.x() >= region[0].x() && pos.x() <= region[1].x() &&
                    pos.z() >= region[0].z() && pos.z() <= region[1].z()) {
                return true;
            }
        }
        return false;
    }

    private Team getPlayerTeam(Player player) {
        if (teamA != null && teamA.hasPlayer(player)) {
            return teamA;
        }
        if (teamB != null && teamB.hasPlayer(player)) {
            return teamB;
        }
        return null; // не в команде
    }

    // ===== ЗАПУСК ТАЙМЕРА =====
    public void startCaptureTicker() {
        if (captureTicker != null) captureTicker.cancel();

        captureTicker = new BukkitRunnable() {
            @Override
            public void run() {
                if (plugin.pvpConfig.activationDelay() < plugin.getGame().getTimeNow()) {
                    updateCaptureStates();
                }
            }
        };
        captureTicker.runTaskTimer(MPLCastleFight.getInstance(), 100L, 20L); // каждую секунду
        lastPassiveIncomeTime = System.currentTimeMillis();
    }

    private void updateBossBarVisibility(CapturePoint point) {
        if (point.bossBar == null) return;
        point.bossBar.removeAll(); // сначала убираем у всех

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!player.getWorld().getName().equalsIgnoreCase(point.center.getWorld().getName())) continue;
            if (player.getLocation().distanceSquared(point.center) <= 30 * 30) {
                point.bossBar.addPlayer(player);
            }
        }
    }

    private void updateCaptureStates() {
        for (CapturePoint point : capturePoints) {
            Set<Team> teamsInZone = getTeamsInZone(point.bounds);
            teamsInZone.removeIf(Objects::isNull);

            boolean hasTeamAPlayers = teamsInZone.contains(teamA);
            boolean hasTeamBPlayers = teamsInZone.contains(teamB);
            boolean conflict = hasTeamAPlayers && hasTeamBPlayers;
            boolean empty = !hasTeamAPlayers && !hasTeamBPlayers;

            if (point.getOwnerTeam() == null) {
                // === НЕЙТРАЛЬНАЯ ===
                if (empty) {
                    // Никого значит сбрасываем
                    point.neutralProgress = 0;
                } else if (hasTeamAPlayers) {
                    // Захват игроками
                    point.neutralProgress += 20;
                    if (point.neutralProgress >= 300) {
                        point.setOwnerTeam(teamA);
                        point.neutralProgress = 0;
                        Bukkit.broadcastMessage("§b" + plugin.getGame().getTeamNamesManager().getTeamAName() + " захватили " + point.getName() + "!");
                        recolorCapturePoint(point, teamA); // ← ДОБАВЬ ЭТО
                    }
                } else if (hasTeamBPlayers) {
                    // Захват монстрами
                    point.neutralProgress += 20;
                    if (point.neutralProgress >= 300) {
                        point.setOwnerTeam(teamB);
                        point.neutralProgress = 0;
                        Bukkit.broadcastMessage("§c" + plugin.getGame().getTeamNamesManager().getTeamBName() + " захватили " + point.getName() + "!");
                        recolorCapturePoint(point, teamB); // ← ДОБАВЬ ЭТО
                    }
                }
            } else {
                // === ЗАХВАЧЕНА ===
                if (empty || conflict) {
                    // Сброс прогресса перезахвата, но владение остаётся!
                    point.neutralProgress = 0;
                } else if (point.getOwnerTeam().equals(teamA)) {
                    if (hasTeamAPlayers) {
                        // Свои — сброс прогресса
                        point.neutralProgress = 0;
                    } else if (hasTeamBPlayers) {
                        // Монстры атакуют
                        point.neutralProgress += 20;
                        if (point.neutralProgress >= 300) {
                            point.setOwnerTeam(null);
                            point.neutralProgress = 0;
                            Bukkit.broadcastMessage("§e" + point.getName() + " освобождена от " + plugin.getGame().getTeamNamesManager().getTeamANameGenitive() + "!");
                            recolorCapturePoint(point, null); // null = нейтральная → белый
                        }
                    }
                } else if (point.getOwnerTeam().equals(teamB)) {
                    if (hasTeamBPlayers) {
                        point.neutralProgress = 0;
                    } else if (hasTeamAPlayers) {
                        point.neutralProgress += 20;
                        if (point.neutralProgress >= 300) {
                            point.setOwnerTeam(null);
                            point.neutralProgress = 0;
                            Bukkit.broadcastMessage("§e" + point.getName() + " освобождена от " + plugin.getGame().getTeamNamesManager().getTeamBNameGenitive() + "!");
                            recolorCapturePoint(point, null); // null = нейтральная → белый
                        }
                    }
                }
            }

            // Обновляем отображение
            updatePointDisplay(point, hasTeamAPlayers, hasTeamBPlayers, empty, conflict);
            updateBossBarVisibility(point);
            checkCapturePointPayout(point);
            if (plugin.getGame().getState().isIngame()) {
                payBothTeamsPassiveIncome();
            }
        }
    }

    private void checkCapturePointPayout(CapturePoint point) {
        Team owner = point.getOwnerTeam();
        if (owner == null) return;
        long now = System.currentTimeMillis();
        int intervalSeconds = plugin.pvpConfig.incomeInterval();
        long elapsedMs = now - point.getCapturingTime();
        if (elapsedMs >= intervalSeconds * 1000L) {
            // Выплатить монеты всем онлайн-игрокам команды
            payTeamMembers(owner);

            // Обновить время последней выплаты
            point.resetCapturingTime();
        }
    }

    // Переменная для отслеживания времени последней пассивной выплаты
    private long lastPassiveIncomeTime = System.currentTimeMillis();

    /**
     * Выплачивает доход обеим командам, как если бы каждая из них контролировала одну точку
     */
    public void payBothTeamsPassiveIncome() {
        int intervalSeconds = plugin.pvpConfig.incomeInterval();
        
        // Проверяем, прошло ли достаточно времени с последней выплаты
        if (System.currentTimeMillis() - lastPassiveIncomeTime >= intervalSeconds * 1000L) {
            // Выплачиваем доход для обеих команд
            passivePayTeamMembers(teamA);
            passivePayTeamMembers(teamB);
            
            // Обновляем время последней выплаты
            lastPassiveIncomeTime = System.currentTimeMillis();
        }
    }

    private void passivePayTeamMembers(Team team) {
        // Проверяем, что команда существует перед выплатой
        if (team == null) return;
        
        int emeraldAmount = plugin.pvpConfig.emeraldIncomeAmount();
        int rubyAmount = plugin.pvpConfig.rubyIncomeAmount();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (team.hasPlayer(player)) {
                // Проверяем, находится ли игрок на своей базе
                if (isPlayerOnBase(player, team)) {
                    plugin.economy.addEmeralds(player, emeraldAmount);
                    plugin.economy.addRuby(player, rubyAmount);
                }
            }
        }
    }
    
    /**
     * Проверяет, находится ли игрок на своей базе
     * @param player Игрок для проверки
     * @param playerTeam Команда игрока
     * @return true, если игрок находится на своей базе
     */
    private boolean isPlayerOnBase(Player player, Team playerTeam) {
        if (player.getGameMode() == GameMode.SPECTATOR) return true;
        Location playerLocation = player.getLocation();
        GameWorld gameWorld = plugin.getGame().getWorld();
        
        // Получаем спавн нужной команды
        Location baseLocation = null;
        if (playerTeam == teamA) {
            baseLocation = gameWorld.getTeamASpawn();
        } else if (playerTeam == teamB) {
            baseLocation = gameWorld.getTeamBSpawn();
        }
        
        // Если база не определена, считаем что игрок не на базе
        if (baseLocation == null) {
            return false;
        }
        
        // Проверяем, находится ли игрок в пределах 50 блоков от своей базы
        // Это определяет радиус "на базе"
        if (!playerLocation.getWorld().getName().equalsIgnoreCase(baseLocation.getWorld().getName())) {
            if (player.getGameMode() == GameMode.SPECTATOR) {
                return true;
            }
            return false;
        }
        double distanceSquared = playerLocation.distanceSquared(baseLocation);
        double baseRadius = 70.0; // Радиус базы в блоках
        
        return distanceSquared <= (baseRadius * baseRadius);
    }

    private void payTeamMembers(Team team) {
        // Проверяем, что команда существует перед выплатой
        if (team == null) return;
        
        int emeraldAmount = plugin.pvpConfig.emeraldIncomeAmount();
        int rubyAmount = plugin.pvpConfig.rubyIncomeAmount();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (team.hasPlayer(player)) {
                plugin.economy.addEmeralds(player, emeraldAmount);
                plugin.economy.addRuby(player, rubyAmount);
            }
        }
    }

    private void updatePointDisplay(CapturePoint point, boolean hasPlayers, boolean hasMonsters, boolean empty, boolean conflict) {
        if (point.bossBar == null) return;
        String text;
        BarColor color;
        double progress = 0.0;

        if (point.getOwnerTeam() != null) {
            if (point.getOwnerTeam().equals(teamA)) {
                if (hasMonsters && !hasPlayers) {
                    // teamB отбирают
                    int secLeft = 15 - (point.neutralProgress / 20);
                    text = "§4" + plugin.getGame().getTeamNamesManager().getTeamBName() + " отбирают " + point.getName() + ": " + Math.max(0, secLeft) + "/15";
                    color = BarColor.YELLOW;
                    progress = 1.0 - (double) point.neutralProgress / 300.0;
                } else {
                    text = "§bЗахвачена: " + plugin.getGame().getTeamNamesManager().getTeamANameNominative();
                    color = BarColor.BLUE;
                    progress = 1.0;
                }
            } else {
                if (hasPlayers && !hasMonsters) {
                    // teamA отбирают
                    int secLeft = 15 - (point.neutralProgress / 20);
                    text = "§b" + plugin.getGame().getTeamNamesManager().getTeamANameNominative() + " отбирают " + point.getName() + ": " + Math.max(0, secLeft) + "/15";
                    color = BarColor.YELLOW;
                    progress = 1.0 - (double) point.neutralProgress / 300.0;
                } else {
                    text = "§cЗахвачена: " + plugin.getGame().getTeamNamesManager().getTeamBNameNominative();
                    color = BarColor.RED;
                    progress = 1.0;
                }
            }
        } else {
            // Нейтральная
            if (empty || conflict) {
                text = "§f" + point.getName();
                color = BarColor.WHITE;
                progress = 0.0;
            } else if (hasPlayers) {
                int sec = point.neutralProgress / 20;
                text = "§9Захват " + point.getName() + " " + plugin.getGame().getTeamNamesManager().getTeamANameInstrumental() + ": " + sec + "/15";
                color = BarColor.BLUE;
                progress = (double) point.neutralProgress / 300.0;
            } else { // hasMonsters
                int sec = point.neutralProgress / 20;
                text = "§4Захват " + point.getName() + " " + plugin.getGame().getTeamNamesManager().getTeamBNameInstrumental() + ": " + sec + "/15";
                color = BarColor.RED;
                progress = (double) point.neutralProgress / 300.0;
            }
        }

        point.bossBar.setTitle(text);
        point.bossBar.setColor(color);
        point.bossBar.setProgress(progress);
    }

    private Set<Team> getTeamsInZone(BlockVector3[] bounds) {
        Set<Team> teams = new HashSet<>();
        BlockVector3 min = bounds[0];
        BlockVector3 max = bounds[1];

        // Уменьшаем область проверки на 3 блока с каждой стороны
        int offset = 5;
        int minX = min.x() + offset;
        int maxX = max.x() - offset;
        int minZ = min.z() + offset;
        int maxZ = max.z() - offset;

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getGameMode() == GameMode.SPECTATOR) {
                continue;
            }
            Location loc = player.getLocation();
            int x = loc.getBlockX();
            int z = loc.getBlockZ();

            if (x >= minX && x <= maxX &&
                    z >= minZ && z <= maxZ) {

                Team team = getPlayerTeam(player);
                if (team != null) {
                    teams.add(team);
                }
            }
        }
        return teams;
    }

    public static class CapturePoint {
        public final BlockVector3[] bounds;

        private Team owner = null;          // null = нейтральная
        public int neutralProgress = 0;    // 0..300 — сколько секунд идёт освобождение
        private long capturingTime;

        public BossBar bossBar;
        public Location center;
        public Map<String, String> nameMap; // Карта с именем точки и её формами склонения

        public CapturePoint(BlockVector3[] bounds, Location center) {
            this.bounds = bounds;
            this.center = center;
            this.nameMap = null;
        }

        public CapturePoint(BlockVector3[] bounds, Location center, Map<String, String> nameMap) {
            this.bounds = bounds;
            this.center = center;
            this.nameMap = nameMap;
        }

        public void setOwnerTeam(Team team) {
            owner = team;
            capturingTime = System.currentTimeMillis();
        }

        public void resetCapturingTime() {
            capturingTime = System.currentTimeMillis();
        }

        public Team getOwnerTeam() {
            return owner;
        }

        public long getCapturingTime() {
            return capturingTime;
        }

        public String getName() {
            if (nameMap != null && nameMap.containsKey("name")) {
                return nameMap.get("name");
            }
            return "Точка"; // стандартное имя, если не задано
        }

        private void createBossBar() {
            bossBar = Bukkit.createBossBar(getName(), BarColor.WHITE, BarStyle.SOLID);
        }

        public void destroy() {
            if (bossBar != null) bossBar.removeAll();
        }
    }

    /**
     * Получает строку с информацией о таймерах выплат точек
     *
     * @return строка с таймерами выплат
     */
    public String getCapturePointsTimerInfo() {
        StringBuilder sb = new StringBuilder();
        int intervalSeconds = plugin.pvpConfig.incomeInterval();

        for (int i = 0; i < capturePoints.size(); i++) {
            CapturePoint point = capturePoints.get(i);
            Team owner = point.getOwnerTeam();

            if (owner == null) {
                // Точка нейтральная - показываем 0 белым цветом
                sb.append(ChatColor.WHITE).append(0);
            } else {
                // Точка захвачена командой - показываем время до выплаты и покрасим в цвет команды
                long now = System.currentTimeMillis();
                long elapsedMs = now - point.getCapturingTime();
                int secondsUntilPayout = (int) Math.max(0, intervalSeconds - (elapsedMs / 1000));

                if (owner.equals(teamA)) {
                    // Команда A (обычно синяя)
                    sb.append(ChatColor.BLUE).append(secondsUntilPayout);
                } else if (owner.equals(teamB)) {
                    // Команда B (обычно красная)
                    sb.append(ChatColor.RED).append(secondsUntilPayout);
                } else {
                    // Неизвестная команда - белый цвет
                    sb.append(ChatColor.WHITE).append(secondsUntilPayout);
                }
            }
            sb.append("\u2691");

            // Добавляем пробел между таймерами, кроме последнего
            if (i < capturePoints.size() - 1) {
                sb.append(" ");
            }
        }

        return sb.toString();
    }
}