/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.bukkit.command.Command
 *  org.bukkit.command.CommandExecutor
 *  org.bukkit.command.CommandSender
 *  org.bukkit.command.TabCompleter
 *  org.bukkit.entity.Player
 */
package com.rynix.rtpq.commands;

import com.rynix.rtpq.RynixRtpqPlugin;
import com.rynix.rtpq.utils.ChatUtil;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class RynixRtpqCommand
implements CommandExecutor,
TabCompleter {
    private final RynixRtpqPlugin plugin;

    public RynixRtpqCommand(RynixRtpqPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub;
        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                this.sendHelp(sender);
                return true;
            }
            Player player = (Player)sender;
            this.plugin.getGui().openGUI(player);
            this.plugin.getSoundManager().playCommandSound(player);
            return true;
        }
        switch (sub = args[0].toLowerCase()) {
            case "gui": 
            case "menu": 
            case "open": {
                if (!(sender instanceof Player)) {
                    ChatUtil.sendRaw(sender, "&cPlayer only!");
                    return true;
                }
                Player player = (Player)sender;
                this.plugin.getGui().openGUI(player);
                this.plugin.getSoundManager().playCommandSound(player);
                break;
            }
            case "accept": {
                if (!(sender instanceof Player)) {
                    return true;
                }
                Player player = (Player)sender;
                if (args.length < 2) {
                    ChatUtil.send((CommandSender)player, "&cB\u1ea1n c\u1ea7n ch\u1ec9 r\u00f5 t\u00ean ng\u01b0\u1eddi m\u1eddi! Click trong tin nh\u1eafn m\u1eddi \u0111\u1ec3 ch\u1ea5p nh\u1eadn.");
                    break;
                }
                this.plugin.getInviteManager().acceptInvite(player, args[1]);
                break;
            }
            case "reload": {
                if (!(sender.hasPermission("rynixrtpq.admin") || sender.hasPermission("rtpqueue.admin") || sender.hasPermission("rtpq.admin"))) {
                    ChatUtil.sendRaw(sender, "&cNo permission!");
                    return true;
                }
                this.plugin.getConfigManager().load();
                ChatUtil.setPrefix(this.plugin.getConfigManager().getPrefix());
                ChatUtil.send(sender, this.plugin.getConfigManager().getMessage("reload"));
                if (!(sender instanceof Player)) break;
                Player p = (Player)sender;
                this.plugin.getSoundManager().playSound(p, "success");
                break;
            }
            case "clear": {
                if (!(sender.hasPermission("rynixrtpq.admin") || sender.hasPermission("rtpqueue.admin") || sender.hasPermission("rtpq.admin"))) {
                    ChatUtil.sendRaw(sender, "&cNo permission!");
                    return true;
                }
                int count = this.plugin.getQueueManager().getTotalQueueSize();
                this.plugin.getQueueManager().clearQueue();
                ChatUtil.send(sender, "&a\u0110\u00e3 x\u00f3a &e" + count + " &ang\u01b0\u1eddi trong queue | RynixRtpq");
                break;
            }
            case "list": 
            case "stats": 
            case "duo": 
            case "info": {
                this.sendStats(sender);
                break;
            }
            default: {
                if (sender instanceof Player) {
                    Player player = (Player)sender;
                    this.plugin.getGui().openGUI(player);
                    break;
                }
                this.sendHelp(sender);
            }
        }
        return true;
    }

    private void sendStats(CommandSender sender) {
        ChatUtil.sendRaw(sender, "&8&m\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501");
        ChatUtil.sendRaw(sender, "&b&lRynixRtpq &d&lRTPQ &8v2.1.2");
        ChatUtil.sendRaw(sender, "&7Config b\u1ea1n g\u1eedi \u0111\u00e3 c\u00f3 GUI s\u1eb5n");
        ChatUtil.sendRaw(sender, "&e/rtpq &7v\u00e0 &e/rtpqueue &7\u0111\u1ec1u m\u1edf GUI");
        ChatUtil.sendRaw(sender, "&7Click trong GUI \u0111\u1ec3 Join/Leave/World/Invite");
        ChatUtil.sendRaw(sender, "&7Kh\u00f4ng c\u1ea7n g\u00f5 &c/rtpq invite &7- ch\u1ec9 c\u1ea7n click NETHER_STAR trong GUI");
        ChatUtil.sendRaw(sender, "&7Queue: &e" + this.plugin.getQueueManager().getTotalQueueSize() + "&7/&e" + this.plugin.getConfigManager().getMaxQueueSize());
        ChatUtil.sendRaw(sender, "&8&m\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501");
    }

    private void sendHelp(CommandSender sender) {
        ChatUtil.sendRaw(sender, "&8&m\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501");
        ChatUtil.sendRaw(sender, "\u00a7b  RynixRtpq v2.1.2 - GUI Mode");
        ChatUtil.sendRaw(sender, "\u00a77  Config c\u00f3 GUI s\u1eb5n, rtpq rtpqueue m\u1edf GUI");
        ChatUtil.sendRaw(sender, "&8&m\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501");
        ChatUtil.sendRaw(sender, "&e/rtpq &7- M\u1edf GUI RTPQ Queue (ch\u00ednh)");
        ChatUtil.sendRaw(sender, "&e/rtpqueue &7- M\u1edf GUI RTPQ Queue");
        ChatUtil.sendRaw(sender, "&7Trong GUI:");
        ChatUtil.sendRaw(sender, "&a - GREEN: Join queue");
        ChatUtil.sendRaw(sender, "&c - RED: Leave queue");
        ChatUtil.sendRaw(sender, "&a - GRASS_BLOCK: Ch\u1ecdn world");
        ChatUtil.sendRaw(sender, "&b - BOOK: Xem queue {count}");
        ChatUtil.sendRaw(sender, "&e - NETHER_STAR: M\u1edf Invite Menu -> Click \u0111\u1ea7u player \u0111\u1ec3 m\u1eddi duo");
        ChatUtil.sendRaw(sender, "&7Kh\u00f4ng c\u1ea7n l\u1ec7nh invite, ch\u1ec9 click trong GUI!");
        ChatUtil.sendRaw(sender, "&8&m\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501\u2501");
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> subs = Arrays.asList("gui", "reload", "clear", "list", "stats", "accept");
        if (args.length == 1) {
            ArrayList<String> result = new ArrayList<String>();
            String input = args[0].toLowerCase();
            for (String s : subs) {
                if (!s.startsWith(input)) continue;
                result.add(s);
            }
            return result;
        }
        return new ArrayList<String>();
    }
}

