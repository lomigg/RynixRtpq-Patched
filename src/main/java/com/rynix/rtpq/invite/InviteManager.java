/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.md_5.bungee.api.chat.BaseComponent
 *  net.md_5.bungee.api.chat.ClickEvent
 *  net.md_5.bungee.api.chat.ClickEvent$Action
 *  net.md_5.bungee.api.chat.HoverEvent
 *  net.md_5.bungee.api.chat.HoverEvent$Action
 *  net.md_5.bungee.api.chat.TextComponent
 *  org.bukkit.Bukkit
 *  org.bukkit.command.CommandSender
 *  org.bukkit.entity.Player
 *  org.bukkit.plugin.Plugin
 */
package com.rynix.rtpq.invite;

import com.rynix.rtpq.RynixRtpqPlugin;
import com.rynix.rtpq.queue.QueuedPlayer;
import com.rynix.rtpq.utils.ChatUtil;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public class InviteManager {
    private final RynixRtpqPlugin plugin;
    private final Map<UUID, Map<UUID, Long>> invites = new ConcurrentHashMap<UUID, Map<UUID, Long>>();
    private final Map<UUID, Long> inviteCooldowns = new ConcurrentHashMap<UUID, Long>();

    public InviteManager(RynixRtpqPlugin plugin) {
        this.plugin = plugin;
        this.startCleanupTask();
    }

    private void startCleanupTask() {
        this.plugin.getScheduler().runTimer((Plugin)this.plugin, this::cleanup, 20L, 100L);
    }

    private void cleanup() {
        long now = System.currentTimeMillis();
        for (Map<UUID, Long> map : this.invites.values()) {
            map.entrySet().removeIf(e -> (Long)e.getValue() < now);
        }
        this.invites.entrySet().removeIf(e -> ((Map)e.getValue()).isEmpty());
        this.inviteCooldowns.entrySet().removeIf(e -> (Long)e.getValue() < now);
    }

    public boolean canInvite(UUID inviter) {
        Long expire = this.inviteCooldowns.get(inviter);
        if (expire == null) {
            return true;
        }
        return System.currentTimeMillis() > expire;
    }

    public long getCooldownRemaining(UUID inviter) {
        Long expire = this.inviteCooldowns.get(inviter);
        if (expire == null) {
            return 0L;
        }
        long rem = (expire - System.currentTimeMillis()) / 1000L;
        return Math.max(0L, rem);
    }

    public boolean hasInvite(UUID invited, UUID inviter) {
        Map<UUID, Long> map = this.invites.get(inviter);
        if (map == null) {
            return false;
        }
        Long expire = map.get(invited);
        if (expire == null) {
            return false;
        }
        if (System.currentTimeMillis() > expire) {
            map.remove(invited);
            return false;
        }
        return true;
    }

    public void sendInvite(Player inviter, Player target) {
        if (inviter == null || target == null) {
            return;
        }
        if (inviter.getUniqueId().equals(target.getUniqueId())) {
            ChatUtil.send((CommandSender)inviter, "&cB\u1ea1n kh\u00f4ng th\u1ec3 m\u1eddi ch\u00ednh m\u00ecnh!");
            return;
        }
        if (!this.canInvite(inviter.getUniqueId())) {
            long rem = this.getCooldownRemaining(inviter.getUniqueId());
            String msg = this.plugin.getConfigManager().getMessage("wait", Map.of("time", String.valueOf(rem)));
            ChatUtil.send((CommandSender)inviter, msg);
            return;
        }
        if (this.plugin.getQueueManager().isInQueue(target.getUniqueId())) {
            ChatUtil.send((CommandSender)inviter, this.plugin.getConfigManager().getMessage("already", Map.of()));
        }
        if (!this.plugin.getQueueManager().isInQueue(inviter.getUniqueId())) {
            ChatUtil.send((CommandSender)inviter, this.plugin.getConfigManager().getMessage("include"));
            return;
        }
        int inviteTime = this.plugin.getConfigManager().getQueueInviteTime();
        long expire = System.currentTimeMillis() + (long)inviteTime * 1000L;
        this.invites.computeIfAbsent(inviter.getUniqueId(), k -> new ConcurrentHashMap()).put(target.getUniqueId(), expire);
        this.inviteCooldowns.put(inviter.getUniqueId(), System.currentTimeMillis() + (long)this.plugin.getConfigManager().getQueueInviteCooldown() * 1000L);
        ChatUtil.send((CommandSender)inviter, this.plugin.getConfigManager().getMessage("invited", Map.of("friend", target.getName(), "time", String.valueOf(inviteTime))));
        String advEvent = this.plugin.getConfigManager().getMessage("advevent", Map.of("player", inviter.getName(), "time", String.valueOf(inviteTime)));
        try {
            String raw = ChatUtil.color(advEvent);
            TextComponent comp = new TextComponent(raw.replace("[Click Here]", "").replace("[&d&lClick Here&7]", ""));
            TextComponent clickPart = new TextComponent(ChatUtil.color(" &8[&d&lClick Here&8]"));
            clickPart.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/" + this.plugin.getConfigManager().getQueueHashCommand() + " accept " + inviter.getName()));
            TextComponent hoverText = new TextComponent(ChatUtil.color("&aClick \u0111\u1ec3 c\u00f9ng \u0111i " + inviter.getName()));
            clickPart.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new BaseComponent[]{hoverText}));
            TextComponent full = new TextComponent("");
            full.addExtra((BaseComponent)comp);
            full.addExtra((BaseComponent)clickPart);
            target.spigot().sendMessage((BaseComponent)full);
        }
        catch (Exception e) {
            ChatUtil.sendRaw((CommandSender)target, advEvent + " &8- &7D\u00f9ng &e/" + this.plugin.getConfigManager().getQueueHashCommand() + " accept " + inviter.getName() + " &7\u0111\u1ec3 ch\u1ea5p nh\u1eadn");
        }
        this.plugin.getSoundManager().playSound(target, "invite", "click");
    }

    public boolean acceptInvite(Player accepter, String inviterName) {
        QueuedPlayer inviterQueued;
        String world;
        Player inviter = Bukkit.getPlayer((String)inviterName);
        if (inviter == null) {
            ChatUtil.send((CommandSender)accepter, this.plugin.getConfigManager().getMessage("non-player"));
            return false;
        }
        if (!this.hasInvite(accepter.getUniqueId(), inviter.getUniqueId())) {
            ChatUtil.send((CommandSender)accepter, this.plugin.getConfigManager().getMessage("time-out"));
            return false;
        }
        Map<UUID, Long> map = this.invites.get(inviter.getUniqueId());
        if (map != null) {
            map.remove(accepter.getUniqueId());
        }
        String string = world = (inviterQueued = this.plugin.getQueueManager().getQueuedPlayer(inviter.getUniqueId())) != null ? inviterQueued.getWorldName() : this.plugin.getConfigManager().getWorldDefault();
        if (!this.plugin.getQueueManager().isInQueue(accepter.getUniqueId())) {
            // Fixed: previously bypassed both cooldown and queue-size checks by calling
            // addToQueue directly. addToQueue already enforces both, so a failed add
            // (e.g. queue full, on cooldown) must abort the accept flow rather than
            // fall through to send the "accepter joined" message to the inviter.
            boolean added = this.plugin.getQueueManager().addToQueue(accepter, world);
            if (!added) {
                // addToQueue already sent the appropriate error message to the accepter.
                return false;
            }
            ChatUtil.send((CommandSender)accepter, this.plugin.getConfigManager().getMessage("join"));
        }
        ChatUtil.send((CommandSender)inviter, "&a" + accepter.getName() + " &7\u0111\u00e3 ch\u1ea5p nh\u1eadn l\u1eddi m\u1eddi c\u1ee7a b\u1ea1n!");
        return true;
    }

    public void removeInvites(UUID inviter) {
        this.invites.remove(inviter);
    }
}

