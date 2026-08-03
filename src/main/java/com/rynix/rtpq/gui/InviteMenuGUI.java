/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.bukkit.Bukkit
 *  org.bukkit.Material
 *  org.bukkit.OfflinePlayer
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
import com.rynix.rtpq.utils.ChatUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.Plugin;

public class InviteMenuGUI {
    private final RynixRtpqPlugin plugin;
    private final ConfigManager configManager;
    private final Map<UUID, Integer> playerPages = new HashMap<UUID, Integer>();

    public InviteMenuGUI(RynixRtpqPlugin plugin) {
        this.plugin = plugin;
        this.configManager = plugin.getConfigManager();
    }

    public void openGUI(Player player, int page) {
        String title = ChatUtil.color(this.configManager.getInviteMenuTitle());
        int size = this.configManager.getInviteMenuSize();
        if (size % 9 != 0) {
            size = 54;
        }
        Inventory inv = Bukkit.createInventory(null, (int)size, (String)title);
        if (this.configManager.isInviteMenuFillerEnable()) {
            try {
                Material fillerMat = Material.valueOf((String)this.configManager.getInviteMenuFillerMaterial());
                ItemStack filler = new ItemStack(fillerMat);
                ItemMeta meta = filler.getItemMeta();
                if (meta != null) {
                    meta.setDisplayName(" ");
                    filler.setItemMeta(meta);
                }
                for (int i = 0; i < size; ++i) {
                    inv.setItem(i, filler);
                }
            }
            catch (Exception fillerMat) {
                // empty catch block
            }
        }
        ArrayList<Player> online = new ArrayList<Player>(Bukkit.getOnlinePlayers());
        online.removeIf(p -> p.getUniqueId().equals(player.getUniqueId()));
        int perPage = size - 9;
        int maxPage = (int)Math.ceil((double)online.size() / (double)perPage);
        if (maxPage == 0) {
            maxPage = 1;
        }
        if (page < 0) {
            page = 0;
        }
        if (page >= maxPage) {
            page = maxPage - 1;
        }
        this.playerPages.put(player.getUniqueId(), page);
        int start = page * perPage;
        int end = Math.min(start + perPage, online.size());
        for (int i = start; i < end; ++i) {
            Player target = (Player)online.get(i);
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta)head.getItemMeta();
            if (meta != null) {
                try {
                    meta.setOwningPlayer((OfflinePlayer)target);
                }
                catch (Exception exception) {
                    // empty catch block
                }
                meta.setDisplayName(ChatUtil.color("&e" + target.getName()));
                meta.setLore(List.of(ChatUtil.color("&7Click \u0111\u1ec3 m\u1eddi"), ChatUtil.color("&7C\u00f9ng tele 1 ch\u1ed7 v\u1edbi b\u1ea1n"), ChatUtil.color("&8" + String.valueOf(target.getUniqueId()))));
                head.setItemMeta((ItemMeta)meta);
            }
            inv.setItem(i - start, head);
        }
        ConfigManager.MenuItem nextItem = this.configManager.getInviteNextItem();
        ConfigManager.MenuItem prevItem = this.configManager.getInvitePrevItem();
        ConfigManager.MenuItem closeItem = this.configManager.getInviteCloseItem();
        if (nextItem != null && page < maxPage - 1) {
            inv.setItem(nextItem.slot, this.buildItem(nextItem));
        }
        if (prevItem != null && page > 0) {
            inv.setItem(prevItem.slot, this.buildItem(prevItem));
        }
        if (closeItem != null) {
            inv.setItem(closeItem.slot, this.buildItem(closeItem));
        } else {
            ItemStack close = new ItemStack(Material.BARRIER);
            ItemMeta meta = close.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(ChatUtil.color("&c\u0110\u00f3ng"));
                close.setItemMeta(meta);
            }
            inv.setItem(49, close);
        }
        this.plugin.getScheduler().runForEntity((Plugin)this.plugin, (Entity)player, () -> player.openInventory(inv));
    }

    public void openGUI(Player player) {
        this.openGUI(player, this.playerPages.getOrDefault(player.getUniqueId(), 0));
    }

    public int getPage(Player player) {
        return this.playerPages.getOrDefault(player.getUniqueId(), 0);
    }

    private ItemStack buildItem(ConfigManager.MenuItem menuItem) {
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
        meta.setDisplayName(ChatUtil.color(menuItem.displayName));
        ArrayList<String> lore = new ArrayList<String>();
        for (String line : menuItem.lore) {
            lore.add(ChatUtil.color(line));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }
}

