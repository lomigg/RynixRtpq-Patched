/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.bukkit.ChatColor
 *  org.bukkit.command.CommandSender
 *  org.bukkit.entity.Player
 */
package com.rynix.rtpq.utils;

import java.lang.reflect.Method;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class ChatUtil {
    private static String prefix = "&8[&bRynixRtpq&8] &f";

    private ChatUtil() {
    }

    public static void setPrefix(String p) {
        prefix = p;
    }

    public static String color(String text) {
        if (text == null) {
            return "";
        }
        return ChatColor.translateAlternateColorCodes((char)'&', (String)text);
    }

    public static void send(CommandSender sender, String message) {
        if (message == null || message.isEmpty()) {
            return;
        }
        sender.sendMessage(ChatUtil.color(prefix + message));
    }

    public static void sendRaw(CommandSender sender, String message) {
        if (message == null || message.isEmpty()) {
            return;
        }
        sender.sendMessage(ChatUtil.color(message));
    }

    public static void sendActionBar(Player player, String message) {
        if (player == null || message == null) {
            return;
        }
        try {
            player.sendActionBar(ChatUtil.color(message));
        }
        catch (NoSuchMethodError e) {
            try {
                Object craftPlayer = player.getClass().getMethod("spigot", new Class[0]).invoke((Object)player, new Object[0]);
                Class<?> chatMessageType = Class.forName("net.md_5.bungee.api.ChatMessageType");
                Class<?> textComponent = Class.forName("net.md_5.bungee.api.chat.TextComponent");
                Object[] types = chatMessageType.getEnumConstants();
                Object actionBar = types.length > 1 ? types[1] : types[0];
                Method sendMethod = craftPlayer.getClass().getMethod("sendMessage", chatMessageType, Class.forName("net.md_5.bungee.api.chat.BaseComponent"));
                Object component = textComponent.getConstructor(String.class).newInstance(ChatUtil.color(message));
                sendMethod.invoke(craftPlayer, actionBar, component);
            }
            catch (Exception exception) {
                // empty catch block
            }
        }
    }

    public static String formatTime(long seconds) {
        if (seconds < 60L) {
            return seconds + "s";
        }
        long m = seconds / 60L;
        long s = seconds % 60L;
        if (s == 0L) {
            return m + "m";
        }
        return m + "m " + s + "s";
    }
}

