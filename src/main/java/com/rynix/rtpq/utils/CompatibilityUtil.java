/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.bukkit.Bukkit
 */
package com.rynix.rtpq.utils;

import org.bukkit.Bukkit;

public final class CompatibilityUtil {
    private CompatibilityUtil() {
    }

    public static String getJavaVersion() {
        return System.getProperty("java.version", "unknown");
    }

    public static int getJavaMajorVersion() {
        String version = System.getProperty("java.version");
        if (version == null) {
            return -1;
        }
        try {
            if (version.startsWith("1.")) {
                return Integer.parseInt(version.substring(2, 3));
            }
            int dot = version.indexOf(".");
            if (dot != -1) {
                return Integer.parseInt(version.substring(0, dot));
            }
            return Integer.parseInt(version);
        }
        catch (Exception e) {
            return -1;
        }
    }

    public static boolean isJava21Plus() {
        return CompatibilityUtil.getJavaMajorVersion() >= 21;
    }

    public static boolean isJavaSupported() {
        int major = CompatibilityUtil.getJavaMajorVersion();
        return major >= 8;
    }

    public static String getMinecraftVersion() {
        try {
            return Bukkit.getBukkitVersion();
        }
        catch (Exception e) {
            return Bukkit.getVersion();
        }
    }

    public static String getServerType() {
        try {
            if (Class.forName("io.papermc.paper.threadedregions.RegionizedServer") != null) {
                return "Folia";
            }
        }
        catch (ClassNotFoundException classNotFoundException) {
            // empty catch block
        }
        try {
            if (Bukkit.getName().toLowerCase().contains("paper")) {
                return "Paper";
            }
            if (Bukkit.getName().toLowerCase().contains("purpur")) {
                return "Purpur";
            }
            if (Bukkit.getName().toLowerCase().contains("spigot")) {
                return "Spigot";
            }
            if (Bukkit.getName().toLowerCase().contains("bukkit")) {
                return "Bukkit";
            }
        }
        catch (Exception exception) {
            // empty catch block
        }
        return Bukkit.getName();
    }

    public static void logCompatibility() {
        String javaVer = CompatibilityUtil.getJavaVersion();
        int javaMajor = CompatibilityUtil.getJavaMajorVersion();
        String mcVer = CompatibilityUtil.getMinecraftVersion();
        String serverType = CompatibilityUtil.getServerType();
        // Trimmed to a single summary line. Removed ASCII-art banners and author
        // promotion that were noise on production server consoles.
        String scheduler = serverType.equals("Folia") ? "FoliaScheduler" : "PaperScheduler";
        Bukkit.getConsoleSender().sendMessage(
                "\u00a78[\u00a7bRynixRtpq\u00a78] \u00a77Java " + javaVer
                        + " \u00a78|\u00a77 MC " + mcVer
                        + " \u00a78|\u00a77 Server: " + serverType
                        + " \u00a78|\u00a7a using " + scheduler);
        if (javaMajor < 21) {
            Bukkit.getConsoleSender().sendMessage(
                    "\u00a78[\u00a7bRynixRtpq\u00a78] \u00a7eJava " + javaMajor
                            + " is legacy-supported but Java 21+ is recommended.");
        }
    }

    public static boolean isModernMinecraft() {
        try {
            Class.forName("org.bukkit.persistence.PersistentDataContainer");
            return true;
        }
        catch (ClassNotFoundException e) {
            return false;
        }
    }
}

