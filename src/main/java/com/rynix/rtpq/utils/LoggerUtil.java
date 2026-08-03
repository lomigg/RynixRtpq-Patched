/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.bukkit.Bukkit
 */
package com.rynix.rtpq.utils;

import java.util.logging.Logger;
import org.bukkit.Bukkit;

public final class LoggerUtil {
    private static final String PREFIX = "[RynixRtpq] ";
    private static Logger logger;
    private static final String VERSION = "2.1.2-patched";

    private LoggerUtil() {
    }

    public static void init(Logger bukkitLogger) {
        logger = bukkitLogger;
    }

    public static void info(String msg) {
        if (logger != null) {
            logger.info(PREFIX + msg);
        } else {
            Bukkit.getLogger().info(PREFIX + msg);
        }
    }

    public static void warn(String msg) {
        if (logger != null) {
            logger.warning(PREFIX + msg);
        } else {
            Bukkit.getLogger().warning(PREFIX + msg);
        }
    }

    public static void error(String msg) {
        if (logger != null) {
            logger.severe(PREFIX + msg);
        } else {
            Bukkit.getLogger().severe(PREFIX + msg);
        }
    }

    public static void debug(String msg, boolean debugEnabled) {
        if (debugEnabled) {
            LoggerUtil.info("[DEBUG] " + msg);
        }
    }

    public static void logStartup() {
        LoggerUtil.info("v2.1.2-patched enabled. RTPQ Queue plugin.");
    }

    public static void logShutdown() {
        LoggerUtil.info("v2.1.2-patched disabled.");
    }

    public static void logAuthor() {
    }
}

