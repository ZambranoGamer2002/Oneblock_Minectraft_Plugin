package com.zambranogg.oneblock.managers;

import com.zambranogg.oneblock.OneBlockPlugin;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import com.zambranogg.oneblock.VoidNetherGenerator;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class NetherManager {

    private final OneBlockPlugin plugin;
    private World netherWorld;
    private final Random random = new Random();

    public static final int BLOCK_X = 0;
    public static final int BLOCK_Y = 64;
    public static final int BLOCK_Z = 0;

    // Posición actual del cofre — cambia cada spawn
    private int chestX = 0;
    private int chestY = BLOCK_Y;
    private int chestZ = 0;

    public NetherManager(OneBlockPlugin plugin) {
        this.plugin = plugin;
    }

    // ─────────────────────────────────────────
    // SETUP
    // ─────────────────────────────────────────

    public void setupWorld() {
        WorldCreator creator = new WorldCreator("oneblock_nether");
        creator.environment(World.Environment.NETHER);
        creator.generateStructures(false);
        creator.generator(new VoidNetherGenerator());

        netherWorld = Bukkit.createWorld(creator);
        if (netherWorld == null) {
            plugin.getLogger().severe("¡No se pudo crear oneblock_nether!");
            return;
        }

        netherWorld.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
        netherWorld.setGameRule(GameRule.DO_WEATHER_CYCLE,  false);
        netherWorld.setGameRule(GameRule.MOB_GRIEFING,      false);
        netherWorld.setGameRule(GameRule.KEEP_INVENTORY,    true);

        netherWorld.loadChunk(BLOCK_X >> 4, BLOCK_Z >> 4, true);

        cleanOrphanChests();
        placeOneBlock();
        netherWorld.setSpawnLocation(BLOCK_X, BLOCK_Y + 1, BLOCK_Z);

        // ✅ Sin cofre al inicio — aparece después de 3 minutos
        startChestCycle();

        plugin.getLogger().info("oneblock_nether cargado correctamente.");
    }

    // ─────────────────────────────────────────
    // CICLO DEL COFRE
    // ─────────────────────────────────────────

    private void startChestCycle() {
        // ✅ Primera aparición: 3 minutos después de iniciar
        new BukkitRunnable() {
            @Override
            public void run() {
                spawnRandomChest(); // Se ubica UNA sola vez
                scheduleNextRefresh();
            }
        }.runTaskLater(plugin, 20L * 60 * 3);
    }

    private void scheduleNextRefresh() {
        long interval = 20L * 60 * (5 + random.nextInt(3)); // 5, 6 o 7 minutos

        new BukkitRunnable() {
            @Override
            public void run() {
                if (netherWorld == null) return;

                Block b = netherWorld.getBlockAt(chestX, chestY, chestZ);

                // ✅ Si fue roto, lo restaura en el mismo lugar
                if (b.getType() != Material.CHEST) {
                    netherWorld.getBlockAt(chestX, chestY - 1, chestZ)
                            .setType(Material.NETHERRACK);
                    b.setType(Material.CHEST);
                }

                // ✅ Solo renueva el loot — posición no cambia
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    Block fresh = netherWorld.getBlockAt(chestX, chestY, chestZ);
                    if (!(fresh.getState() instanceof Chest c)) return;
                    c.getBlockInventory().clear();
                    fillNetherChest(c.getBlockInventory());

                    for (Player p : netherWorld.getPlayers()) {
                        p.sendTitle(
                                "§c§l🔥 ¡Loot del Nether renovado!",
                                "§eCoords: §f(" + chestX + ", " + chestY + ", " + chestZ + ")",
                                10, 80, 20
                        );
                        p.playSound(p.getLocation(), Sound.BLOCK_CHEST_OPEN, 1f, 1f);
                    }
                }, 2L);

                scheduleNextRefresh(); // ✅ Siguiente ciclo
            }
        }.runTaskLater(plugin, interval);
    }

    private void spawnRandomChest() {
        if (netherWorld == null) return;

        int distance = 15 + random.nextInt(26); // 15–40 bloques
        double angle = random.nextDouble() * 2 * Math.PI;

        chestX = (int) (BLOCK_X + distance * Math.cos(angle));
        chestY = BLOCK_Y;
        chestZ = (int) (BLOCK_Z + distance * Math.sin(angle));

        Block base  = netherWorld.getBlockAt(chestX, chestY - 1, chestZ);
        Block chest = netherWorld.getBlockAt(chestX, chestY,     chestZ);

        if (base.getType()  == Material.AIR) base.setType(Material.NETHERRACK);
        chest.setType(Material.CHEST);

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Block fresh = netherWorld.getBlockAt(chestX, chestY, chestZ);
            if (!(fresh.getState() instanceof Chest c)) return;
            c.getBlockInventory().clear();
            fillNetherChest(c.getBlockInventory());

            for (Player p : netherWorld.getPlayers()) {
                p.sendTitle(
                        "§c§l🔥 ¡El cofre del Nether ha aparecido!",
                        "§eCoords: §f(" + chestX + ", " + chestY + ", " + chestZ + ")",
                        10, 100, 20
                );
                p.sendMessage("§c§l[OneBlock] §r§cCofre en: §f("
                        + chestX + ", " + chestY + ", " + chestZ + ")");
                p.playSound(p.getLocation(), Sound.BLOCK_CHEST_OPEN, 1f, 0.8f);
            }
        }, 2L);
    }


    private void fillNetherChest(Inventory inv) {
        List<ItemStack> pool = getNetherLootPool();
        int itemCount = 4 + random.nextInt(4); // 4–7 items

        for (int i = 0; i < itemCount; i++) {
            ItemStack item = pool.get(random.nextInt(pool.size()));
            int slot = random.nextInt(inv.getSize());
            if (inv.getItem(slot) == null) {
                inv.setItem(slot, item.clone());
            }
        }
    }

    private List<ItemStack> getNetherLootPool() {
        int level = plugin.getLevelManager().getCurrentLevel();
        List<ItemStack> pool = new ArrayList<>();

        // ── Base siempre disponible ───────────────────────────────────
        pool.add(new ItemStack(Material.GOLD_INGOT,       4 + random.nextInt(4)));
        pool.add(new ItemStack(Material.GOLD_NUGGET,      8 + random.nextInt(8)));
        pool.add(new ItemStack(Material.NETHER_WART,      4 + random.nextInt(4)));
        pool.add(new ItemStack(Material.BLAZE_ROD,        1 + random.nextInt(2)));
        pool.add(new ItemStack(Material.MAGMA_CREAM,      2 + random.nextInt(3)));
        pool.add(new ItemStack(Material.GLOWSTONE_DUST,   4 + random.nextInt(4)));
        pool.add(new ItemStack(Material.OBSIDIAN,         4 + random.nextInt(3)));
        pool.add(new ItemStack(Material.CRYING_OBSIDIAN,  1 + random.nextInt(2)));

        if (random.nextInt(100) < 25) {
            pool.add(new ItemStack(Material.LAVA_BUCKET, 1));
        }

        // ── Nivel 12+ ────────────────────────────────────────────────
        if (level >= 12) {
            pool.add(new ItemStack(Material.GOLD_BLOCK,            1));
            pool.add(new ItemStack(Material.NETHERITE_SCRAP,       1));
            pool.add(new ItemStack(Material.GILDED_BLACKSTONE,     2));
            pool.add(new ItemStack(Material.PIGLIN_BANNER_PATTERN, 1));
        }

        // ── Nivel 15+ ────────────────────────────────────────────────
        if (level >= 15) {
            pool.add(new ItemStack(Material.NETHERITE_INGOT,  1));
            pool.add(new ItemStack(Material.ANCIENT_DEBRIS,   1));
        }

        // ── Nivel 17+ ────────────────────────────────────────────────
        if (level >= 17) {
            pool.add(new ItemStack(Material.NETHERITE_INGOT,       1 + random.nextInt(2)));
            pool.add(new ItemStack(Material.ANCIENT_DEBRIS,        1 + random.nextInt(2)));
            pool.add(new ItemStack(Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE, 1));
        }

        return pool;
    }

    // ─────────────────────────────────────────
    // ONEBLOCK
    // ─────────────────────────────────────────

    public void placeOneBlock() {
        if (netherWorld == null) return;
        netherWorld.getBlockAt(BLOCK_X, BLOCK_Y, BLOCK_Z).setType(Material.NETHERRACK);
    }

    public void regenerateBlock() {
        if (netherWorld == null) return;
        Block block = netherWorld.getBlockAt(BLOCK_X, BLOCK_Y, BLOCK_Z);
        if (block.getType() == Material.AIR) {
            block.setType(getNetherBlock());
            spawnNetherMob();
        }
    }

    public void regenerateOneBlock(World world) {
        regenerateBlock();
    }

    private Material getNetherBlock() {
        List<Material> pool = getBlockPool();
        return fixNetherGravity(pool.get(random.nextInt(pool.size())));
    }

    private Material fixNetherGravity(Material material) {
        return switch (material) {
            case SOUL_SAND -> Material.SOUL_SOIL;
            case CHAIN     -> Material.BLACKSTONE;
            default        -> material;
        };
    }

    private List<Material> getBlockPool() {
        int level = plugin.getLevelManager().getCurrentLevel();
        List<Material> pool = new ArrayList<>();

        pool.add(Material.NETHERRACK);
        pool.add(Material.SOUL_SAND);
        pool.add(Material.SOUL_SOIL);
        pool.add(Material.BASALT);
        pool.add(Material.BLACKSTONE);
        pool.add(Material.NETHER_QUARTZ_ORE);
        pool.add(Material.GLOWSTONE);
        pool.add(Material.MAGMA_BLOCK);

        if (level >= 11) {
            pool.add(Material.CRIMSON_NYLIUM);
            pool.add(Material.WARPED_NYLIUM);
            pool.add(Material.CRIMSON_STEM);
            pool.add(Material.WARPED_STEM);
            pool.add(Material.NETHER_GOLD_ORE);
            pool.add(Material.SMOOTH_BASALT);
            pool.add(Material.GILDED_BLACKSTONE);
        }
        if (level >= 12) {
            pool.add(Material.POLISHED_BLACKSTONE);
            pool.add(Material.POLISHED_BLACKSTONE_BRICKS);
            pool.add(Material.CRACKED_POLISHED_BLACKSTONE_BRICKS);
            pool.add(Material.CHISELED_POLISHED_BLACKSTONE);
            pool.add(Material.CRYING_OBSIDIAN);
        }
        if (level >= 13) {
            pool.add(Material.NETHER_BRICKS);
            pool.add(Material.CRACKED_NETHER_BRICKS);
            pool.add(Material.CHISELED_NETHER_BRICKS);
            pool.add(Material.NETHER_WART_BLOCK);
            pool.add(Material.BONE_BLOCK);
        }
        if (level >= 14) {
            pool.add(Material.ANCIENT_DEBRIS);
            pool.add(Material.RESPAWN_ANCHOR);
            pool.add(Material.LODESTONE);
            pool.add(Material.SHROOMLIGHT);
            pool.add(Material.WARPED_WART_BLOCK);
        }
        if (level >= 15) {
            pool.add(Material.ANCIENT_DEBRIS);
            pool.add(Material.NETHER_GOLD_ORE);
            pool.add(Material.GILDED_BLACKSTONE);
            pool.add(Material.OBSIDIAN);
        }

        return pool;
    }

    // ─────────────────────────────────────────
    // MOBS
    // ─────────────────────────────────────────

    private void spawnNetherMob() {
        if (netherWorld == null) return;
        if (random.nextInt(100) >= 30) return;

        EntityType[] mobs = {
                EntityType.ZOMBIFIED_PIGLIN, EntityType.HOGLIN,
                EntityType.PIGLIN,           EntityType.WITHER_SKELETON,
                EntityType.GHAST,            EntityType.MAGMA_CUBE,
                EntityType.BLAZE
        };

        netherWorld.spawnEntity(
                new Location(netherWorld, BLOCK_X, BLOCK_Y + 1, BLOCK_Z + 1),
                mobs[random.nextInt(mobs.length)]
        );
    }

    // ─────────────────────────────────────────
    // LIMPIEZA
    // ─────────────────────────────────────────

    private void cleanOrphanChests() {
        if (netherWorld == null) return;
        for (int x = -50; x <= 50; x++) {
            for (int z = -50; z <= 50; z++) {
                Block b = netherWorld.getBlockAt(BLOCK_X + x, BLOCK_Y, BLOCK_Z + z);
                if (b.getType() == Material.CHEST) b.setType(Material.AIR);
            }
        }
    }

    // ─────────────────────────────────────────
    // GETTERS
    // ─────────────────────────────────────────

    public World getWorld()  { return netherWorld; }
    public int   getBlockX() { return BLOCK_X;     }
    public int   getBlockY() { return BLOCK_Y;     }
    public int   getBlockZ() { return BLOCK_Z;     }
    public int   getChestX() { return chestX;      }
    public int   getChestY() { return chestY;      }
    public int   getChestZ() { return chestZ;      }
}
