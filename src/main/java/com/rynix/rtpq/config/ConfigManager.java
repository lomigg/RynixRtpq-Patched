/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.bukkit.configuration.ConfigurationSection
 *  org.bukkit.configuration.file.FileConfiguration
 */
package com.rynix.rtpq.config;

import com.rynix.rtpq.RynixRtpqPlugin;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

public class ConfigManager {
    private final RynixRtpqPlugin plugin;
    private FileConfiguration config;
    private String queueHashCommand;
    private List<String> queueHashAliases;
    private int queueInviteTime;
    private int queueInviteCooldown;
    private String worldDefault;
    private boolean damagedCancel;
    private int delayBetweenTeleports;
    private int maxQueueSize;
    private boolean duoEnabled;
    private int duoSize;
    private boolean duoSameLocation;
    private int duoSpreadDistance;
    private int duoSoloAfterSeconds;
    private final Map<String, WorldConfig> worldConfigs = new HashMap<String, WorldConfig>();
    private String menuTitle;
    private int menuSize;
    private boolean menuFillerEnable;
    private String menuFillerMaterial;
    private final Map<String, MenuItem> menuItems = new HashMap<String, MenuItem>();
    private String worldMenuTitle;
    private int worldMenuSize;
    private boolean worldMenuFillerEnable;
    private String worldMenuFillerMaterial;
    private String inviteMenuTitle;
    private int inviteMenuSize;
    private boolean inviteMenuFillerEnable;
    private String inviteMenuFillerMaterial;
    private MenuItem inviteNextItem;
    private MenuItem invitePrevItem;
    private MenuItem inviteCloseItem;
    private boolean bossBarEnable;
    private String bossBarTitle;
    private String bossBarColor;
    private String bossBarStyle;
    private boolean titleEnable;
    private String titleTeleport;
    private String subtitleTeleport;
    private boolean titleTime;
    private String titleTeleported;
    private String subtitleTeleported;
    private boolean actionBarEnable;
    private String actionBarMessage;
    private String broadcastJoin;
    private String broadcastFoundTitle;
    private String broadcastFoundMessage;
    private final Map<String, String> messages = new HashMap<String, String>();
    private final Map<String, SoundConfig> sounds = new HashMap<String, SoundConfig>();
    private boolean cooldownEnabled;
    private int cooldownTime;
    private String prefix;
    private boolean invulnEnabled;
    private int invulnSeconds;

