package com.zambranogg.oneblock.managers;

import com.zambranogg.oneblock.OneBlockPlugin;
import org.bukkit.*;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;

public class LevelManager {

    private final OneBlockPlugin plugin;

    private int currentLevel  = 1;
    private int blocksBroken  = 0;
    private int mobsKilled    = 0;
    private int netherBlocksBroken = 0;
    private int netherMobsKilled   = 0;
    private int witherSkeletonsKilled = 0;
    private int blazesKilled          = 0;
    private int piglinsKilled         = 0;

    private boolean witherKilled  = false;
    private boolean dragonKilled  = false;
    private boolean visitedNether = false;
    private boolean visitedEnd    = false;

    // Índice 0 sin uso — niveles 1..11 overworld + 12..20 nether (reservados)
    private final boolean[] levelCompleted = new boolean[21];

    private File dataFile;
    private FileConfiguration dataConfig;

    // ─────────────────────────────────────────
    // METAS DE BLOQUES POR NIVEL (para WorldManager)
    // ─────────────────────────────────────────

    public static final int[] BLOCKS_TO_UNLOCK = {
            0,    // nivel 1  → desde el inicio
            50,   // nivel 2
            150,  // nivel 3
            300,  // nivel 4
            500,  // nivel 5
            800,  // nivel 6
            1200, // nivel 7
            1800, // nivel 8
            2500, // nivel 9
            3500, // nivel 10
            5000  // nivel 11
    };

    public LevelManager(OneBlockPlugin plugin) {
        this.plugin = plugin;
        loadData();
    }

    // ─────────────────────────────────────────
    // CARGA / GUARDADO
    // ─────────────────────────────────────────

    private void loadData() {
        dataFile = new File(plugin.getDataFolder(), "playerdata.yml");
        if (!dataFile.exists()) {
            plugin.getDataFolder().mkdirs();
            try { dataFile.createNewFile(); } catch (IOException e) { e.printStackTrace(); }
        }
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);

        currentLevel  = dataConfig.getInt("level",         1);
        blocksBroken  = dataConfig.getInt("blocksBroken",  0);
        mobsKilled    = dataConfig.getInt("mobsKilled",    0);
        witherKilled  = dataConfig.getBoolean("witherKilled",  false);
        dragonKilled  = dataConfig.getBoolean("dragonKilled",  false);
        visitedNether = dataConfig.getBoolean("visitedNether", false);
        visitedEnd    = dataConfig.getBoolean("visitedEnd",    false);
        netherBlocksBroken    = dataConfig.getInt("netherBlocksBroken",    0);
        netherMobsKilled      = dataConfig.getInt("netherMobsKilled",      0);
        witherSkeletonsKilled = dataConfig.getInt("witherSkeletonsKilled",  0);
        blazesKilled          = dataConfig.getInt("blazesKilled",           0);
        piglinsKilled         = dataConfig.getInt("piglinsKilled",          0);

