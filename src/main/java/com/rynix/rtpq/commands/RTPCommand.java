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
import java.util.Collections;
import java.util.List;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class RTPCommand
implements CommandExecutor,
TabCompleter {
    private final RynixRtpqPlugin plugin;

    public RTPCommand(RynixRtpqPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            ChatUtil.sendRaw(sender, "&cCh\u1ec9 ng\u01b0\u1eddi ch\u01a1i m\u1edbi d\u00f9ng \u0111\u01b0\u1ee3c!");
            return true;
        }
        Player player = (Player)sender;
        if (!(player.hasPermission("rynixrtpq.use") || player.hasPermission("rtpqueue.use") || player.hasPermission("rtpq.use") || player.hasPermission("mchashqueue.use"))) {
            ChatUtil.sendRaw((CommandSender)player, "&cB\u1ea1n kh\u00f4ng c\u00f3 quy\u1ec1n! &8| &bRynixRtpq");
            return true;
        }
        if (args.length >= 1 && args[0].equalsIgnoreCase("accept") && args.length >= 2) {
            this.plugin.getInviteManager().acceptInvite(player, args[1]);
            return true;
        }
        this.plugin.getGui().openGUI(player);
        this.plugin.getSoundManager().playCommandSound(player);
        return true;
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            if ("accept".startsWith(args[0].toLowerCase())) {
                return Collections.singletonList("accept");
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("accept")) {
            return null;
        }
        return Collections.emptyList();
    }
}