    public ConfigManager(RynixRtpqPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        ConfigurationSection oldWorlds;
        this.plugin.saveDefaultConfig();
        this.plugin.reloadConfig();
        this.config = this.plugin.getConfig();
        this.queueHashCommand = this.config.getString("queue.hash", "/rtpqueue");
        this.queueHashAliases = this.config.getStringList("queue.hash-aliases");
        if (this.queueHashAliases.isEmpty()) {
            this.queueHashAliases = Arrays.asList("/rtpq", "/mchashqueue");
        }
        this.queueInviteTime = Math.max(1, this.config.getInt("queue.invite-time", 60));
        this.queueInviteCooldown = Math.max(0, this.config.getInt("queue.invite-cooldown", 60));
        this.worldDefault = this.config.getString("queue.world-default", this.config.getString("rtp.default-world", "world"));
        this.damagedCancel = this.config.getBoolean("queue.damaged-cancel", true);
        // Validate delay-between-teleports: 0 would crash runTaskTimer (period <= 0).
        // Force minimum 1 second.
        this.delayBetweenTeleports = Math.max(1, this.config.getInt("queue.delay-between-teleports", 3));
        this.maxQueueSize = Math.max(1, this.config.getInt("queue.max-queue-size", 100));
        this.duoEnabled = this.config.getBoolean("duo.enabled", true);
        this.duoSize = Math.max(1, this.config.getInt("duo.size", this.config.getInt("list-world.world.require", 2)));
        this.duoSameLocation = this.config.getBoolean("duo.same-location", true);
        this.duoSpreadDistance = Math.max(0, this.config.getInt("duo.spread-distance", 2));
        this.duoSoloAfterSeconds = Math.max(0, this.config.getInt("duo.solo-after-seconds", 60));
        this.worldConfigs.clear();
        ConfigurationSection listWorld = this.config.getConfigurationSection("list-world");
        if (listWorld != null) {
            for (Object wName : listWorld.getKeys(false)) {
                ConfigurationSection ws = listWorld.getConfigurationSection((String)wName);
                if (ws == null) continue;
                int require = Math.max(1, ws.getInt("require", this.duoSize));
                int interval = Math.max(0, ws.getInt("interval", this.delayBetweenTeleports));
                boolean safe = ws.getBoolean("safe", true);
                ConfigurationSection center = ws.getConfigurationSection("center");
                int cx = 0;
                int cz = 0;
                if (center != null) {
                    cx = center.getInt("x", 0);
                    cz = center.getInt("z", 0);
                }
                int radius = Math.max(1, ws.getInt("radius", 500));
                int minRadius = ws.getInt("min-radius", 50);
                // Guard against min-radius > radius which would throw IllegalArgumentException
                // in ThreadLocalRandom.nextDouble(origin, bound).
                if (minRadius > radius) {
                    plugin.getLogger().warning("[RynixRtpq] World '" + wName + "': min-radius (" + minRadius
                            + ") is greater than radius (" + radius + "); clamping min-radius to radius.");
                    minRadius = radius;
                }
                if (minRadius < 0) minRadius = 0;
                int attempts = Math.max(1, ws.getInt("attempts", 20));
                int minY = ws.getInt("min-y", 62);
                int maxY = ws.getInt("max-y", 200);
                // Guard against minY > maxY which would throw in ThreadLocalRandom.nextInt(origin, bound).
                if (minY > maxY) {
                    plugin.getLogger().warning("[RynixRtpq] World '" + wName + "': min-y (" + minY
                            + ") is greater than max-y (" + maxY + "); swapping values.");
                    int tmp = minY; minY = maxY; maxY = tmp;
                }
                List<String> unsafe = ws.getStringList("unsafe-block");
                HashSet<String> unsafeSet = new HashSet<String>();
                for (String s : unsafe) {
                    unsafeSet.add(s.toUpperCase());
                }
                WorldConfig wc = new WorldConfig((String)wName, true, cx, cz, minRadius, radius, minY, maxY, attempts, require, interval, safe, (Set<String>)unsafeSet);
                this.worldConfigs.put(((String)wName).toLowerCase(), wc);
            }
        }
        if (this.worldConfigs.isEmpty() && (oldWorlds = this.config.getConfigurationSection("rtp.worlds")) != null) {
            for (String wName : oldWorlds.getKeys(false)) {
                ConfigurationSection ws = oldWorlds.getConfigurationSection(wName);
                if (ws == null) continue;
                WorldConfig wc = new WorldConfig(wName, ws.getBoolean("enabled", true), ws.getInt("center-x", 0), ws.getInt("center-z", 0), ws.getInt("min-radius", 50), ws.getInt("max-radius", 500), ws.getInt("min-y", 62), ws.getInt("max-y", 200), ws.getInt("max-attempts", 20), this.duoSize, this.delayBetweenTeleports, true, Set.of("WATER", "LAVA"));
                this.worldConfigs.put(wName.toLowerCase(), wc);
            }
        }
        this.menuTitle = this.config.getString("menu.title", this.config.getString("gui.title", "&8\u25cf &bRynixRtpq &8| &dDUO Queue &8\u25cf"));
        this.menuSize = this.config.getInt("menu.size", this.config.getInt("gui.size", 27));
        this.menuFillerEnable = this.config.getBoolean("menu.filler.enable", this.config.getBoolean("gui.filler-enabled", true));
        this.menuFillerMaterial = this.config.getString("menu.filler.material", this.config.getString("gui.filler-material", "BLACK_STAINED_GLASS_PANE"));
        this.menuItems.clear();
        ConfigurationSection menuSec = this.config.getConfigurationSection("menu");
        if (menuSec != null) {
            for (String key : menuSec.getKeys(false)) {
                ConfigurationSection itemSec;
                if (key.equals("title") || key.equals("size") || key.equals("filler") || (itemSec = menuSec.getConfigurationSection(key)) == null) continue;
                MenuItem item = this.parseMenuItem(key, itemSec);
                this.menuItems.put(key.toLowerCase(), item);
            }
        }
        this.worldMenuTitle = this.config.getString("world-menu.title", "&8\u25cf &aWorld Selector &8\u25cf");
        this.worldMenuSize = this.config.getInt("world-menu.size", 27);
        this.worldMenuFillerEnable = this.config.getBoolean("world-menu.filler.enable", true);
        this.worldMenuFillerMaterial = this.config.getString("world-menu.filler.material", "BLACK_STAINED_GLASS_PANE");
        this.inviteMenuTitle = this.config.getString("invite-menu.title", "&8\u25cf &eInvite Player &8\u25cf");
        this.inviteMenuSize = this.config.getInt("invite-menu.size", 54);
        this.inviteMenuFillerEnable = this.config.getBoolean("invite-menu.filler.enable", true);
        this.inviteMenuFillerMaterial = this.config.getString("invite-menu.filler.material", "BLACK_STAINED_GLASS_PANE");
        ConfigurationSection invSec = this.config.getConfigurationSection("invite-menu");
        if (invSec != null) {
            ConfigurationSection closeSec;
            ConfigurationSection prevSec;
            ConfigurationSection nextSec = invSec.getConfigurationSection("next");
            if (nextSec != null) {
                this.inviteNextItem = this.parseMenuItem("next", nextSec);
            }
            if ((prevSec = invSec.getConfigurationSection("previous")) != null) {
                this.invitePrevItem = this.parseMenuItem("previous", prevSec);
            }
            if ((closeSec = invSec.getConfigurationSection("close")) != null) {
                this.inviteCloseItem = this.parseMenuItem("close", closeSec);
            }
        }
        this.bossBarEnable = this.config.getBoolean("boss-bar.enable", true);
        this.bossBarTitle = this.config.getString("boss-bar.title", "&bRynixRtpq &8| &dDUO &7- &f{count} ch\u1edd");
        this.bossBarColor = this.config.getString("boss-bar.color", "RED");
        this.bossBarStyle = this.config.getString("boss-bar.style", "SOLID");
        this.titleEnable = this.config.getBoolean("title.enable", true);
        this.titleTeleport = this.config.getString("title.title-teleport", "&b&lMatch &dDuo");
        this.subtitleTeleport = this.config.getString("title.subtitle-teleport", "");
        this.titleTime = this.config.getBoolean("title.time", true);
        this.titleTeleported = this.config.getString("title.title-teleported", "&a&lDUO!");
        this.subtitleTeleported = this.config.getString("title.subtitle-teleported", "");
        this.actionBarEnable = this.config.getBoolean("action-bar.enable", true);
        this.actionBarMessage = this.config.getString("action-bar.message", "&eTeleport in &f${interval}");
        this.broadcastJoin = this.config.getString("boardcast.join", "&e{player} &ajoined &b&l{world} &aqueue");
        this.broadcastFoundTitle = this.config.getString("boardcast.found.title", "&b&lFound the match in {world}");
        this.broadcastFoundMessage = this.config.getString("boardcast.found.message", "&e{player_list}");
        this.messages.clear();
        ConfigurationSection msgSec = this.config.getConfigurationSection("message");
        if (msgSec == null) {
            msgSec = this.config.getConfigurationSection("messages");
        }
        if (msgSec != null) {
            for (String key : msgSec.getKeys(false)) {
                Object val = msgSec.get(key);
                if (val instanceof String) {
                    this.messages.put(key.toLowerCase(), (String)val);
                    continue;
                }
                if (!(val instanceof List)) continue;
                List list = (List)val;
                this.messages.put(key.toLowerCase(), String.join((CharSequence)"\n", list));
            }
        }
        this.sounds.clear();
        ConfigurationSection soundSec = this.config.getConfigurationSection("sound");
        if (soundSec != null) {
            for (String key : soundSec.getKeys(false)) {
                ConfigurationSection sSec = soundSec.getConfigurationSection(key);
                if (sSec == null) continue;
                String name = sSec.getString("name", "UI_BUTTON_CLICK");
                float volume = (float)sSec.getDouble("volume", 1.0);
                float pitch = (float)sSec.getDouble("pitch", 1.0);
                this.sounds.put(key.toLowerCase(), new SoundConfig(name, volume, pitch));
            }
        }
        this.prefix = this.config.getString("settings.prefix", "&8[&bRynixRtpq&8] &f");
        this.cooldownEnabled = this.config.getBoolean("cooldown.enabled", true);
        this.cooldownTime = this.config.getInt("cooldown.time-seconds", 300);
        this.invulnEnabled = this.config.getBoolean("rtp.invulnerability.enabled", true);
        this.invulnSeconds = this.config.getInt("rtp.invulnerability.seconds", 5);
    }

