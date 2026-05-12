package com.zambranogg.oneblock.listeners;

import com.zambranogg.oneblock.OneBlockPlugin;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.entity.Player;

public class PlayerInventoryListener implements Listener {

    private final OneBlockPlugin plugin;

    public PlayerInventoryListener(OneBlockPlugin plugin) {
        this.plugin = plugin;
    }

    // Se dispara cada vez que el jugador mueve un item en su inventario
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        plugin.getLevelManager().checkLevelProgress();
    }

    // Se dispara cada vez que el jugador craftea algo
    @EventHandler
    public void onCraft(CraftItemEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        plugin.getLevelManager().checkLevelProgress();
    }
}
