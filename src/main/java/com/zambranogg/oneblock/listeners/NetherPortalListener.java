package com.zambranogg.oneblock.listeners;

import com.zambranogg.oneblock.OneBlockPlugin;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;

public class NetherPortalListener implements Listener {

    private final OneBlockPlugin plugin;

    public NetherPortalListener(OneBlockPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPortalUse(PlayerPortalEvent event) {
        Player player = event.getPlayer();
        World from = player.getWorld();

        // ── Overworld → Nether ───────────────────────────────
        if (from.getEnvironment() == World.Environment.NORMAL) {
            event.setCancelled(true);

            if (!plugin.getLevelManager().isLevelCompleted(9)) {
                player.sendMessage("§c✗ Debes completar el nivel 9 antes de ir al Nether.");
                return;
            }

            World nether = plugin.getNetherManager().getWorld();
            if (nether == null) {
                player.sendMessage("§c✗ El Nether aún no está listo.");
                return;
            }

            // ✅ Forzar carga del chunk antes de teleportar
            nether.loadChunk(
                    plugin.getNetherManager().getBlockX() >> 4,
                    plugin.getNetherManager().getBlockZ() >> 4,
                    true
            );

            Location dest = new Location(
                    nether,
                    plugin.getNetherManager().getBlockX() + 0.5,  // ✅ centro del bloque
                    plugin.getNetherManager().getBlockY() + 1,     // encima del OneBlock
                    plugin.getNetherManager().getBlockZ() + 0.5,   // ✅ centro del bloque
                    -90f, 0f
            );
            player.teleport(dest);
        }

        // ── Nether → Overworld ───────────────────────────────
        else if (from.getEnvironment() == World.Environment.NETHER) {
            event.setCancelled(true);

            World overworld = plugin.getWorldManager().getWorld();
            if (overworld == null) {
                player.sendMessage("§c✗ El Overworld no está disponible.");
                return;
            }

            // ✅ Forzar carga del chunk antes de teleportar
            overworld.loadChunk(
                    plugin.getWorldManager().getBlockX() >> 4,
                    plugin.getWorldManager().getBlockZ() >> 4,
                    true
            );

            Location dest = new Location(
                    overworld,
                    plugin.getWorldManager().getBlockX() + 2,
                    plugin.getWorldManager().getBlockY() + 1,
                    plugin.getWorldManager().getBlockZ(),
                    -90f, 0f
            );
            player.teleport(dest);
            player.sendMessage("§a§l[OneBlock] §r§aHas vuelto al Overworld.");
        }
    }

    // ── Detectar llegada al Nether para misión nivel 10 ──────
    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        if (player.getWorld().getEnvironment() == World.Environment.NETHER) {
            plugin.getLevelManager().setVisitedNether(true);
        }
    }
}