        for (int i = 1; i <= 20; i++) {
            levelCompleted[i] = dataConfig.getBoolean("levelCompleted." + i, false);
        }
    }

    public void saveData() {
        dataConfig.set("level",         currentLevel);
        dataConfig.set("blocksBroken",  blocksBroken);
        dataConfig.set("mobsKilled",    mobsKilled);
        dataConfig.set("witherKilled",  witherKilled);
        dataConfig.set("dragonKilled",  dragonKilled);
        dataConfig.set("visitedNether", visitedNether);
        dataConfig.set("visitedEnd",    visitedEnd);
        dataConfig.set("netherBlocksBroken",    netherBlocksBroken);
        dataConfig.set("netherMobsKilled",      netherMobsKilled);
        dataConfig.set("witherSkeletonsKilled", witherSkeletonsKilled);
        dataConfig.set("blazesKilled",          blazesKilled);
        dataConfig.set("piglinsKilled",         piglinsKilled);

        for (int i = 1; i <= 20; i++) {
            dataConfig.set("levelCompleted." + i, levelCompleted[i]);
        }
        try { dataConfig.save(dataFile); } catch (IOException e) { e.printStackTrace(); }
    }

    public void resetAll() {
        currentLevel  = 1;
        blocksBroken  = 0;
        mobsKilled    = 0;
        netherBlocksBroken    = 0;
        netherMobsKilled      = 0;
        witherSkeletonsKilled = 0;
        blazesKilled          = 0;
        piglinsKilled         = 0;
        witherKilled  = false;
        dragonKilled  = false;
        visitedNether = false;
        visitedEnd    = false;
        for (int i = 1; i <= 20; i++) levelCompleted[i] = false;
        saveData();
    }

    // ─────────────────────────────────────────
    // LÓGICA DE PROGRESO
    // ─────────────────────────────────────────

    public void incrementBlocks() {
        blocksBroken++;
        saveData();
        checkLevelProgress();
    }

    public void incrementMobs() {
        mobsKilled++;
        saveData();
        checkLevelProgress();
    }

    public void registerWitherKill() {
        witherKilled = true;
        saveData();
        checkLevelProgress();
    }

    public void registerDragonKill() {
        dragonKilled = true;
        saveData();
        checkLevelProgress();
    }

    public void setVisitedNether(boolean value) {
        visitedNether = value;
        saveData();
        checkLevelProgress();
    }

    public void setVisitedEnd(boolean value) {
        visitedEnd = value;
        saveData();
        checkLevelProgress();
    }

    public void incrementNetherBlocks() {
        netherBlocksBroken++;
        saveData();
        checkLevelProgress();
    }

    public void incrementNetherMobs() {
        netherMobsKilled++;
        saveData();
        checkLevelProgress();
    }

    public void incrementWitherSkeletons() {
        witherSkeletonsKilled++;
        saveData();
        checkLevelProgress();
    }

    public void incrementBlazes() {
        blazesKilled++;
        saveData();
        checkLevelProgress();
    }

    public void incrementPiglins() {
        piglinsKilled++;
        saveData();
        checkLevelProgress();
    }

    // ─────────────────────────────────────────
    // VERIFICACIÓN DE MISIONES
    // ─────────────────────────────────────────

    public void checkLevelProgress() {
        if (currentLevel > 20) return;

        boolean completed = switch (currentLevel) {
            // ── OVERWORLD (1–10) ──────────────────────────────────────────
            case 1  -> blocksBroken >= 16;
            case 2  -> hasCraftingTableAndFurnace();
            case 3  -> hasStoneTools();
            case 4  -> blocksBroken >= 64;
            case 5  -> hasFullIronArmor();
            case 6  -> mobsKilled >= 50;
            case 7  -> hasDiamondTools();
            case 8  -> blocksBroken >= 225;
            case 9  -> mobsKilled >= 100;
            case 10 -> visitedNether;

            // ── NETHER (11–20) ────────────────────────────────────────────
            case 11 -> netherBlocksBroken >= 50;
            case 12 -> hasNetheriteTools();
            case 13 -> witherSkeletonsKilled >= 25;
            case 14 -> blazesKilled >= 25;
            case 15 -> hasFullNetheriteArmor();
            case 16 -> hasGhastTears(5);
            case 17 -> piglinsKilled >= 50;
            case 18 -> netherBlocksBroken >= 250;
            case 19 -> witherKilled;
            case 20 -> visitedEnd;

            default -> false;
        };

        if (completed && !levelCompleted[currentLevel]) {
            completeLevel(currentLevel);
        }
    }

    private void completeLevel(int level) {
        levelCompleted[level] = true;
        currentLevel = Math.min(level + 1, 20);
        saveData();

        // Notificar en todos los mundos activos
        notifyAllWorlds(level);

        plugin.getLogger().info("Nivel " + level + " completado. Nivel actual: " + currentLevel);
    }

    private void notifyAllWorlds(int completedLevel) {
        String title    = "§6§l✦ NIVEL " + completedLevel + " COMPLETADO ✦";
        String subtitle;
        if (currentLevel <= 10) {
            subtitle = "§eSiguiente: §f" + getMissionName(currentLevel);
        } else if (currentLevel <= 20) {
            subtitle = "§cSiguiente: §f" + getMissionName(currentLevel);  // ✅ rojo para el Nether
        } else {
            subtitle = "§b¡Has completado todas las misiones!";
        }
        // Notificar overworld
        World overworld = plugin.getWorldManager().getWorld();
        if (overworld != null) {
            for (Player p : overworld.getPlayers()) {
                sendLevelUpNotification(p, title, subtitle, completedLevel);
            }
        }

        // Notificar nether (si ya existe)
        if (plugin.getNetherManager() != null) {
            World nether = plugin.getNetherManager().getWorld();
            if (nether != null) {
                for (Player p : nether.getPlayers()) {
                    sendLevelUpNotification(p, title, subtitle, completedLevel);
                }
            }
        }
    }

    private void sendLevelUpNotification(Player p, String title, String subtitle, int completedLevel) {
        p.sendTitle(title, subtitle, 10, 100, 20);
        p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
        p.sendMessage("§6§l[OneBlock] §r§eNivel §6" + completedLevel + " §ecompleto. "
                + "§7Siguiente: §f" + getMissionName(currentLevel));
    }

    // ─────────────────────────────────────────
    // VERIFICACIONES DE INVENTARIO
    // ─────────────────────────────────────────

    // Busca en overworld Y nether para no perder checks si el jugador está en el Nether
    private Iterable<Player> getAllActivePlayers() {
        java.util.List<Player> players = new java.util.ArrayList<>();

        World overworld = plugin.getWorldManager().getWorld();
        if (overworld != null) players.addAll(overworld.getPlayers());

        if (plugin.getNetherManager() != null) {
            World nether = plugin.getNetherManager().getWorld();
            if (nether != null) players.addAll(nether.getPlayers());
        }

        return players;
    }

    // ── Nivel 2: Mesa de crafteo + horno ─────────────────────
    public boolean hasCraftingTableAndFurnace() {
        for (Player p : getAllActivePlayers()) {
            var inv = p.getInventory();
            if (inv.contains(Material.CRAFTING_TABLE)
                    && inv.contains(Material.FURNACE)) return true;
        }
        return false;
    }

    // ── Nivel 3: Herramientas de piedra completas ─────────────
    public boolean hasStoneTools() {
        for (Player p : getAllActivePlayers()) {
            var inv = p.getInventory();
            if (inv.contains(Material.STONE_PICKAXE)
                    && inv.contains(Material.STONE_AXE)
                    && inv.contains(Material.STONE_SWORD)
                    && inv.contains(Material.STONE_SHOVEL)) return true;
        }
        return false;
    }

    // ── Nivel 5: Armadura completa de hierro equipada ─────────
    public boolean hasFullIronArmor() {
        for (Player p : getAllActivePlayers()) {
            var armor = p.getInventory().getArmorContents();
            // [0]=botas [1]=pantalón [2]=peto [3]=casco
            if (armor[3] != null && armor[3].getType() == Material.IRON_HELMET
                    && armor[2] != null && armor[2].getType() == Material.IRON_CHESTPLATE
                    && armor[1] != null && armor[1].getType() == Material.IRON_LEGGINGS
                    && armor[0] != null && armor[0].getType() == Material.IRON_BOOTS) return true;
        }
        return false;
    }

    // ── Nivel 7: Herramientas de diamante ─────────────────────
    public boolean hasDiamondTools() {
        for (Player p : getAllActivePlayers()) {
            var inv = p.getInventory();
            if (inv.contains(Material.DIAMOND_PICKAXE)
                    || inv.contains(Material.DIAMOND_SWORD)
                    || inv.contains(Material.DIAMOND_AXE)) return true;
        }
        return false;
    }

    // ── Nivel 12: Herramientas de Netherite ───────────────────────────
    public boolean hasNetheriteTools() {
        for (Player p : getAllActivePlayers()) {
            var inv = p.getInventory();
            if (inv.contains(Material.NETHERITE_SWORD)
                    && inv.contains(Material.NETHERITE_PICKAXE)
                    && inv.contains(Material.NETHERITE_AXE)
                    && inv.contains(Material.NETHERITE_SHOVEL)) return true;
        }
        return false;
    }

    // ── Nivel 15: Armadura completa de Netherite equipada ─────────────
    public boolean hasFullNetheriteArmor() {
        for (Player p : getAllActivePlayers()) {
            var armor = p.getInventory().getArmorContents();
            // [0]=botas [1]=pantalón [2]=peto [3]=casco
            if (armor[3] != null && armor[3].getType() == Material.NETHERITE_HELMET
                    && armor[2] != null && armor[2].getType() == Material.NETHERITE_CHESTPLATE
                    && armor[1] != null && armor[1].getType() == Material.NETHERITE_LEGGINGS
                    && armor[0] != null && armor[0].getType() == Material.NETHERITE_BOOTS) return true;
        }
        return false;
    }

    // ── Nivel 16: Lágrimas de Ghast ───────────────────────────────────
    public boolean hasGhastTears(int amount) {
        for (Player p : getAllActivePlayers()) {
            if (p.getInventory().contains(Material.GHAST_TEAR, amount)) return true;
        }
        return false;
    }

    // ─────────────────────────────────────────
    // NOMBRES DE MISIONES
    // ─────────────────────────────────────────

    public String getMissionName(int level) {
        return switch (level) {
            // ── Overworld ──────────────────────────────
            case 1  -> "Rompe 16 bloques";
            case 2  -> "Craftea mesa de trabajo y horno";
            case 3  -> "Consigue herramientas de piedra (pico, hacha, espada y pala)";
            case 4  -> "Rompe 64 bloques";
            case 5  -> "Consigue armadura completa de hierro";
            case 6  -> "Mata 50 mobs hostiles";
            case 7  -> "Consigue herramientas de diamante";
            case 8  -> "Rompe 225 bloques";
            case 9  -> "Mata 100 mobs hostiles";
            case 10 -> "Viaja al Nether";
            // ── Nether ─────────────────────────────────
            case 11 -> "Rompe 50 bloques del OneBlock del Nether";
            case 12 -> "Consigue herramientas de Netherite (espada, hacha, pico y pala)";
            case 13 -> "Mata 25 Wither Skeletons";
            case 14 -> "Mata 25 Blazes";
            case 15 -> "Consigue armadura completa de Netherite";
            case 16 -> "Consigue 5 lágrimas de Ghast";
            case 17 -> "Mata 50 Piglins";
            case 18 -> "Rompe 250 bloques del OneBlock del Nether";
            case 19 -> "Mata al Wither";
            case 20 -> "Viaja al End";
            // ✅ default obligatorio para cubrir cualquier valor fuera de rango
            default -> "§7--- POXIMAMENTE ---";
        };
    }

    public String getProgressBar(int level) {
        return switch (level) {
            case 1  -> "Bloques rotos: §f" + blocksBroken + "§7/16";
            case 4  -> "Bloques rotos: §f" + blocksBroken + "§7/64";
            case 6  -> "Mobs muertos: §f"  + mobsKilled   + "§7/50";
            case 8  -> "Bloques rotos: §f" + blocksBroken + "§7/225";
            case 9  -> "Mobs muertos: §f"  + mobsKilled   + "§7/100";
            case 11 -> "Bloques del Nether: §f" + netherBlocksBroken + "§7/50";
            case 13 -> "Wither Skeletons: §f"   + witherSkeletonsKilled + "§7/25";
            case 14 -> "Blazes muertos: §f"     + blazesKilled + "§7/25";
            case 16 -> "Lágrimas de Ghast: §f"  + (countGhastTears()) + "§7/5";
            case 17 -> "Piglins muertos: §f"    + piglinsKilled + "§7/50";
            case 18 -> "Bloques del Nether: §f" + netherBlocksBroken + "§7/250";
            default -> getMissionName(level);
        };
    }

    // ─────────────────────────────────────────
    // GETTERS
    // ─────────────────────────────────────────

    public int     getCurrentLevel()    { return currentLevel;  }
    public int     getBlocksBroken()    { return blocksBroken;  }
    public int     getMobsKilled()      { return mobsKilled;    }
    public boolean isWitherKilled()     { return witherKilled;  }
    public boolean isDragonKilled()     { return dragonKilled;  }
    public boolean isVisitedNether()    { return visitedNether; }
    public boolean isVisitedEnd()       { return visitedEnd;    }

    public boolean isLevelCompleted(int level) {
        if (level < 1 || level >= levelCompleted.length) return false;
        return levelCompleted[level];
    }
    private int countGhastTears() {
        for (Player p : getAllActivePlayers()) {
            int count = 0;
            for (var item : p.getInventory().getContents()) {
                if (item != null && item.getType() == Material.GHAST_TEAR) {
                    count += item.getAmount();
                }
            }
            if (count > 0) return count;
        }
        return 0;
    }
}