    private MenuItem parseMenuItem(String key, ConfigurationSection sec) {
        String material = sec.getString("material", "STONE");
        String display = sec.getString("display_name", "&f" + key);
        List lore = sec.getStringList("lore");
        int slot = sec.getInt("slot", 0);
        String select = sec.getString("select", null);
        return new MenuItem(key, material, display, lore, slot, select);
    }

    public String getQueueHashCommand() {
        return this.queueHashCommand.replace("/", "");
    }

    public String getQueueHashCommandRaw() {
        return this.queueHashCommand;
    }

    public List<String> getQueueHashAliases() {
        return this.queueHashAliases;
    }

    public int getQueueInviteTime() {
        return this.queueInviteTime;
    }

    public int getQueueInviteCooldown() {
        return this.queueInviteCooldown;
    }

    public String getWorldDefault() {
        return this.worldDefault;
    }

    public boolean isDamagedCancel() {
        return this.damagedCancel;
    }

    public int getQueueDelay() {
        return this.delayBetweenTeleports;
    }

    public int getMaxQueueSize() {
        return this.maxQueueSize;
    }

    public boolean isDuoEnabled() {
        return this.duoEnabled;
    }

    public int getDuoSize() {
        return this.duoSize;
    }

    public boolean isDuoSameLocation() {
        return this.duoSameLocation;
    }

