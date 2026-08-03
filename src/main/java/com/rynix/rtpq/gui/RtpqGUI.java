/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.bukkit.Bukkit
 *  org.bukkit.Material
 *  org.bukkit.entity.Entity
 *  org.bukkit.entity.Player
 *  org.bukkit.inventory.Inventory
 *  org.bukkit.inventory.ItemStack
 *  org.bukkit.inventory.meta.ItemMeta
 *  org.bukkit.inventory.meta.SkullMeta
 *  org.bukkit.plugin.Plugin
 */
package com.rynix.rtpq.gui;

import com.rynix.rtpq.RynixRtpqPlugin;
import com.rynix.rtpq.config.ConfigManager;
import com.rynix.rtpq.queue.QueuedPlayer;
import com.rynix.rtpq.utils.ChatUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.Plugin;

public class RtpqGUI {
    private final RynixRtpqPlugin plugin;
    private final ConfigManager configManager;
    private ItemStack fillerCache;

    public RtpqGUI(RynixRtpqPlugin plugin) {
        this.plugin = plugin;
        this.configManager = plugin.getConfigManager();
        this.cacheFiller();
    }

    private void cacheFiller() {
        block3: {
            try {
                String matName = this.configManager.isMenuFillerEnable() ? this.configManager.getMenuFillerMaterial() : "BLACK_STAINED_GLASS_PANE";
                Material mat = Material.valueOf((String)matName);
                this.fillerCache = new ItemStack(mat);
                ItemMeta meta = this.fillerCache.getItemMeta();
                if (meta != null) {
                    meta.setDisplayName(" ");
                    this.fillerCache.setItemMeta(meta);
                }
            }
            catch (Exception e) {
                this.fillerCache = new ItemStack(Material.BLACK_STAINED_GLASS_PANE);
                ItemMeta meta = this.fillerCache.getItemMeta();
                if (meta == null) break block3;
                meta.setDisplayName(" ");
                this.fillerCache.setItemMeta(meta);
            }
        }
    }

    public void openGUI(Player player) {
        Inventory inv = this.createInventory(player);
        this.plugin.getScheduler().runForEntity((Plugin)this.plugin, (Entity)player, () -> player.openInventory(inv));
    }

    private Inventory createInventory(Player viewer) {
        String title = ChatUtil.color(this.configManager.getMenuTitle());
        int size = this.configManager.getMenuSize();
        if (size % 9 != 0) {
            size = 27;
        }
        Inventory inv = Bukkit.createInventory(null, (int)size, (String)title);
        if (this.configManager.isMenuFillerEnable() && this.fillerCache != null) {
            for (int i = 0; i < size; ++i) {
                int slotCheck = i;
                boolean used = false;
                for (ConfigManager.MenuItem mi : this.configManager.getMenuItems().values()) {
                    if (mi.slot != slotCheck) continue;
                    used = true;
                    break;
                }
                if (used) continue;
                inv.setItem(i, this.fillerCache);
            }
        }
        for (ConfigManager.MenuItem menuItem : this.configManager.getMenuItems().values()) {
            ItemStack item = this.buildMenuItem(menuItem, viewer);
            if (menuItem.slot < 0 || menuItem.slot >= size) continue;
            inv.setItem(menuItem.slot, item);
        }
        return inv;
    }

    private ItemStack buildMenuItem(ConfigManager.MenuItem menuItem, Player viewer) {
        String finalWorld;
        ConfigManager.WorldConfig wc;
        Material mat;
        try {
            mat = Material.valueOf((String)menuItem.material.toUpperCase());
        }
        catch (Exception e) {
            mat = Material.STONE;
        }
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }
        String display = menuItem.displayName;
        ArrayList<String> lore = new ArrayList<String>(menuItem.lore);
        int total = this.plugin.getQueueManager().getTotalQueueSize();
        String world = this.configManager.getWorldDefault();
        QueuedPlayer qp = this.plugin.getQueueManager().getQueuedPlayer(viewer.getUniqueId());
        if (qp != null) {
            world = qp.getWorldName();
        }
        int require = (wc = this.configManager.getWorldConfig(finalWorld = world)) != null ? wc.require : this.configManager.getDuoSize();
        long worldCount = this.plugin.getQueueManager().getQueueSnapshot().stream().filter(q -> q.getWorldName().equalsIgnoreCase(finalWorld)).count();
        int need = Math.max(0, require - (int)worldCount);
        int pos = this.plugin.getQueueManager().getPosition(viewer.getUniqueId());
        if (pos == -1) {
            pos = total + 1;
        }
        HashMap<String, String> placeholders = new HashMap<String, String>();
        placeholders.put("world", finalWorld);
        placeholders.put("count", String.valueOf(total));
        placeholders.put("need", String.valueOf(need));
        placeholders.put("require", String.valueOf(require));
        placeholders.put("position", String.valueOf(pos));
        placeholders.put("interval", String.valueOf(wc != null ? wc.interval : this.configManager.getQueueDelay()));
        placeholders.put("radius", wc != null ? String.valueOf(wc.maxRadius) : "500");
        placeholders.put("x", wc != null ? String.valueOf(wc.centerX) : "0");
        placeholders.put("z", wc != null ? String.valueOf(wc.centerZ) : "0");
        placeholders.put("spread", String.valueOf(this.configManager.getDuoSpreadDistance()));
        display = this.replacePlaceholders(display, placeholders);
        meta.setDisplayName(ChatUtil.color(display));
        ArrayList<String> newLore = new ArrayList<String>();
        for (String line : lore) {
            newLore.add(ChatUtil.color(this.replacePlaceholders(line, placeholders)));
        }
        meta.setLore(newLore);
        item.setItemMeta(meta);
        return item;
    }

    private String replacePlaceholders(String text, Map<String, String> map) {
        if (text == null) {
            return "";
        }
        for (Map.Entry<String, String> e : map.entrySet()) {
            text = text.replace("{" + e.getKey() + "}", e.getValue());
            text = text.replace("${" + e.getKey() + "}", e.getValue());
        }
        return text;
    }

    private ItemStack createInfoItem(Player viewer) {
        return new ItemStack(Material.CLOCK);
    }

    private ItemStack createJoinItem(Player viewer) {
        return new ItemStack(Material.ENDER_EYE);
    }

    private ItemStack createLeaveItem(Player viewer) {
        return new ItemStack(Material.BARRIER);
    }

    private ItemStack createWorldItem(ConfigManager.WorldConfig wc) {
        return new ItemStack(Material.GRASS_BLOCK);
    }

    private ItemStack createPlayerHeadItem(QueuedPlayer qp, int position) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta)head.getItemMeta();
        if (meta != null) {
            try {
                meta.setOwningPlayer(Bukkit.getOfflinePlayer((UUID)qp.getUuid()));
            }
            catch (Exception exception) {
                // empty catch block
            }
            meta.setDisplayName(ChatUtil.color("&e" + qp.getName()));
            head.setItemMeta((ItemMeta)meta);
        }
        return head;
    }

    private ItemStack createRefreshItem() {
        return new ItemStack(Material.SUNFLOWER);
    }

    private ItemStack createCloseItem() {
        return new ItemStack(Material.REDSTONE);
    }
}

