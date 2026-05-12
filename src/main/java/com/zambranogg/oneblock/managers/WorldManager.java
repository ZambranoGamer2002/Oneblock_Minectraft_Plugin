package com.zambranogg.oneblock.managers;

import com.zambranogg.oneblock.OneBlockPlugin;
import com.zambranogg.oneblock.VoidGenerator;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.ArrayList;

public class WorldManager {

    private final OneBlockPlugin plugin;
    private final Random random = new Random();

    public static final int BLOCK_X = 0;
    public static final int BLOCK_Y = 64;
    public static final int BLOCK_Z = 0;

    // Posición actual del cofre — cambia cada spawn
    private int chestX = 0;
    private int chestY = BLOCK_Y;
    private int chestZ = 0;

    private boolean chestBrokenByPlayer = false;
    private int blocksBroken = 0;

    private final EntityType[] HOSTILE_MOBS = {
            EntityType.ZOMBIE, EntityType.SKELETON, EntityType.CREEPER,
            EntityType.SPIDER, EntityType.ENDERMAN, EntityType.WITCH,
            EntityType.SLIME, EntityType.ZOMBIE_VILLAGER, EntityType.PILLAGER
    };

    private final EntityType[] PASSIVE_MOBS = {
            EntityType.COW, EntityType.PIG, EntityType.SHEEP,
            EntityType.CHICKEN, EntityType.RABBIT, EntityType.PANDA,
            EntityType.FOX, EntityType.BEE, EntityType.HORSE,
            EntityType.DONKEY, EntityType.LLAMA, EntityType.TURTLE,
            EntityType.AXOLOTL, EntityType.FROG, EntityType.GOAT,
            EntityType.MOOSHROOM, EntityType.WOLF, EntityType.CAT,
            EntityType.PARROT, EntityType.OCELOT, EntityType.STRIDER,
            EntityType.SQUID, EntityType.GLOW_SQUID, EntityType.DOLPHIN
    };

    public WorldManager(OneBlockPlugin plugin) {
        this.plugin = plugin;
    }

    // ─────────────────────────────────────────
    // SETUP
    // ─────────────────────────────────────────

    public void setupWorld() {
        World world = getOrCreateWorld();

        Block oneBlock = world.getBlockAt(BLOCK_X, BLOCK_Y, BLOCK_Z);
        if (oneBlock.getType() == Material.AIR) {
            oneBlock.setType(Material.GRASS_BLOCK);
        }

        cleanOrphanChests(world);

        // ✅ Sin cofre al inicio — aparece después de 3 minutos
        startChestCycle(world);

        plugin.getLogger().info("🌍 Mundo OneBlock configurado correctamente.");
    }

    private World getOrCreateWorld() {
        World world = Bukkit.getWorld("oneblock_world");
        if (world == null) {
            WorldCreator creator = new WorldCreator("oneblock_world");
            creator.generator(new VoidGenerator());
            creator.environment(World.Environment.NORMAL);
            world = creator.createWorld();
        }

        if (world != null) {
            world.setSpawnLocation(BLOCK_X, BLOCK_Y + 1, BLOCK_Z);
            world.setTime(1000);
            world.setStorm(false);
            world.setThundering(false);
            world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, true);
            world.setGameRule(GameRule.DO_WEATHER_CYCLE, false);
            world.setGameRule(GameRule.MOB_GRIEFING, false);
            world.setGameRule(GameRule.KEEP_INVENTORY, true);
        }