    public int getDuoSpreadDistance() {
        return this.duoSpreadDistance;
    }

    public int getDuoSoloAfterSeconds() {
        // Previously hardcoded to 0, silently disabling the
        // duo.solo-after-seconds feature declared in config.yml.
        return this.duoSoloAfterSeconds;
    }

    public int getQueueDelayRaw() {
        return this.delayBetweenTeleports;
    }

    public Map<String, WorldConfig> getWorldConfigs() {
        return this.worldConfigs;
    }

    public WorldConfig getWorldConfig(String world) {
        if (world == null) {
            return null;
        }
        return this.worldConfigs.get(world.toLowerCase());
    }

    public String getMenuTitle() {
        return this.menuTitle;
    }

    public int getMenuSize() {
        return this.menuSize;
    }

    public boolean isMenuFillerEnable() {
        return this.menuFillerEnable;
    }

    public String getMenuFillerMaterial() {
        return this.menuFillerMaterial;
    }

    public Map<String, MenuItem> getMenuItems() {
        return this.menuItems;
    }

    public MenuItem getMenuItem(String key) {
        return this.menuItems.get(key.toLowerCase());
    }

    public String getWorldMenuTitle() {
        return this.worldMenuTitle;
    }

    public int getWorldMenuSize() {
        return this.worldMenuSize;
    }

    public boolean isWorldMenuFillerEnable() {
        return this.worldMenuFillerEnable;
    }

    public String getWorldMenuFillerMaterial() {
        return this.worldMenuFillerMaterial;
    }

    public String getInviteMenuTitle() {
        return this.inviteMenuTitle;
    }

    public int getInviteMenuSize() {
        return this.inviteMenuSize;
    }

    public boolean isInviteMenuFillerEnable() {
        return this.inviteMenuFillerEnable;
    }

    public String getInviteMenuFillerMaterial() {
        return this.inviteMenuFillerMaterial;
    }

    public MenuItem getInviteNextItem() {
        return this.inviteNextItem;
    }

    public MenuItem getInvitePrevItem() {
        return this.invitePrevItem;
    }

    public MenuItem getInviteCloseItem() {
        return this.inviteCloseItem;
    }

    public boolean isBossBarEnable() {
        return this.bossBarEnable;
    }

    public String getBossBarTitle() {
        return this.bossBarTitle;
    }

    public String getBossBarColor() {
        return this.bossBarColor;
    }

    public String getBossBarStyle() {
        return this.bossBarStyle;
    }

    public boolean isTitleEnable() {
        return this.titleEnable;
    }

    public String getTitleTeleport() {
        return this.titleTeleport;
    }

    public String getSubtitleTeleport() {
        return this.subtitleTeleport;
    }

    public boolean isTitleTime() {
        return this.titleTime;
    }

    public String getTitleTeleported() {
        return this.titleTeleported;
    }

    public String getSubtitleTeleported() {
        return this.subtitleTeleported;
    }

    public boolean isActionBarEnable() {
        return this.actionBarEnable;
    }

    public String getActionBarMessage() {
        return this.actionBarMessage;
    }

    public String getBroadcastJoin() {
        return this.broadcastJoin;
    }

    public String getBroadcastFoundTitle() {
        return this.broadcastFoundTitle;
    }

