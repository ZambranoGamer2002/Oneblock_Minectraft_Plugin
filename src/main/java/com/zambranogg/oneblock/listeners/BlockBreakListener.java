package com.zambranogg.oneblock.listeners;

import com.zambranogg.oneblock.OneBlockPlugin;
import com.zambranogg.oneblock.managers.NetherManager;
import com.zambranogg.oneblock.managers.WorldManager;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;

public class BlockBreakListener implements Listener {

    private final OneBlockPlugin plugin;

    public BlockBreakListener(OneBlockPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        World world = event.getBlock().getWorld();
        int x = event.getBlock().getX();
        int y = event.getBlock().getY();
        int z = event.getBlock().getZ();

        // ── OVERWORLD ────────────────────────────────────────────────
        if (world.equals(plugin.getWorldManager().getWorld())
                && x == WorldManager.BLOCK_X
                && y == WorldManager.BLOCK_Y
                && z == WorldManager.BLOCK_Z) {

            plugin.getLevelManager().incrementBlocks();

            plugin.getServer().getScheduler().runTaskLater(plugin, () ->
                    plugin.getWorldManager().regenerateOneBlock(world), 1L);

            return;
        }

        // ── NETHER ───────────────────────────────────────────────────
        if (plugin.getNetherManager() != null
                && world.equals(plugin.getNetherManager().getWorld())
                && x == plugin.getNetherManager().getBlockX()
                && y == plugin.getNetherManager().getBlockY()
                && z == plugin.getNetherManager().getBlockZ()) {

            plugin.getLevelManager().incrementNetherBlocks();

            plugin.getServer().getScheduler().runTaskLater(plugin, () ->
                    plugin.getNetherManager().regenerateOneBlock(world), 1L);
        }
    }
}
