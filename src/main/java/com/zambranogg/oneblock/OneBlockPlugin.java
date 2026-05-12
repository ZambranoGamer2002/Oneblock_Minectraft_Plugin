package com.zambranogg.oneblock;

import com.zambranogg.oneblock.commands.ResetCommand;
import com.zambranogg.oneblock.listeners.BlockBreakListener;
import com.zambranogg.oneblock.listeners.ChestListener;
import com.zambranogg.oneblock.listeners.MobKillListener;
import com.zambranogg.oneblock.listeners.NetherPortalListener;
import com.zambranogg.oneblock.listeners.PlayerInventoryListener;
import com.zambranogg.oneblock.listeners.PlayerJoinListener;
import com.zambranogg.oneblock.listeners.ProgressBarListener;
import com.zambranogg.oneblock.managers.LevelManager;
import com.zambranogg.oneblock.managers.NetherManager;
import com.zambranogg.oneblock.managers.WorldManager;
import org.bukkit.Bukkit;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

public class OneBlockPlugin extends JavaPlugin {

    private static OneBlockPlugin instance;
    private WorldManager  worldManager;
    private LevelManager  levelManager;
    private NetherManager netherManager;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        // 1️⃣ LevelManager primero — todos los managers lo necesitan
        levelManager  = new LevelManager(this);

        // 2️⃣ WorldManagers — no hacen setupWorld() todavía
        worldManager  = new WorldManager(this);
        netherManager = new NetherManager(this);

        // 3️⃣ Setup de mundos + registro de listeners en el siguiente tick
        //    (garantiza que el servidor terminó de cargar antes de crear mundos)
        Bukkit.getScheduler().runTask(this, () -> {

            // Mundos
            worldManager.setupWorld();
            netherManager.setupWorld();

            // Listeners — overworld
            getServer().getPluginManager().registerEvents(new BlockBreakListener(this),      this);
            getServer().getPluginManager().registerEvents(new ChestListener(this),           this);
            getServer().getPluginManager().registerEvents(new PlayerJoinListener(this),      this);
            getServer().getPluginManager().registerEvents(new MobKillListener(this),         this);
            getServer().getPluginManager().registerEvents(new ProgressBarListener(this),     this);
            getServer().getPluginManager().registerEvents(new PlayerInventoryListener(this), this);

            // Listeners — nether / portal
            getServer().getPluginManager().registerEvents(new NetherPortalListener(this),    this);

            // Comandos
            getCommand("obreset").setExecutor(new ResetCommand(this));

            getLogger().info("✅ OneBlock Skyblock activado - ZambranoGGPlays");
        });
    }

    @Override
    public void onDisable() {
        if (levelManager != null) levelManager.saveData();
        getLogger().info("❌ OneBlock Skyblock desactivado.");
    }

    // ─────────────────────────────────────────
    // GETTERS
    // ─────────────────────────────────────────

    public static OneBlockPlugin getInstance()      { return instance;      }
    public WorldManager          getWorldManager()  { return worldManager;  }
    public LevelManager          getLevelManager()  { return levelManager;  }
    public NetherManager         getNetherManager() { return netherManager; }

    @Override
    public ChunkGenerator getDefaultWorldGenerator(@NotNull String worldName, String id) {
        return new VoidGenerator();
    }
}
