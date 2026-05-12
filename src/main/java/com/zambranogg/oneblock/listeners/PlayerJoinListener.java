package com.zambranogg.oneblock.listeners;

import com.zambranogg.oneblock.OneBlockPlugin;
import com.zambranogg.oneblock.managers.WorldManager;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class PlayerJoinListener implements Listener {

    private final OneBlockPlugin plugin;

    public PlayerJoinListener(OneBlockPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        World oneBlockWorld = plugin.getWorldManager().getWorld();

        if (oneBlockWorld == null) return;

        if (!player.getWorld().getName().equals("oneblock_world")) {
            Location spawnLoc = new Location(
                    oneBlockWorld,
                    WorldManager.BLOCK_X + 0.5,
                    WorldManager.BLOCK_Y + 1,
                    WorldManager.BLOCK_Z + 0.5
            );
            player.teleport(spawnLoc);
            player.sendMessage("§a✅ Bienvenido al OneBlock Skyblock, " + player.getName() + "!");
        }
    }
}
