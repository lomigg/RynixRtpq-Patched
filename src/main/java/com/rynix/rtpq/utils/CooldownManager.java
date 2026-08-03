/*
 * Decompiled with CFR 0.152.
 */
package com.rynix.rtpq.utils;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class CooldownManager {
    private final Map<UUID, Long> cooldowns = new ConcurrentHashMap<UUID, Long>();

    public void setCooldown(UUID uuid, int seconds) {
        this.cooldowns.put(uuid, System.currentTimeMillis() + (long)seconds * 1000L);
    }

    public boolean hasCooldown(UUID uuid) {
        Long expire = this.cooldowns.get(uuid);
        if (expire == null) {
            return false;
        }
        if (System.currentTimeMillis() > expire) {
            this.cooldowns.remove(uuid);
            return false;
        }
        return true;
    }

    public long getRemaining(UUID uuid) {
        Long expire = this.cooldowns.get(uuid);
        if (expire == null) {
            return 0L;
        }
        long rem = (expire - System.currentTimeMillis()) / 1000L;
        return Math.max(0L, rem);
    }

    public void removeCooldown(UUID uuid) {
        this.cooldowns.remove(uuid);
    }

    public void clear() {
        this.cooldowns.clear();
    }

    public void cleanup() {
        long now = System.currentTimeMillis();
        this.cooldowns.entrySet().removeIf(e -> (Long)e.getValue() < now);
    }
}

