/*
 * Decompiled with CFR 0.152.
 */
package com.rynix.rtpq.queue;

import java.util.UUID;

public class QueuedPlayer {
    private final UUID uuid;
    private final String name;
    private final String worldName;
    private final long joinTime;
    private final boolean priority;
    private int attempts;

    public QueuedPlayer(UUID uuid, String name, String worldName, boolean priority) {
        this.uuid = uuid;
        this.name = name;
        this.worldName = worldName;
        this.joinTime = System.currentTimeMillis();
        this.priority = priority;
        this.attempts = 0;
    }

    public UUID getUuid() {
        return this.uuid;
    }

    public String getName() {
        return this.name;
    }

    public String getWorldName() {
        return this.worldName;
    }

    public long getJoinTime() {
        return this.joinTime;
    }

    public boolean isPriority() {
        return this.priority;
    }

    public int getAttempts() {
        return this.attempts;
    }

    public void incrementAttempts() {
        ++this.attempts;
    }

    public long getWaitTimeSeconds() {
        return (System.currentTimeMillis() - this.joinTime) / 1000L;
    }
}

