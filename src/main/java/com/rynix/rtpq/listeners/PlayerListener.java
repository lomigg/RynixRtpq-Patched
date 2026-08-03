/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.bukkit.entity.Entity
 *  org.bukkit.entity.Player
 *  org.bukkit.event.EventHandler
 *  org.bukkit.event.EventPriority
 *  org.bukkit.event.Listener
 *  org.bukkit.event.entity.EntityDamageEvent
 *  org.bukkit.event.entity.EntityDamageEvent$DamageCause
 *  org.bukkit.event.player.PlayerQuitEvent
 */
package com.rynix.rtpq.listeners;

import com.rynix.rtpq.RynixRtpqPlugin;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class PlayerListener
implements Listener {
    private final RynixRtpqPlugin plugin;

    public PlayerListener(RynixRtpqPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        this.plugin.getQueueManager().handlePlayerQuit(e.getPlayer().getUniqueId());
        this.plugin.getCooldownManager().cleanup();
    }

    @EventHandler(priority=EventPriority.HIGHEST, ignoreCancelled=true)
    public void onDamage(EntityDamageEvent e) {
        Entity entity = e.getEntity();
        if (!(entity instanceof Player)) {
            return;
        }
        Player player = (Player)entity;
        if (this.plugin.getQueueManager().isInvulnerable(player.getUniqueId()) && e.getCause() != EntityDamageEvent.DamageCause.VOID) {
            e.setCancelled(true);
            return;
        }
        if (this.plugin.getConfigManager().isDamagedCancel() && this.plugin.getQueueManager().isInQueue(player.getUniqueId())) {
            this.plugin.getQueueManager().handleDamage(player);
        }
    }
}

