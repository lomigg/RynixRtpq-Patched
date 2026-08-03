/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.bukkit.Bukkit
 *  org.bukkit.boss.BarColor
 *  org.bukkit.boss.BarFlag
 *  org.bukkit.boss.BarStyle
 *  org.bukkit.boss.BossBar
 *  org.bukkit.command.CommandSender
 *  org.bukkit.entity.Player
 *  org.bukkit.plugin.Plugin
 */
package com.rynix.rtpq.queue;

import com.rynix.rtpq.RynixRtpqPlugin;
import com.rynix.rtpq.config.ConfigManager;
import com.rynix.rtpq.queue.QueuedPlayer;
import com.rynix.rtpq.utils.ChatUtil;
import com.rynix.rtpq.utils.LoggerUtil;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import org.bukkit.Bukkit;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarFlag;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public class QueueManager {
    private final RynixRtpqPlugin plugin;
    private final ConfigManager configManager;
    private final Queue<QueuedPlayer> normalQueue = new ConcurrentLinkedQueue<QueuedPlayer>();
    private final Queue<QueuedPlayer> priorityQueue = new ConcurrentLinkedQueue<QueuedPlayer>();
    private final Map<UUID, QueuedPlayer> queueLookup = new ConcurrentHashMap<UUID, QueuedPlayer>();
    private final Map<UUID, Long> invulnerablePlayers = new ConcurrentHashMap<UUID, Long>();
    private final Map<UUID, BossBar> bossBars = new ConcurrentHashMap<UUID, BossBar>();
    private final Map<String, Integer> teleportCountdowns = new ConcurrentHashMap<String, Integer>();
    // Fixed: previously a plain boolean field, which on Folia (real multi-threading)
    // caused a visibility race between processQueue() (region thread) and the
    // async callback that resets the flag in executeDuoTeleport().
    private final AtomicBoolean processing = new AtomicBoolean(false);
    private long lastTeleportTime = 0L;

    public QueueManager(RynixRtpqPlugin plugin) {
        this.plugin = plugin;
        this.configManager = plugin.getConfigManager();
    }

    public void startQueueTask() {
        long delay = (long)this.configManager.getQueueDelay() * 20L;
        this.plugin.getScheduler().runTimer((Plugin)this.plugin, this::processQueue, delay, delay);
        this.plugin.getScheduler().runTimer((Plugin)this.plugin, this::updatePlayersDisplay, 0L, 20L);
        this.plugin.getScheduler().runTimer((Plugin)this.plugin, this::cleanupInvulnerability, 20L, 20L);
        this.plugin.getScheduler().runTimer((Plugin)this.plugin, this::processCountdowns, 0L, 20L);
    }

    private void processCountdowns() {
        Iterator<Map.Entry<String, Integer>> it = this.teleportCountdowns.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Integer> entry = it.next();
            String key = entry.getKey();
            int remaining = entry.getValue() - 1;
            if (remaining <= 0) {
                it.remove();
                continue;
            }
            entry.setValue(remaining);
            String msgTemplate = this.configManager.getActionBarMessage();
            String formatted = msgTemplate.replace("${interval}", String.valueOf(remaining)).replace("{count}", String.valueOf(this.getTotalQueueSize())).replace("{need}", "0");
            for (QueuedPlayer qp : this.queueLookup.values()) {
                Player p;
                if (!qp.getWorldName().equalsIgnoreCase(key) && !key.startsWith("batch_") || (p = Bukkit.getPlayer((UUID)qp.getUuid())) == null) continue;
                ChatUtil.sendActionBar(p, formatted);
                this.plugin.getSoundManager().playSound(p, "time");
            }
        }
    }

    private void processQueue() {
        QueuedPlayer oldest;
        long requiredDelay;
        if (this.processing.get()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - this.lastTeleportTime < (requiredDelay = (long)this.configManager.getQueueDelay() * 1000L)) {
            return;
        }
        HashMap<String, List> byWorld = new HashMap<String, List>();
        for (QueuedPlayer queuedPlayer : this.getQueueSnapshot()) {
            byWorld.computeIfAbsent(queuedPlayer.getWorldName().toLowerCase(), k -> new ArrayList()).add(queuedPlayer);
        }
        for (Map.Entry entry : byWorld.entrySet()) {
            String worldName = (String)entry.getKey();
            ConfigManager.WorldConfig wc = this.configManager.getWorldConfig(worldName);
            if (wc == null) continue;
            int require = wc.require;
            List list = (List)entry.getValue();
            if (list.size() < require) continue;
            this.processWorldBatch(wc, list.subList(0, require));
            return;
        }
        if (this.configManager.getDuoSoloAfterSeconds() > 0 && this.getTotalQueueSize() > 0 && (oldest = this.getOldestPlayer()) != null && oldest.getWaitTimeSeconds() >= (long)this.configManager.getDuoSoloAfterSeconds()) {
            this.processSoloQueue();
        }
    }

    private void processWorldBatch(ConfigManager.WorldConfig wc, List<QueuedPlayer> batch) {
        if (batch.isEmpty()) {
            return;
        }
        ArrayList<QueuedPlayer> validBatch = new ArrayList<QueuedPlayer>();
        for (QueuedPlayer qp : batch) {
            Player p = Bukkit.getPlayer((UUID)qp.getUuid());
            if (p != null && p.isOnline()) {
                validBatch.add(qp);
                continue;
            }
            this.queueLookup.remove(qp.getUuid());
        }
        if (validBatch.size() < wc.require) {
            return;
        }
        this.processing.set(true);
        this.lastTeleportTime = System.currentTimeMillis();
        ArrayList<Player> onlinePlayers = new ArrayList<Player>();
        ArrayList<String> names = new ArrayList<String>();
        for (QueuedPlayer qp : validBatch) {
            Player p = Bukkit.getPlayer((UUID)qp.getUuid());
            if (p == null) continue;
            onlinePlayers.add(p);
            names.add(p.getName());
        }
        if (onlinePlayers.isEmpty()) {
            this.processing.set(false);
            return;
        }
        String playerList = String.join((CharSequence)", ", names);
        LoggerUtil.info("Found match in world " + wc.name + ": " + playerList + " | Require: " + wc.require);
        String broadcastFoundTitle = this.configManager.getBroadcastFoundTitle().replace("{world}", wc.name);
        String broadcastFoundMsg = this.configManager.getBroadcastFoundMessage().replace("{player_list}", playerList).replace("{world}", wc.name);
        for (Player p : Bukkit.getOnlinePlayers()) {
            ChatUtil.sendRaw((CommandSender)p, broadcastFoundMsg);
            if (!this.configManager.isTitleEnable() || broadcastFoundTitle.isEmpty()) continue;
            try {
                p.sendTitle(ChatUtil.color(broadcastFoundTitle), ChatUtil.color(this.configManager.getBroadcastFoundMessage().replace("{player_list}", playerList).replace("{world}", wc.name)), 10, 60, 10);
            }
            catch (Exception exception) {}
        }
        int interval = wc.interval;
        if (interval > 0) {
            this.teleportCountdowns.put(wc.name.toLowerCase(), interval);
            this.plugin.getScheduler().runDelayed((Plugin)this.plugin, () -> this.executeDuoTeleport(wc, validBatch, onlinePlayers), (long)interval * 20L);
        } else {
            this.executeDuoTeleport(wc, validBatch, onlinePlayers);
        }
    }

    private void executeDuoTeleport(ConfigManager.WorldConfig wc, List<QueuedPlayer> validBatch, List<Player> onlinePlayers) {
        this.plugin.getScheduler().runAsync((Plugin)this.plugin, () -> this.plugin.getRTPService().teleportDuoWithRetry(onlinePlayers, wc.name, () -> {
            for (QueuedPlayer qp : validBatch) {
                this.removeFromQueueInternal(qp.getUuid());
            }
            for (Player p : onlinePlayers) {
                if (this.configManager.isTitleEnable()) {
                    try {
                        String title = this.configManager.getTitleTeleported().isEmpty() ? "&a&lRTPQ!" : this.configManager.getTitleTeleported();
                        String subtitle = this.configManager.getSubtitleTeleported().replace("{player_list}", String.join((CharSequence)", ", onlinePlayers.stream().map(Player::getName).toList())).replace("{world}", wc.name);
                        p.sendTitle(ChatUtil.color(title), ChatUtil.color(subtitle), 10, 60, 20);
                    }
                    catch (Exception exception) {
                        // empty catch block
                    }
                }
                this.plugin.getSoundManager().playSound(p, "success", "teleport");
            }
            this.processing.set(false);
        }, () -> {
            for (QueuedPlayer qp : validBatch) {
                Player p = Bukkit.getPlayer((UUID)qp.getUuid());
                if (p != null) {
                    ChatUtil.send((CommandSender)p, this.configManager.getMessage("location", Map.of("attempts", String.valueOf(wc.maxAttempts))));
                }
                this.removeFromQueueInternal(qp.getUuid());
            }
            this.processing.set(false);
        }));
    }

    private void processSoloQueue() {
        QueuedPlayer next = this.getNextPlayer();
        if (next == null) {
            return;
        }
        Player player = Bukkit.getPlayer((UUID)next.getUuid());
        if (player == null || !player.isOnline()) {
            this.removeFromQueueInternal(next.getUuid());
            return;
        }
        this.processing.set(true);
        this.lastTeleportTime = System.currentTimeMillis();
        this.plugin.getScheduler().runAsync((Plugin)this.plugin, () -> {
            this.plugin.getRTPService().teleportWithRetry(player, next.getWorldName());
            this.removeFromQueueInternal(next.getUuid());
            this.processing.set(false);
        });
    }

    public QueuedPlayer getNextPlayer() {
        QueuedPlayer p = this.priorityQueue.poll();
        if (p != null) {
            return p;
        }
        return this.normalQueue.poll();
    }

    public List<QueuedPlayer> getNextPlayers(int count) {
        QueuedPlayer qp;
        ArrayList<QueuedPlayer> list = new ArrayList<QueuedPlayer>(count);
        for (int i = 0; i < count && (qp = this.getNextPlayer()) != null; ++i) {
            list.add(qp);
        }
        return list;
    }

    public QueuedPlayer getOldestPlayer() {
        return this.queueLookup.values().stream().min(Comparator.comparingLong(QueuedPlayer::getJoinTime)).orElse(null);
    }

    public boolean addToQueue(Player player, String worldName) {
        UUID uuid = player.getUniqueId();
        if (this.queueLookup.containsKey(uuid)) {
            ChatUtil.send((CommandSender)player, this.configManager.getMessage("already"));
            return false;
        }
        if (this.getTotalQueueSize() >= this.configManager.getMaxQueueSize()) {
            ChatUtil.send((CommandSender)player, this.configManager.getMessage("queue-full", Map.of("max", String.valueOf(this.configManager.getMaxQueueSize()))));
            return false;
        }
        ConfigManager.WorldConfig wc = this.configManager.getWorldConfig(worldName);
        if (wc == null) {
            wc = this.configManager.getWorldConfig(this.configManager.getWorldDefault());
            if (wc == null) {
                if (!this.configManager.getWorldConfigs().isEmpty()) {
                    wc = this.configManager.getWorldConfigs().values().iterator().next();
                } else {
                    ChatUtil.send((CommandSender)player, this.configManager.getMessage("world-error", Map.of("world", worldName)));
                    return false;
                }
            }
            worldName = wc.name;
        }
        boolean isPriority = player.hasPermission("rynixrtpq.priority") || player.hasPermission("rtpqueue.priority");
        String finalWorldName = worldName;
        ConfigManager.WorldConfig finalWc = wc;
        QueuedPlayer qp = new QueuedPlayer(uuid, player.getName(), finalWorldName, isPriority);
        if (isPriority) {
            this.priorityQueue.offer(qp);
        } else {
            this.normalQueue.offer(qp);
        }
        this.queueLookup.put(uuid, qp);
        int position = this.getPosition(uuid);
        int total = this.getTotalQueueSize();
        int require = finalWc.require;
        int need = Math.max(0, require - total);
        long worldCount = this.getQueueSnapshot().stream().filter(q -> q.getWorldName().equalsIgnoreCase(finalWorldName)).count();
        int worldNeed = Math.max(0, require - (int)worldCount);
        if (worldCount >= (long)require) {
            ChatUtil.send((CommandSender)player, this.configManager.getMessage("join", Map.of("position", String.valueOf(position), "total", String.valueOf(total), "need", String.valueOf(worldNeed), "world", finalWorldName)));
        } else {
            String joinDuoMsg = this.configManager.getMessage("join-duo", Map.of("position", String.valueOf(position), "total", String.valueOf(total), "need", String.valueOf(worldNeed), "world", finalWorldName));
            if (joinDuoMsg.contains("not found")) {
                ChatUtil.send((CommandSender)player, this.configManager.getMessage("join", Map.of("position", String.valueOf(position), "total", String.valueOf(total), "need", String.valueOf(worldNeed), "world", finalWorldName)));
            } else {
                ChatUtil.send((CommandSender)player, joinDuoMsg);
            }
        }
        String broadcastJoin = this.configManager.getBroadcastJoin().replace("{player}", player.getName()).replace("{world}", finalWorldName).replace("{count}", String.valueOf(worldCount)).replace("{require}", String.valueOf(require));
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getUniqueId().equals(uuid)) continue;
            ChatUtil.sendRaw((CommandSender)p, broadcastJoin);
        }
        if (this.configManager.isBossBarEnabled()) {
            this.createBossBar(player, finalWc);
        }
        this.plugin.getSoundManager().playSound(player, "join");
        LoggerUtil.info(player.getName() + " joined queue for world " + finalWorldName + " (Pos: " + position + " | WorldCount: " + worldCount + "/" + require + ")");
        return true;
    }

    public boolean removeFromQueue(UUID uuid) {
        Player player;
        boolean result = this.removeFromQueueInternal(uuid);
        if (result && (player = Bukkit.getPlayer((UUID)uuid)) != null) {
            ChatUtil.send((CommandSender)player, this.configManager.getMessage("leave"));
            this.plugin.getSoundManager().playSound(player, "leave");
        }
        return result;
    }

    private boolean removeFromQueueInternal(UUID uuid) {
        QueuedPlayer qp = this.queueLookup.remove(uuid);
        if (qp == null) {
            return false;
        }
        this.normalQueue.remove(qp);
        this.priorityQueue.remove(qp);
        BossBar bar = this.bossBars.remove(uuid);
        if (bar != null) {
            bar.removeAll();
        }
        this.plugin.getInviteManager().removeInvites(uuid);
        return true;
    }

    public boolean isInQueue(UUID uuid) {
        return this.queueLookup.containsKey(uuid);
    }

    public QueuedPlayer getQueuedPlayer(UUID uuid) {
        return this.queueLookup.get(uuid);
    }

    public int getPosition(UUID uuid) {
        if (!this.queueLookup.containsKey(uuid)) {
            return -1;
        }
        int pos = 0;
        for (QueuedPlayer qp : this.priorityQueue) {
            ++pos;
            if (!qp.getUuid().equals(uuid)) continue;
            return pos;
        }
        for (QueuedPlayer qp : this.normalQueue) {
            ++pos;
            if (!qp.getUuid().equals(uuid)) continue;
            return pos;
        }
        return -1;
    }

    public int getTotalQueueSize() {
        return this.priorityQueue.size() + this.normalQueue.size();
    }

    public List<QueuedPlayer> getQueueSnapshot() {
        ArrayList<QueuedPlayer> list = new ArrayList<QueuedPlayer>(this.getTotalQueueSize());
        list.addAll(this.priorityQueue);
        list.addAll(this.normalQueue);
        return Collections.unmodifiableList(list);
    }

    public void clearQueue() {
        int count = this.getTotalQueueSize();
        this.normalQueue.clear();
        this.priorityQueue.clear();
        this.queueLookup.clear();
        this.bossBars.values().forEach(BossBar::removeAll);
        this.bossBars.clear();
        LoggerUtil.info("Queue cleared: " + count + " players removed");
    }

    public void handleTeleportFail(Player player) {
    }

    private void updatePlayersDisplay() {
        if (this.getTotalQueueSize() == 0) {
            return;
        }
        if (!this.configManager.isBossBarEnabled() && !this.configManager.isActionBarEnabled()) {
            return;
        }
        int total = this.getTotalQueueSize();
        for (QueuedPlayer qp : this.queueLookup.values()) {
            BossBar bar;
            int pos;
            Player p = Bukkit.getPlayer((UUID)qp.getUuid());
            if (p == null || !p.isOnline() || (pos = this.getPosition(qp.getUuid())) == -1) continue;
            ConfigManager.WorldConfig wc = this.configManager.getWorldConfig(qp.getWorldName());
            int require = wc != null ? wc.require : this.configManager.getDuoSize();
            long worldCount = this.getQueueSnapshot().stream().filter(q -> q.getWorldName().equalsIgnoreCase(qp.getWorldName())).count();
            int need = Math.max(0, require - (int)worldCount);
            if (!this.configManager.isBossBarEnabled() || (bar = this.bossBars.get(qp.getUuid())) == null) continue;
            String title = this.configManager.getBossBarTitle().replace("{count}", String.valueOf(worldCount)).replace("{need}", String.valueOf(need)).replace("{world}", qp.getWorldName()).replace("{position}", String.valueOf(pos)).replace("{total}", String.valueOf(total));
            bar.setTitle(ChatUtil.color(title));
            // Fixed: require == 0 would yield Infinity, which BossBar.setProgress rejects.
            // ConfigManager.load() now clamps require >= 1, but guard anyway.
            double progress = require > 0
                    ? Math.max(0.1, Math.min(1.0, (double) worldCount / (double) require))
                    : 0.1;
            bar.setProgress(progress);
        }
    }

    private void createBossBar(Player player, ConfigManager.WorldConfig wc) {
        BarStyle style;
        BarColor color;
        if (!this.configManager.isBossBarEnable()) {
            return;
        }
        int require = wc.require;
        long worldCount = this.getQueueSnapshot().stream().filter(q -> q.getWorldName().equalsIgnoreCase(wc.name)).count();
        int need = Math.max(0, require - (int)worldCount);
        String title = this.configManager.getBossBarTitle().replace("{count}", String.valueOf(worldCount)).replace("{need}", String.valueOf(need)).replace("{world}", wc.name);
        try {
            color = BarColor.valueOf((String)this.configManager.getBossBarColor().toUpperCase());
        }
        catch (Exception e) {
            color = BarColor.RED;
        }
        try {
            style = BarStyle.valueOf((String)this.configManager.getBossBarStyle().toUpperCase());
        }
        catch (Exception e) {
            style = BarStyle.SOLID;
        }
        BossBar bar = Bukkit.createBossBar((String)ChatUtil.color(title), (BarColor)color, (BarStyle)style, (BarFlag[])new BarFlag[0]);
        bar.addPlayer(player);
        this.bossBars.put(player.getUniqueId(), bar);
    }

    public void giveInvulnerability(Player player) {
        if (!this.configManager.isInvulnerabilityEnabled()) {
            return;
        }
        long expire = System.currentTimeMillis() + (long)this.configManager.getInvulnerabilitySeconds() * 1000L;
        this.invulnerablePlayers.put(player.getUniqueId(), expire);
    }

    public boolean isInvulnerable(UUID uuid) {
        Long expire = this.invulnerablePlayers.get(uuid);
        if (expire == null) {
            return false;
        }
        if (System.currentTimeMillis() > expire) {
            this.invulnerablePlayers.remove(uuid);
            return false;
        }
        return true;
    }

    private void cleanupInvulnerability() {
        long now = System.currentTimeMillis();
        this.invulnerablePlayers.entrySet().removeIf(entry -> {
            if ((Long)entry.getValue() < now) {
                Player p = Bukkit.getPlayer((UUID)((UUID)entry.getKey()));
                if (p != null) {
                    ChatUtil.send((CommandSender)p, this.configManager.getMessage("invulnerability-end", Map.of()));
                }
                return true;
            }
            return false;
        });
    }

    public void handlePlayerQuit(UUID uuid) {
        this.removeFromQueueInternal(uuid);
        BossBar bar = this.bossBars.remove(uuid);
        if (bar != null) {
            bar.removeAll();
        }
        this.invulnerablePlayers.remove(uuid);
    }

    public void handleDamage(Player player) {
        if (!this.configManager.isDamagedCancel()) {
            return;
        }
        if (this.isInQueue(player.getUniqueId())) {
            this.removeFromQueue(player.getUniqueId());
            ChatUtil.send((CommandSender)player, this.configManager.getMessage("damaged-cancel", Map.of()));
            this.plugin.getSoundManager().playSound(player, "break");
        }
    }

    public Map<UUID, BossBar> getBossBars() {
        return this.bossBars;
    }
}

