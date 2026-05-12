package com.zambranogg.oneblock.listeners;

import com.zambranogg.oneblock.OneBlockPlugin;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;

public class MobKillListener implements Listener {

    private final OneBlockPlugin plugin;

    public MobKillListener(OneBlockPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        if (!(event.getEntity().getKiller() instanceof Player)) return;

        Entity entity = event.getEntity();

        // Mobs hostiles que cuentan para nivel 7
        if (entity instanceof Zombie
                || entity instanceof Skeleton
                || entity instanceof Creeper
                || entity instanceof Spider
                || entity instanceof Enderman
                || entity instanceof Witch
                || entity instanceof Blaze
                || entity instanceof Slime
                || entity instanceof Piglin
                || entity instanceof PiglinBrute
                || entity instanceof Pillager
                || entity instanceof Vindicator
                || entity instanceof Ravager
                || entity instanceof Phantom) {

            plugin.getLevelManager().incrementMobs();
        }

        // Wither
        if (entity instanceof WitherSkeleton) return; // no cuenta
        if (entity.getType() == org.bukkit.entity.EntityType.WITHER) {
            plugin.getLevelManager().registerWitherKill();
        }

        // Ender Dragon
        if (entity instanceof EnderDragon) {
            plugin.getLevelManager().registerDragonKill();
        }
    }
}
