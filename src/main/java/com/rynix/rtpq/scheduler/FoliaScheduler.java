/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  io.papermc.paper.threadedregions.scheduler.RegionScheduler
 *  org.bukkit.Bukkit
 *  org.bukkit.Location
 *  org.bukkit.entity.Entity
 *  org.bukkit.plugin.Plugin
 */
package com.rynix.rtpq.scheduler;

import com.rynix.rtpq.scheduler.SchedulerAdapter;
import io.papermc.paper.threadedregions.scheduler.RegionScheduler;
import java.util.concurrent.TimeUnit;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

public class FoliaScheduler
implements SchedulerAdapter {
    @Override
    public void run(Plugin plugin, Runnable task) {
        Bukkit.getGlobalRegionScheduler().execute(plugin, task);
    }

    @Override
    public void runAsync(Plugin plugin, Runnable task) {
        Bukkit.getAsyncScheduler().runNow(plugin, t -> task.run());
    }

    @Override
    public void runDelayed(Plugin plugin, Runnable task, long delayTicks) {
        Bukkit.getGlobalRegionScheduler().runDelayed(plugin, t -> task.run(), delayTicks);
    }

    @Override
    public void runAsyncDelayed(Plugin plugin, Runnable task, long delayTicks) {
        long delayMs = delayTicks * 50L;
        Bukkit.getAsyncScheduler().runDelayed(plugin, t -> task.run(), delayMs, TimeUnit.MILLISECONDS);
    }

    @Override
    public void runAtLocation(Plugin plugin, Location location, Runnable task) {
        if (location == null || location.getWorld() == null) {
            this.run(plugin, task);
            return;
        }
        Bukkit.getRegionScheduler().execute(plugin, location, task);
    }

    @Override
    public void runDelayedAtLocation(Plugin plugin, Location location, Runnable task, long delayTicks) {
        if (location == null || location.getWorld() == null) {
            this.runDelayed(plugin, task, delayTicks);
            return;
        }
        Bukkit.getRegionScheduler().runDelayed(plugin, location, t -> task.run(), delayTicks);
    }

    @Override
    public void runForEntity(Plugin plugin, Entity entity, Runnable task) {
        if (entity == null) {
            this.run(plugin, task);
            return;
        }
        entity.getScheduler().execute(plugin, task, null, 1L);
    }

    @Override
    public void runDelayedForEntity(Plugin plugin, Entity entity, Runnable task, long delayTicks, Runnable retired) {
        if (entity == null) {
            this.runDelayed(plugin, task, delayTicks);
            return;
        }
        entity.getScheduler().runDelayed(plugin, t -> task.run(), retired, delayTicks);
    }

    @Override
    public void runTimer(Plugin plugin, Runnable task, long delay, long period) {
        Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, t -> task.run(), delay, period);
    }

    @Override
    public void runAsyncTimer(Plugin plugin, Runnable task, long delay, long period) {
        long delayMs = delay * 50L;
        long periodMs = period * 50L;
        Bukkit.getAsyncScheduler().runAtFixedRate(plugin, t -> task.run(), delayMs, periodMs, TimeUnit.MILLISECONDS);
    }

    @Override
    public void cancelAll(Plugin plugin) {
        try {
            Bukkit.getGlobalRegionScheduler().cancelTasks(plugin);
        }
        catch (Exception exception) {
            // empty catch block
        }
        try {
            Bukkit.getAsyncScheduler().cancelTasks(plugin);
        }
        catch (Exception exception) {
            // empty catch block
        }
        try {
            RegionScheduler regionScheduler = Bukkit.getRegionScheduler();
            regionScheduler.getClass().getMethod("cancelTasks", Plugin.class).invoke((Object)regionScheduler, plugin);
        }
        catch (Exception exception) {
            // empty catch block
        }
    }
}

