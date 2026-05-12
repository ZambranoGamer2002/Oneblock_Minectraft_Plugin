package com.zambranogg.oneblock.listeners;

import com.zambranogg.oneblock.OneBlockPlugin;
import com.zambranogg.oneblock.managers.WorldManager;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;

public class ChestListener implements Listener {

    private final OneBlockPlugin plugin;

    public ChestListener(OneBlockPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onChestBreak(BlockBreakEvent event) {
        WorldManager wm = plugin.getWorldManager();
        Player player = event.getPlayer();

        int x = event.getBlock().getX();
        int y = event.getBlock().getY();
        int z = event.getBlock().getZ();

        // Verifica si es exactamente el cofre del OneBlock
        if (x == wm.getChestX() && y == wm.getChestY() && z == wm.getChestZ()) {
            if (event.getBlock().getType() == Material.CHEST) {

                // Permite romperlo y marca como destruido
                wm.onChestBroken();

                // Avisa en pantalla que el cofre fue recogido
                player.sendTitle(
                        "§c§lCofre recogido",
                        "§7No se generará otro cofre.",
                        10, 60, 20
                );
                player.spigot().sendMessage(
                        ChatMessageType.ACTION_BAR,
                        new TextComponent("§cEste fue el único cofre. ¡Úsalo bien!")
                );
            }
        }
    }
}
