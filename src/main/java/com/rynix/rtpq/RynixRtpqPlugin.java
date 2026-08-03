/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.bukkit.command.CommandExecutor
 *  org.bukkit.command.TabCompleter
 *  org.bukkit.event.Listener
 *  org.bukkit.plugin.Plugin
 *  org.bukkit.plugin.java.JavaPlugin
 */
package com.rynix.rtpq;

import com.rynix.rtpq.commands.RTPCommand;
import com.rynix.rtpq.commands.RynixRtpqCommand;
import com.rynix.rtpq.config.ConfigManager;
import com.rynix.rtpq.gui.GUIListener;
import com.rynix.rtpq.gui.InviteMenuGUI;
import com.rynix.rtpq.gui.RtpqGUI;
import com.rynix.rtpq.gui.WorldMenuGUI;
import com.rynix.rtpq.invite.InviteManager;
import com.rynix.rtpq.listeners.PlayerListener;
import com.rynix.rtpq.queue.QueueManager;
import com.rynix.rtpq.rtp.RTPService;
import com.rynix.rtpq.scheduler.FoliaScheduler;
import com.rynix.rtpq.scheduler.PaperScheduler;
import com.rynix.rtpq.scheduler.SchedulerAdapter;
import com.rynix.rtpq.utils.ChatUtil;
import com.rynix.rtpq.utils.CompatibilityUtil;
import com.rynix.rtpq.utils.CooldownManager;
import com.rynix.rtpq.utils.LoggerUtil;
import com.rynix.rtpq.utils.SoundManager;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.TabCompleter;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

public class RynixRtpqPlugin
extends JavaPlugin {
    private static RynixRtpqPlugin instance;
    private ConfigManager configManager;
    private QueueManager queueManager;
    private RTPService rtpService;
    private CooldownManager cooldownManager;
    private RtpqGUI gui;
    private WorldMenuGUI worldMenuGUI;
    private InviteMenuGUI inviteMenuGUI;
    private SchedulerAdapter scheduler;
    private InviteManager inviteManager;
    private SoundManager soundManager;
    private boolean isFolia = false;

    public void onLoad() {
        instance = this;
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            this.isFolia = true;
        }
        catch (ClassNotFoundException e) {
            this.isFolia = false;
        }
    }

    public void onEnable() {
        String hashCmd;
        LoggerUtil.init(this.getLogger());
        LoggerUtil.logStartup();
        CompatibilityUtil.logCompatibility();
        if (this.isFolia) {
            this.scheduler = new FoliaScheduler();
            LoggerUtil.info("Folia detected; using FoliaScheduler.");
        } else {
            this.scheduler = new PaperScheduler();
            LoggerUtil.info("Paper/Spigot detected; using PaperScheduler.");
        }
        this.configManager = new ConfigManager(this);
        this.configManager.load();
        ChatUtil.setPrefix(this.configManager.getPrefix());
        this.cooldownManager = new CooldownManager();
        this.queueManager = new QueueManager(this);
        this.rtpService = new RTPService(this);
        this.gui = new RtpqGUI(this);
        this.worldMenuGUI = new WorldMenuGUI(this);
        this.inviteMenuGUI = new InviteMenuGUI(this);
        this.inviteManager = new InviteManager(this);
        this.soundManager = new SoundManager(this);
        RTPCommand rtpqCmd = new RTPCommand(this);
        if (this.getCommand("rtpq") != null) {
            this.getCommand("rtpq").setExecutor((CommandExecutor)rtpqCmd);
            this.getCommand("rtpq").setTabCompleter((TabCompleter)rtpqCmd);
        }
        if (this.getCommand(hashCmd = this.configManager.getQueueHashCommand()) != null && !hashCmd.equalsIgnoreCase("rtpq") && !hashCmd.equalsIgnoreCase("rtpqueue")) {
            this.getCommand(hashCmd).setExecutor((CommandExecutor)rtpqCmd);
            this.getCommand(hashCmd).setTabCompleter((TabCompleter)rtpqCmd);
        }
        RynixRtpqCommand rtpqueueCmd = new RynixRtpqCommand(this);
        if (this.getCommand("rtpqueue") != null) {
            this.getCommand("rtpqueue").setExecutor((CommandExecutor)rtpqueueCmd);
            this.getCommand("rtpqueue").setTabCompleter((TabCompleter)rtpqueueCmd);
        }
        try {
            if (this.getCommand("rtp") != null && this.getCommand("rtp").getExecutor() == null) {
                this.getCommand("rtp").setExecutor((CommandExecutor)rtpqCmd);
                this.getCommand("rtp").setTabCompleter((TabCompleter)rtpqCmd);
            }
        }
        catch (Exception exception) {
            // empty catch block
        }
        this.getServer().getPluginManager().registerEvents((Listener)new PlayerListener(this), (Plugin)this);
        this.getServer().getPluginManager().registerEvents((Listener)new GUIListener(this, this.gui, this.worldMenuGUI, this.inviteMenuGUI), (Plugin)this);
        this.queueManager.startQueueTask();
        LoggerUtil.info("Enabled. Duo size: " + this.configManager.getDuoSize()
                + " | Worlds: " + this.configManager.getWorldConfigs().size()
                + " | Commands: /rtpq, /rtpqueue");
    }

    public void onDisable() {
        if (this.queueManager != null) {
            this.queueManager.clearQueue();
        }
        if (this.scheduler != null) {
            this.scheduler.cancelAll((Plugin)this);
        }
        LoggerUtil.logShutdown();
    }

    public static RynixRtpqPlugin getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() {
        return this.configManager;
    }

    public QueueManager getQueueManager() {
        return this.queueManager;
    }

    public RTPService getRTPService() {
        return this.rtpService;
    }

    public CooldownManager getCooldownManager() {
        return this.cooldownManager;
    }

    public RtpqGUI getGui() {
        return this.gui;
    }

    public WorldMenuGUI getWorldMenuGUI() {
        return this.worldMenuGUI;
    }

    public InviteMenuGUI getInviteMenuGUI() {
        return this.inviteMenuGUI;
    }

    public SchedulerAdapter getScheduler() {
        return this.scheduler;
    }

    public InviteManager getInviteManager() {
        return this.inviteManager;
    }

    public SoundManager getSoundManager() {
        return this.soundManager;
    }

    public boolean isFolia() {
        return this.isFolia;
    }
}