    public String getBroadcastFoundMessage() {
        return this.broadcastFoundMessage;
    }

    public String getMessage(String key) {
        return this.messages.getOrDefault(key.toLowerCase(), "&cMessage not found: " + key);
    }

    public String getMessage(String key, Map<String, String> placeholders) {
        String msg = this.getMessage(key);
        if (placeholders != null) {
            for (Map.Entry<String, String> e : placeholders.entrySet()) {
                msg = msg.replace("{" + e.getKey() + "}", e.getValue()).replace("${" + e.getKey() + "}", e.getValue());
            }
        }
        return msg;
    }

    public List<String> getMessageList(String path) {
        return this.config.getStringList("message." + path);
    }

    public SoundConfig getSound(String key) {
        return this.sounds.get(key.toLowerCase());
    }

    public Map<String, SoundConfig> getSounds() {
        return this.sounds;
    }

    public String getPrefix() {
        return this.prefix;
    }

    public boolean isCooldownEnabled() {
        return this.cooldownEnabled;
    }

    public int getCooldownTime() {
        return this.cooldownTime;
    }

    public boolean isInvulnerabilityEnabled() {
        return this.invulnEnabled;
    }

    public int getInvulnerabilitySeconds() {
        return this.invulnSeconds;
    }

    public String getGuiTitle() {
        return this.menuTitle;
    }

    public int getGuiSize() {
        return this.menuSize;
    }

    public boolean isGuiSoundEnabled() {
        return true;
    }

    public boolean isFillerEnabled() {
        return this.menuFillerEnable;
    }

    public String getFillerMaterial() {
        return this.menuFillerMaterial;
    }

    public boolean isActionBarEnabled() {
        return this.actionBarEnable;
    }

    public boolean isBossBarEnabled() {
        return this.bossBarEnable;
    }

    public boolean isRemoveOnQuit() {
        return true;
    }

    public boolean isPrioritySystem() {
        return true;
    }

    public boolean isDebug() {
        return this.config.getBoolean("settings.debug", false);
    }

    public boolean avoidLava() {
        return true;
    }

    public boolean avoidWater() {
        return true;
    }

    public boolean avoidFire() {
        return true;
    }

    public boolean avoidCactus() {
        return true;
    }

    public boolean needSolidGround() {
        return true;
    }

    public boolean needTwoAirBlocks() {
        return true;
    }

    public Set<String> getBlacklistedBlocks() {
        return Set.of("WATER", "LAVA");
    }

    public String getDefaultWorld() {
        return this.worldDefault;
    }

    public long getGuiRefreshTicks() {
        return 20L;
    }

    public String getMessageRaw(String key) {
        return this.getMessage(key);
    }

    public boolean isDuoRequireSameWorld() {
        return false;
    }

    public boolean isDuoNotifyPartner() {
        return true;
    }

    public static class WorldConfig {
        public final String name;
        public final boolean enabled;
        public final int centerX;
        public final int centerZ;
        public final int minRadius;
        public final int maxRadius;
        public final int minY;
        public final int maxY;
        public final int maxAttempts;
        public final int require;
        public final int interval;
        public final boolean safe;
        public final Set<String> unsafeBlocks;

        public WorldConfig(String name, boolean enabled, int centerX, int centerZ, int minRadius, int maxRadius, int minY, int maxY, int maxAttempts, int require, int interval, boolean safe, Set<String> unsafe) {
            this.name = name;
            this.enabled = enabled;
            this.centerX = centerX;
            this.centerZ = centerZ;
            this.minRadius = minRadius;
            this.maxRadius = maxRadius;
            this.minY = minY;
            this.maxY = maxY;
            this.maxAttempts = maxAttempts;
            this.require = require;
            this.interval = interval;
            this.safe = safe;
            this.unsafeBlocks = unsafe;
        }
    }

    public static class MenuItem {
        public final String key;
        public final String material;
        public final String displayName;
        public final List<String> lore;
        public final int slot;
        public final String select;

        public MenuItem(String key, String material, String displayName, List<String> lore, int slot, String select) {
            this.key = key;
            this.material = material;
            this.displayName = displayName;
            this.lore = lore;
            this.slot = slot;
            this.select = select;
        }
    }

    public static class SoundConfig {
        public final String name;
        public final float volume;
        public final float pitch;

        public SoundConfig(String name, float volume, float pitch) {
            this.name = name;
            this.volume = volume;
            this.pitch = pitch;
        }
    }
}