        return world;
    }

    private void cleanOrphanChests(World world) {
        for (int x = -50; x <= 50; x++) {
            for (int z = -50; z <= 50; z++) {
                Block b = world.getBlockAt(BLOCK_X + x, BLOCK_Y, BLOCK_Z + z);
                if (b.getType() == Material.CHEST) {
                    b.setType(Material.AIR);
                }
            }
        }
    }

    // ─────────────────────────────────────────
    // CICLO DEL COFRE
    // ─────────────────────────────────────────

    private void startChestCycle(World world) {
        // ✅ Primera aparición: 3 minutos después de iniciar
        new BukkitRunnable() {
            @Override
            public void run() {
                spawnRandomChest(world); // Se ubica UNA sola vez
                scheduleNextRefresh(world);
            }
        }.runTaskLater(plugin, 20L * 60 * 3);
    }

    private void scheduleNextRefresh(World world) {
        long interval = 20L * 60 * (5 + random.nextInt(3)); // 5, 6 o 7 minutos

        new BukkitRunnable() {
            @Override
            public void run() {
                Block b = world.getBlockAt(chestX, chestY, chestZ);

                // ✅ Si fue roto, lo restaura en el mismo lugar
                if (b.getType() != Material.CHEST) {
                    world.getBlockAt(chestX, chestY - 1, chestZ).setType(Material.STONE);
                    b.setType(Material.CHEST);
                }

                // ✅ Solo renueva el loot — posición no cambia
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    Block fresh = world.getBlockAt(chestX, chestY, chestZ);
                    if (!(fresh.getState() instanceof Chest c)) return;
                    c.getBlockInventory().clear();
                    fillChest(c.getBlockInventory());

                    for (Player p : world.getPlayers()) {
                        p.sendTitle(
                                "§6§l✦ ¡Loot renovado!",
                                "§eCoords: §f(" + chestX + ", " + chestY + ", " + chestZ + ")",
                                10, 80, 20
                        );
                        p.playSound(p.getLocation(), Sound.BLOCK_CHEST_OPEN, 1f, 1f);
                    }
                }, 2L);

                scheduleNextRefresh(world); // ✅ Siguiente ciclo
            }
        }.runTaskLater(plugin, interval);
    }

    private void spawnRandomChest(World world) {
        int distance = 10 + random.nextInt(21); // 10–30 bloques
        double angle = random.nextDouble() * 2 * Math.PI;

        chestX = (int) (BLOCK_X + distance * Math.cos(angle));
        chestY = BLOCK_Y;
        chestZ = (int) (BLOCK_Z + distance * Math.sin(angle));

        Block base  = world.getBlockAt(chestX, chestY - 1, chestZ);
        Block chest = world.getBlockAt(chestX, chestY,     chestZ);

        if (base.getType()  == Material.AIR) base.setType(Material.STONE);
        chest.setType(Material.CHEST);

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Block fresh = world.getBlockAt(chestX, chestY, chestZ);
            if (!(fresh.getState() instanceof Chest c)) return;
            c.getBlockInventory().clear();
            fillChest(c.getBlockInventory());

            for (Player p : world.getPlayers()) {
                p.sendTitle(
                        "§6§l✦ ¡El cofre ha aparecido!",
                        "§eCoords: §f(" + chestX + ", " + chestY + ", " + chestZ + ")",
                        10, 100, 20
                );
                p.sendMessage("§6§l[OneBlock] §r§eEl cofre está en: §f("
                        + chestX + ", " + chestY + ", " + chestZ + ")");
                p.playSound(p.getLocation(), Sound.BLOCK_CHEST_OPEN, 1f, 0.8f);
            }
        }, 2L);
    }

    private void fillChest(org.bukkit.inventory.Inventory inv) {
        List<ItemStack> pool = getChestItemPool();
        int count = 3 + random.nextInt(4); // 3–6 items
        for (int i = 0; i < count; i++) {
            ItemStack item = pool.get(random.nextInt(pool.size()));
            int slot = random.nextInt(inv.getSize());
            if (inv.getItem(slot) == null) {
                inv.setItem(slot, item.clone());
            }
        }
    }

    // ─────────────────────────────────────────
    // POOLS DE LOOT
    // ─────────────────────────────────────────

    private List<ItemStack> getChestItemPool() {
        int level = plugin.getLevelManager().getCurrentLevel();
        if (level >= 9) return buildLatePool();
        if (level >= 6) return buildMidPool();
        if (level >= 3) return buildEarlyPool();
        return buildStarterPool();
    }

    private List<ItemStack> buildStarterPool() {
        List<ItemStack> pool = new ArrayList<>();
        pool.add(new ItemStack(Material.BREAD,              2 + random.nextInt(3)));
        pool.add(new ItemStack(Material.APPLE,              1 + random.nextInt(3)));
        pool.add(new ItemStack(Material.OAK_LOG,            3 + random.nextInt(4)));
        pool.add(new ItemStack(Material.OAK_PLANKS,         4 + random.nextInt(4)));
        pool.add(new ItemStack(Material.STICK,              4 + random.nextInt(4)));
        pool.add(new ItemStack(Material.TORCH,              4 + random.nextInt(4)));
        pool.add(new ItemStack(Material.COBBLESTONE,        8 + random.nextInt(8)));
        pool.add(new ItemStack(Material.COAL,               4 + random.nextInt(4)));
        pool.add(new ItemStack(Material.CRAFTING_TABLE,     1));
        pool.add(new ItemStack(Material.WOODEN_PICKAXE,     1));
        pool.add(new ItemStack(Material.WOODEN_AXE,         1));
        pool.add(new ItemStack(Material.WOODEN_SWORD,       1));
        pool.add(new ItemStack(Material.STONE_PICKAXE,      1));
        pool.add(new ItemStack(Material.STONE_SWORD,        1));
        pool.add(new ItemStack(Material.BOOK,               1));
        pool.add(new ItemStack(Material.LEATHER_HELMET,     1));
        pool.add(new ItemStack(Material.LEATHER_CHESTPLATE, 1));
        pool.add(new ItemStack(Material.LEATHER_LEGGINGS,   1));
        pool.add(new ItemStack(Material.LEATHER_BOOTS,      1));
        return pool;
    }

    private List<ItemStack> buildEarlyPool() {
        List<ItemStack> pool = new ArrayList<>();
        pool.add(new ItemStack(Material.BREAD,          3 + random.nextInt(4)));
        pool.add(new ItemStack(Material.COOKED_BEEF,    2 + random.nextInt(3)));
        pool.add(new ItemStack(Material.IRON_INGOT,     2 + random.nextInt(3)));
        pool.add(new ItemStack(Material.COAL,           6 + random.nextInt(6)));
        pool.add(new ItemStack(Material.IRON_PICKAXE,   1));
        pool.add(new ItemStack(Material.IRON_AXE,       1));
        pool.add(new ItemStack(Material.IRON_SWORD,     1));
        pool.add(new ItemStack(Material.IRON_SHOVEL,    1));
        pool.add(new ItemStack(Material.SHIELD,         1));
        pool.add(new ItemStack(Material.ARROW,          8 + random.nextInt(8)));
        pool.add(new ItemStack(Material.BOW,            1));
        pool.add(new ItemStack(Material.FISHING_ROD,    1));
        pool.add(new ItemStack(Material.EMERALD,        1 + random.nextInt(2)));
        pool.add(new ItemStack(Material.GOLDEN_APPLE,   1));
        pool.add(new ItemStack(Material.SUGAR_CANE,     3 + random.nextInt(3)));
        pool.add(new ItemStack(Material.BOOK,           1 + random.nextInt(2)));
        pool.add(new ItemStack(Material.IRON_HELMET,    1));
        pool.add(new ItemStack(Material.IRON_BOOTS,     1));
        pool.add(buildEnchantedBook(1));
        return pool;
    }

    private List<ItemStack> buildMidPool() {
        List<ItemStack> pool = new ArrayList<>();
        pool.add(new ItemStack(Material.COOKED_BEEF,      4 + random.nextInt(4)));
        pool.add(new ItemStack(Material.IRON_INGOT,       3 + random.nextInt(3)));
        pool.add(new ItemStack(Material.GOLD_INGOT,       2 + random.nextInt(3)));
        pool.add(new ItemStack(Material.DIAMOND,          1 + random.nextInt(2)));
        pool.add(new ItemStack(Material.EMERALD,          2 + random.nextInt(3)));
        pool.add(new ItemStack(Material.OBSIDIAN,         4 + random.nextInt(4)));
        pool.add(new ItemStack(Material.ENDER_PEARL,      1 + random.nextInt(2)));
        pool.add(new ItemStack(Material.IRON_CHESTPLATE,  1));
        pool.add(new ItemStack(Material.IRON_LEGGINGS,    1));
        pool.add(new ItemStack(Material.IRON_HELMET,      1));
        pool.add(new ItemStack(Material.IRON_BOOTS,       1));
        pool.add(new ItemStack(Material.GOLDEN_APPLE,     1 + random.nextInt(2)));
        pool.add(new ItemStack(Material.TOTEM_OF_UNDYING, 1));
        pool.add(new ItemStack(Material.EXPERIENCE_BOTTLE, 3 + random.nextInt(4)));
        pool.add(new ItemStack(Material.BLAZE_ROD,        1 + random.nextInt(2)));
        pool.add(new ItemStack(Material.BOOK,             1 + random.nextInt(3)));
        pool.add(buildEnchantedBook(2));
        return pool;
    }

    private List<ItemStack> buildLatePool() {
        List<ItemStack> pool = new ArrayList<>();
        pool.add(new ItemStack(Material.COOKED_BEEF,            6 + random.nextInt(6)));
        pool.add(new ItemStack(Material.DIAMOND,                2 + random.nextInt(2)));
        pool.add(new ItemStack(Material.DIAMOND_PICKAXE,        1));
        pool.add(new ItemStack(Material.DIAMOND_SWORD,          1));
        pool.add(new ItemStack(Material.DIAMOND_AXE,            1));
        pool.add(new ItemStack(Material.DIAMOND_HELMET,         1));
        pool.add(new ItemStack(Material.DIAMOND_CHESTPLATE,     1));
        pool.add(new ItemStack(Material.DIAMOND_LEGGINGS,       1));
        pool.add(new ItemStack(Material.DIAMOND_BOOTS,          1));
        pool.add(new ItemStack(Material.GOLD_INGOT,             4 + random.nextInt(4)));
        pool.add(new ItemStack(Material.EMERALD,                3 + random.nextInt(4)));
        pool.add(new ItemStack(Material.OBSIDIAN,               6 + random.nextInt(4)));
        pool.add(new ItemStack(Material.ENDER_PEARL,            2 + random.nextInt(3)));
        pool.add(new ItemStack(Material.GOLDEN_APPLE,           1 + random.nextInt(2)));
        pool.add(new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 1));
        pool.add(new ItemStack(Material.TOTEM_OF_UNDYING,       1));
        pool.add(new ItemStack(Material.EXPERIENCE_BOTTLE,      6 + random.nextInt(6)));
        pool.add(new ItemStack(Material.BLAZE_ROD,              2 + random.nextInt(3)));
        pool.add(new ItemStack(Material.NETHER_WART,            4 + random.nextInt(4)));
        pool.add(new ItemStack(Material.BOOK,                   2 + random.nextInt(3)));
        pool.add(buildEnchantedBook(3));
        return pool;
    }

    private ItemStack buildEnchantedBook(int maxLevel) {
        org.bukkit.enchantments.Enchantment[] enchants = {
                org.bukkit.enchantments.Enchantment.SHARPNESS,
                org.bukkit.enchantments.Enchantment.PROTECTION,
                org.bukkit.enchantments.Enchantment.EFFICIENCY,
                org.bukkit.enchantments.Enchantment.UNBREAKING,
                org.bukkit.enchantments.Enchantment.FORTUNE,
                org.bukkit.enchantments.Enchantment.LOOTING,
                org.bukkit.enchantments.Enchantment.MENDING,
                org.bukkit.enchantments.Enchantment.SILK_TOUCH,
                org.bukkit.enchantments.Enchantment.POWER,
                org.bukkit.enchantments.Enchantment.FLAME
        };
        org.bukkit.enchantments.Enchantment chosen =
                enchants[random.nextInt(enchants.length)];
        int level = 1 + random.nextInt(Math.min(maxLevel, chosen.getMaxLevel()));

        ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);
        org.bukkit.inventory.meta.EnchantmentStorageMeta meta =
                (org.bukkit.inventory.meta.EnchantmentStorageMeta) book.getItemMeta();
        if (meta != null) {
            meta.addStoredEnchant(chosen, level, true);
            book.setItemMeta(meta);
        }
        return book;
    }

    // ─────────────────────────────────────────
    // REGENERACIÓN DEL BLOQUE PRINCIPAL
    // ─────────────────────────────────────────

    public void regenerateOneBlock(World world) {
        Block block = world.getBlockAt(BLOCK_X, BLOCK_Y, BLOCK_Z);
        List<Material> pool = getBlockPoolForLevel();
        Material raw = pool.get(random.nextInt(pool.size()));
        block.setType(fixGravity(raw));

        if (random.nextInt(100) < 15) {
            EntityType mobType = selectMobType();
            world.spawnEntity(
                    new Location(world, BLOCK_X + 0.5, BLOCK_Y + 1, BLOCK_Z + 0.5),
                    mobType
            );
        }
    }

    private List<Material> getBlockPoolForLevel() {
        int level = plugin.getLevelManager().getCurrentLevel();
        List<Material> pool = new ArrayList<>();

        pool.add(Material.GRASS_BLOCK);
        pool.add(Material.DIRT);
        pool.add(Material.SANDSTONE);
        pool.add(Material.OAK_LOG);
        pool.add(Material.BIRCH_LOG);
        pool.add(Material.CLAY);

        if (level >= 2) {
            pool.add(Material.STONE);
            pool.add(Material.COBBLESTONE);
            pool.add(Material.GRAVEL);
            pool.add(Material.OAK_LEAVES);
            pool.add(Material.BIRCH_LEAVES);
            pool.add(Material.COAL_ORE);
        }
        if (level >= 3) {
            pool.add(Material.IRON_ORE);
            pool.add(Material.COPPER_ORE);
            pool.add(Material.DEEPSLATE);
            pool.add(Material.TUFF);
            pool.add(Material.MOSSY_COBBLESTONE);
            pool.add(Material.ANDESITE);
            pool.add(Material.DIORITE);
            pool.add(Material.GRANITE);
        }
        if (level >= 4) {
            pool.add(Material.GOLD_ORE);
            pool.add(Material.LAPIS_ORE);
            pool.add(Material.JUNGLE_LOG);
            pool.add(Material.SPRUCE_LOG);
            pool.add(Material.DARK_OAK_LOG);
            pool.add(Material.MUSHROOM_STEM);
            pool.add(Material.RED_MUSHROOM_BLOCK);
            pool.add(Material.BROWN_MUSHROOM_BLOCK);
        }
        if (level >= 5) {
            pool.add(Material.DIAMOND_ORE);
            pool.add(Material.REDSTONE_ORE);
            pool.add(Material.EMERALD_ORE);
            pool.add(Material.GLOWSTONE);
            pool.add(Material.SEA_LANTERN);
            pool.add(Material.PRISMARINE);
            pool.add(Material.SPONGE);
        }
        if (level >= 6) {
            pool.add(Material.MAGMA_BLOCK);
            pool.add(Material.OBSIDIAN);
            pool.add(Material.PURPUR_BLOCK);
            pool.add(Material.END_STONE);
            pool.add(Material.CHORUS_PLANT);
            pool.add(Material.ACACIA_LOG);
            pool.add(Material.MANGROVE_LOG);
        }
        if (level >= 7) {
            pool.add(Material.DEEPSLATE_DIAMOND_ORE);
            pool.add(Material.DEEPSLATE_GOLD_ORE);
            pool.add(Material.DEEPSLATE_IRON_ORE);
            pool.add(Material.DEEPSLATE_EMERALD_ORE);
            pool.add(Material.SCULK);
            pool.add(Material.SCULK_CATALYST);
            pool.add(Material.MUD);
            pool.add(Material.PACKED_MUD);
        }
        if (level >= 8) {
            pool.add(Material.CRYING_OBSIDIAN);
            pool.add(Material.AMETHYST_BLOCK);
            pool.add(Material.BUDDING_AMETHYST);
            pool.add(Material.CALCITE);
            pool.add(Material.DRIPSTONE_BLOCK);
            pool.add(Material.MOSS_BLOCK);
            pool.add(Material.CHERRY_LOG);
        }
        if (level >= 9) {
            pool.add(Material.ANCIENT_DEBRIS);
            pool.add(Material.NETHER_QUARTZ_ORE);
            pool.add(Material.GILDED_BLACKSTONE);
            pool.add(Material.LODESTONE);
            pool.add(Material.RESPAWN_ANCHOR);
            pool.add(Material.BEACON);
        }

        return pool;
    }

    private Material fixGravity(Material material) {
        return switch (material) {
            case SAND, SANDSTONE         -> Material.SANDSTONE;
            case RED_SAND                -> Material.RED_SANDSTONE;
            case GRAVEL                  -> Material.COBBLESTONE;
            case MUD                     -> Material.PACKED_MUD;
            case POINTED_DRIPSTONE       -> Material.DRIPSTONE_BLOCK;
            case ANVIL,
                 CHIPPED_ANVIL,
                 DAMAGED_ANVIL           -> Material.IRON_BLOCK;
            case DRAGON_EGG              -> Material.OBSIDIAN;
            case CHORUS_PLANT,
                 CHORUS_FLOWER           -> Material.PURPUR_BLOCK;
            default                      -> material;
        };
    }

    private EntityType selectMobType() {
        if (random.nextInt(100) < 60) {
            return HOSTILE_MOBS[random.nextInt(HOSTILE_MOBS.length)];
        } else {
            return PASSIVE_MOBS[random.nextInt(PASSIVE_MOBS.length)];
        }
    }

    // ─────────────────────────────────────────
    // UTILIDADES
    // ─────────────────────────────────────────

    private void notifyPlayers(World world, String title, int x, int y, int z) {
        String coords = "§eCoords: §f(" + x + ", " + y + ", " + z + ")";
        for (Player player : world.getPlayers()) {
            player.sendTitle(title, coords, 10, 80, 20);
            player.spigot().sendMessage(
                    ChatMessageType.ACTION_BAR,
                    new TextComponent("§6Cofre en: §f(" + x + ", " + y + ", " + z + ")")
            );
        }
    }

    public void onChestBroken() { chestBrokenByPlayer = true; }

    // ─────────────────────────────────────────
    // GETTERS
    // ─────────────────────────────────────────

    public void    incrementBlocksBroken()    { blocksBroken++;      }
    public void    resetBlocksBroken()        { blocksBroken = 0;    }
    public int     getBlocksBroken()          { return blocksBroken; }
    public int     getChestX()                { return chestX;       }
    public int     getChestY()                { return chestY;       }
    public int     getChestZ()                { return chestZ;       }
    public boolean isChestDestroyed()         { return chestBrokenByPlayer; }
    public World   getWorld()                 { return Bukkit.getWorld("oneblock_world"); }
    public Random  getRandom()                { return random;       }
    public int     getBlockX()                { return BLOCK_X;      }
    public int     getBlockY()                { return BLOCK_Y;      }
    public int     getBlockZ()                { return BLOCK_Z;      }
}
