package com.zambranogg.oneblock.commands;

import com.zambranogg.oneblock.OneBlockPlugin;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ResetCommand implements CommandExecutor {

    private final OneBlockPlugin plugin;

    public ResetCommand(OneBlockPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command,
                             String label, String[] args) {

        if (!sender.hasPermission("oneblock.reset")) {
            sender.sendMessage("§cNo tienes permiso para usar este comando.");
            return true;
        }

        // 1️⃣ Resetear datos de progreso
        plugin.getLevelManager().resetAll();
        plugin.getWorldManager().resetBlocksBroken();

        // 2️⃣ Resetear el bloque físico en el mundo
        World overworld = plugin.getWorldManager().getWorld();
        if (overworld != null) {
            Block oneBlock = overworld.getBlockAt(
                    plugin.getWorldManager().getBlockX(),
                    plugin.getWorldManager().getBlockY(),
                    plugin.getWorldManager().getBlockZ()
            );
            oneBlock.setType(Material.GRASS_BLOCK);
        }

        // 3️⃣ Teletransportar a todos los jugadores de vuelta al overworld
        for (Player online : org.bukkit.Bukkit.getOnlinePlayers()) {
            // Si está en el Nether, mandarlo de vuelta
            if (overworld != null) {
                Location spawn = new Location(
                        overworld,
                        plugin.getWorldManager().getBlockX() + 0.5,
                        plugin.getWorldManager().getBlockY() + 1,
                        plugin.getWorldManager().getBlockZ() + 0.5
                );
                online.teleport(spawn);
            }
            online.sendTitle("§c§lRESET", "§7El progreso fue reiniciado.", 10, 60, 20);
            online.sendMessage("§c[OneBlock] ✔ Progreso reseteado completamente.");
        }

        // Confirmar al sender si es consola
        if (!(sender instanceof Player)) {
            sender.sendMessage("§a[OneBlock] ✔ Progreso reseteado completamente.");
        }

        return true;
    }
}
