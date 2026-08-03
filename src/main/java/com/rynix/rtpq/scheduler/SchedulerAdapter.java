/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.bukkit.Location
 *  org.bukkit.entity.Entity
 *  org.bukkit.plugin.Plugin
 */
package com.rynix.rtpq.scheduler;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

public interface SchedulerAdapter {
    public void run(Plugin var1, Runnable var2);

    public void runAsync(Plugin var1, Runnable var2);

    public void runDelayed(Plugin var1, Runnable var2, long var3);

    public void runAsyncDelayed(Plugin var1, Runnable var2, long var3);

    public void runAtLocation(Plugin var1, Location var2, Runnable var3);

    public void runDelayedAtLocation(Plugin var1, Location var2, Runnable var3, long var4);

    public void runForEntity(Plugin var1, Entity var2, Runnable var3);

    public void runDelayedForEntity(Plugin var1, Entity var2, Runnable var3, long var4, Runnable var6);

    public void runTimer(Plugin var1, Runnable var2, long var3, long var5);

    public void runAsyncTimer(Plugin var1, Runnable var2, long var3, long var5);

    public void cancelAll(Plugin var1);
}

