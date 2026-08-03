/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.bukkit.Sound
 *  org.bukkit.entity.Player
 */
package com.rynix.rtpq.utils;

import com.rynix.rtpq.RynixRtpqPlugin;
import com.rynix.rtpq.config.ConfigManager;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

public class SoundManager {
    private final RynixRtpqPlugin plugin;

    public SoundManager(RynixRtpqPlugin plugin) {
        this.plugin = plugin;
    }

    public void playSound(Player player, String ... keys) {
        if (player == null) {
            return;
        }
        for (String key : keys) {
            ConfigManager.SoundConfig sc = this.plugin.getConfigManager().getSound(key);
            if (sc == null) continue;
            try {
                Sound sound = Sound.valueOf((String)sc.name.toUpperCase());
                player.playSound(player.getLocation(), sound, sc.volume, sc.pitch);
                return;
            }
            catch (Exception e) {
                try {
                    Sound sound = Sound.valueOf((String)sc.name);
                    player.playSound(player.getLocation(), sound, sc.volume, sc.pitch);
                    return;
                }
                catch (Exception exception) {
                    // empty catch block
                }
            }
        }
    }

    public void playCommandSound(Player player) {
        this.playSound(player, "command", "click");
    }

    public void playJoinSound(Player player) {
        this.playSound(player, "join", "success");
    }

    public void playLeaveSound(Player player) {
        this.playSound(player, "leave", "break");
    }

    public void playTeleportSound(Player player) {
        this.playSound(player, "teleport", "command");
    }

    public void playSuccessSound(Player player) {
        this.playSound(player, "success", "join");
    }

    public void playClickSound(Player player) {
        this.playSound(player, "click", "command");
    }
}

