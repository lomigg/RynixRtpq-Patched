/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.bukkit.Bukkit
 *  org.bukkit.ChatColor
 *  org.bukkit.Material
 *  org.bukkit.command.CommandSender
 *  org.bukkit.entity.Entity
 *  org.bukkit.entity.HumanEntity
 *  org.bukkit.entity.Player
 *  org.bukkit.event.EventHandler
 *  org.bukkit.event.Listener
 *  org.bukkit.event.inventory.InventoryClickEvent
 *  org.bukkit.inventory.ItemStack
 *  org.bukkit.plugin.Plugin
 */
package com.rynix.rtpq.gui;

import com.rynix.rtpq.RynixRtpqPlugin;
import com.rynix.rtpq.config.ConfigManager;
import com.rynix.rtpq.gui.InviteMenuGUI;
import com.rynix.rtpq.gui.RtpqGUI;
import com.rynix.rtpq.gui.WorldMenuGUI;
import com.rynix.rtpq.utils.ChatUtil;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

public class GUIListener
implements Listener {
    private final RynixRtpqPlugin plugin;
    private final RtpqGUI mainGui;
    private final WorldMenuGUI worldMenuGUI;
    private final InviteMenuGUI inviteMenuGUI;

    public GUIListener(RynixRtpqPlugin plugin, RtpqGUI mainGui, WorldMenuGUI worldMenuGUI, InviteMenuGUI inviteMenuGUI) {
        this.plugin = plugin;
        this.mainGui = mainGui;
        this.worldMenuGUI = worldMenuGUI;
        this.inviteMenuGUI = inviteMenuGUI;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent e) {
        HumanEntity humanEntity = e.getWhoClicked();
        if (!(humanEntity instanceof Player)) {
            return;
        }
        Player player = (Player)humanEntity;
        String title = e.getView().getTitle();
        String mainTitle = ChatUtil.color(this.plugin.getConfigManager().getMenuTitle());
        String worldTitle = ChatUtil.color(this.plugin.getConfigManager().getWorldMenuTitle());
        String inviteTitle = ChatUtil.color(this.plugin.getConfigManager().getInviteMenuTitle());
        boolean isMain = title.equals(mainTitle);
        boolean isWorld = title.equals(worldTitle);
        boolean isInvite = title.equals(inviteTitle);
        if (!(isMain || isWorld || isInvite)) {
            return;
        }
        e.setCancelled(true);
        ItemStack clicked = e.getCurrentItem();
        if (clicked == null || clicked.getType().isAir()) {
            return;
        }
        this.plugin.getSoundManager().playSound(player, "click");
        int slot = e.getSlot();
        if (isMain) {
            this.handleMainMenuClick(player, slot, clicked);
        } else if (isWorld) {
            this.handleWorldMenuClick(player, clicked);
        } else if (isInvite) {
            this.handleInviteMenuClick(player, slot, clicked);
        }
    }

    private void handleMainMenuClick(Player player, int slot, ItemStack clicked) {
        ConfigManager configManager = this.plugin.getConfigManager();
        for (ConfigManager.MenuItem item : configManager.getMenuItems().values()) {
            String key;
            if (item.slot != slot) continue;
            switch (key = item.key.toLowerCase()) {
                case "leave": {
                    this.plugin.getQueueManager().removeFromQueue(player.getUniqueId());
                    this.plugin.getScheduler().runDelayedForEntity((Plugin)this.plugin, (Entity)player, () -> this.mainGui.openGUI(player), 5L, () -> {});
                    break;
                }
                case "join": {
                    if (this.plugin.getQueueManager().isInQueue(player.getUniqueId())) {
                        ChatUtil.send((CommandSender)player, configManager.getMessage("already"));
                    } else if (configManager.isCooldownEnabled() && this.plugin.getCooldownManager().hasCooldown(player.getUniqueId()) && !player.hasPermission("rynixrtpq.bypass.cooldown") && !player.hasPermission("rtpqueue.bypass.cooldown") && !player.hasPermission("rtpq.bypass.cooldown")) {
                        long rem = this.plugin.getCooldownManager().getRemaining(player.getUniqueId());
                        ChatUtil.send((CommandSender)player, configManager.getMessage("cooldown", Map.of("time", String.valueOf(rem))));
                    } else {
                        this.plugin.getQueueManager().addToQueue(player, configManager.getWorldDefault());
                    }
                    this.plugin.getScheduler().runDelayedForEntity((Plugin)this.plugin, (Entity)player, () -> this.mainGui.openGUI(player), 5L, () -> {});
                    break;
                }
                case "world": {
                    this.worldMenuGUI.openGUI(player);
                    break;
                }
                case "queue": {
                    this.mainGui.openGUI(player);
                    break;
                }
                case "invite": {
                    if (!this.plugin.getQueueManager().isInQueue(player.getUniqueId())) {
                        ChatUtil.send((CommandSender)player, configManager.getMessage("include"));
                        return;
                    }
                    this.inviteMenuGUI.openGUI(player, 0);
                    break;
                }
                case "duo-info": {
                    this.mainGui.openGUI(player);
                    break;
                }
                default: {
                    if (clicked.getType() != Material.BARRIER) break;
                    player.closeInventory();
                }
            }
            return;
        }
        if (clicked.getType() != Material.BARRIER && (clicked.getType() != Material.RED_STAINED_GLASS_PANE || !ChatUtil.color(clicked.getItemMeta() != null ? clicked.getItemMeta().getDisplayName() : "").toLowerCase().contains("close")) && !clicked.getType().name().contains("RED") || configManager.getMenuItems().values().stream().noneMatch(mi -> mi.slot == slot)) {
            // empty if block
        }
    }

    private void handleWorldMenuClick(Player player, ItemStack clicked) {
        if (clicked.getItemMeta() == null) {
            return;
        }
        String display = ChatUtil.color(clicked.getItemMeta().getDisplayName());
        for (ConfigManager.WorldConfig wc : this.plugin.getConfigManager().getWorldConfigs().values()) {
            if (!display.toLowerCase().contains(wc.name.toLowerCase())) continue;
            if (this.plugin.getQueueManager().isInQueue(player.getUniqueId())) {
                ChatUtil.send((CommandSender)player, this.plugin.getConfigManager().getMessage("already"));
            } else {
                this.plugin.getQueueManager().addToQueue(player, wc.name);
            }
            player.closeInventory();
            this.plugin.getScheduler().runDelayedForEntity((Plugin)this.plugin, (Entity)player, () -> this.mainGui.openGUI(player), 10L, () -> {});
            return;
        }
    }

    private void handleInviteMenuClick(Player player, int slot, ItemStack clicked) {
        ConfigManager configManager = this.plugin.getConfigManager();
        ConfigManager.MenuItem nextItem = configManager.getInviteNextItem();
        ConfigManager.MenuItem prevItem = configManager.getInvitePrevItem();
        ConfigManager.MenuItem closeItem = configManager.getInviteCloseItem();
        if (nextItem != null && slot == nextItem.slot) {
            int currentPage = this.inviteMenuGUI.getPage(player);
            this.inviteMenuGUI.openGUI(player, currentPage + 1);
            return;
        }
        if (prevItem != null && slot == prevItem.slot) {
            int currentPage = this.inviteMenuGUI.getPage(player);
            this.inviteMenuGUI.openGUI(player, currentPage - 1);
            return;
        }
        if (closeItem != null && slot == closeItem.slot) {
            player.closeInventory();
            return;
        }
        if (slot == 49 && closeItem == null) {
            player.closeInventory();
            return;
        }
        if (clicked.getType() == Material.PLAYER_HEAD && clicked.getItemMeta() != null) {
            String display = clicked.getItemMeta().getDisplayName();
            String targetName = ChatColor.stripColor((String)display);
            if (targetName == null || targetName.isEmpty()) {
                return;
            }
            Player target = Bukkit.getPlayer((String)targetName);
            if (target == null && clicked.getItemMeta().getLore() != null) {
                for (String loreLine : clicked.getItemMeta().getLore()) {
                    String stripped = ChatColor.stripColor((String)loreLine);
                    if (stripped == null || stripped.length() <= 20) continue;
                    try {
                        UUID uuid = UUID.fromString(stripped);
                        target = Bukkit.getPlayer((UUID)uuid);
                        if (target == null) continue;
                        break;
                    }
                    catch (Exception exception) {
                    }
                }
            }
            if (target == null) {
                ChatUtil.send((CommandSender)player, this.plugin.getConfigManager().getMessage("non-player"));
                return;
            }
            this.plugin.getInviteManager().sendInvite(player, target);
            player.closeInventory();
        }
    }
}

