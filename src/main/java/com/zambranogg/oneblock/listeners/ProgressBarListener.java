package com.zambranogg.oneblock.listeners;

import com.zambranogg.oneblock.OneBlockPlugin;
import com.zambranogg.oneblock.managers.LevelManager;
import com.zambranogg.oneblock.managers.NetherManager;
import com.zambranogg.oneblock.managers.WorldManager;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;

public class ProgressBarListener implements Listener {

    private final OneBlockPlugin plugin;

    public ProgressBarListener(OneBlockPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        World playerWorld = player.getWorld();

        LevelManager lm = plugin.getLevelManager();
        int level = lm.getCurrentLevel();

        // ── Overworld ──────────────────────────────────────────────
        World overworld = plugin.getWorldManager().getWorld();
        if (overworld != null && playerWorld.equals(overworld)) {
            Location oneBlock = new Location(overworld,
                    WorldManager.BLOCK_X,
                    WorldManager.BLOCK_Y,
                    WorldManager.BLOCK_Z);

            // ✅ Mismo mundo garantizado — distance() no explota
            if (player.getLocation().distance(oneBlock) > 8) return;

            sendBar(player, level, lm);
            return;
        }

        // ── Nether ─────────────────────────────────────────────────
        NetherManager nm = plugin.getNetherManager();
        if (nm != null && nm.getWorld() != null && playerWorld.equals(nm.getWorld())) {
            Location netherBlock = new Location(nm.getWorld(),
                    nm.getBlockX(),
                    nm.getBlockY(),
                    nm.getBlockZ());

            // ✅ Mismo mundo garantizado
            if (player.getLocation().distance(netherBlock) > 8) return;

            sendBar(player, level, lm);
        }

        // Si está en cualquier otro mundo → no hace nada, sin error
    }

    private void sendBar(Player player, int level, LevelManager lm) {
        String bar = "§6[Nivel §e" + level + "§6] §7" + lm.getProgressBar(level);
        player.spigot().sendMessage(
                ChatMessageType.ACTION_BAR,
                new TextComponent(bar)
        );
    }
}
