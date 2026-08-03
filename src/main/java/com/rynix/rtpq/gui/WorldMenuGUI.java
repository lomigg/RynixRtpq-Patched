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
 *  org.bukkit.plugin.Plugin
 */
package com.rynix.rtpq.gui;

import com.rynix.rtpq.RynixRtpqPlugin;
import com.rynix.rtpq.config.ConfigManager;
import com.rynix.rtpq.utils.ChatUtil;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

public class WorldMenuGUI {
    private final RynixRtpqPlugin plugin;
    private final ConfigManager configManager;

    public WorldMenuGUI(RynixRtpqPlugin plugin) {
        this.plugin = plugin;
        this.configManager = plugin.getConfigManager();
    }

    public void openGUI(Player player) {
        String title = ChatUtil.color(this.configManager.getWorldMenuTitle());
        int size = this.configManager.getWorldMenuSize();
        if (size % 9 != 0) {
            size = 9;
        }
        Inventory inv = Bukkit.createInventory(null, (int)size, (String)title);
        if (this.configManager.isWorldMenuFillerEnable()) {
            try {
                Material fillerMat = Material.valueOf((String)this.configManager.getWorldMenuFillerMaterial());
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
        int slot = 0;
        for (ConfigManager.WorldConfig wc : this.configManager.getWorldConfigs().values()) {
            if (slot >= size) break;
            ItemStack item = this.createWorldItem(wc);
            inv.setItem(slot, item);
            ++slot;
        }
        this.plugin.getScheduler().runForEntity((Plugin)this.plugin, (Entity)player, () -> player.openInventory(inv));
    }

    private ItemStack createWorldItem(ConfigManager.WorldConfig wc) {
        Material mat = Material.GRASS_BLOCK;
        Object display = "&a" + wc.name;
        List<String> lore = List.of("&fClick to select this world");
        try {
            mat = Material.GRASS_BLOCK;
            if (wc.name.toLowerCase().contains("nether")) {
                mat = Material.NETHERRACK;
            } else if (wc.name.toLowerCase().contains("end")) {
                mat = Material.END_STONE;
            }
        }
        catch (Exception exception) {
            // empty catch block
        }
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }
        String displayTemplate = this.plugin.getConfig().getString("world-menu.world.display_name", "&a{world}");
        display = displayTemplate.replace("{world}", wc.name);
        List<String> loreTemplate = this.plugin.getConfig().getStringList("world-menu.world.lore");
        if (loreTemplate.isEmpty()) {
            loreTemplate = Arrays.asList("&7Center: {x}, {z}", "&7Radius: {radius}", "&7Require: {require}");
        }
        HashMap<String, String> ph = new HashMap<String, String>();
        ph.put("world", wc.name);
        ph.put("x", String.valueOf(wc.centerX));
        ph.put("z", String.valueOf(wc.centerZ));
        ph.put("radius", String.valueOf(wc.maxRadius));
        ph.put("require", String.valueOf(wc.require));
        ph.put("interval", String.valueOf(wc.interval));
        meta.setDisplayName(ChatUtil.color(this.replace(ph, (String)display)));
        ArrayList<String> newLore = new ArrayList<String>();
        for (String line : loreTemplate) {
            newLore.add(ChatUtil.color(this.replace(ph, line)));
        }
        meta.setLore(newLore);
        item.setItemMeta(meta);
        return item;
    }

    private String replace(Map<String, String> map, String text) {
        for (Map.Entry<String, String> e : map.entrySet()) {
            text = text.replace("{" + e.getKey() + "}", e.getValue());
        }
        return text;
    }
}

