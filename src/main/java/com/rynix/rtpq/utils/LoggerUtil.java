/*
 * Decompiled with CFR 0.152.
 *
 * Could not load the following classes:
 *   org.bukkit.Bukkit
 *   org.bukkit.command.ConsoleCommandSender
 */
package com.rynix.rtpq.utils;

import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.command.ConsoleCommandSender;

public final class LoggerUtil {
    private static final String PREFIX = "[RynixRtpq] ";
    private static Logger logger;
    private static final String VERSION = "2.1.1-patched";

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
            info("[DEBUG] " + msg);
        }
    }

    /**
     * Trimmed from a ~32 line ASCII-art banner to a single concise line.
     * The previous version polluted server console output with author
     * self-promotion that has no operational value.
     */
    public static void logStartup() {
        info("v" + VERSION + " enabled. Duo RTP queue plugin.");
    }

    public static void logShutdown() {
        info("v" + VERSION + " disabled.");
    }

    /**
     * Removed: previously printed a console line advertising "Plugin by RinZz - Rynix Studio".
     * No operational value; kept as a no-op for backward call-site compatibility.
     */
    public static void logAuthor() {
        // intentionally no-op
    }
}
