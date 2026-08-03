/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.bukkit.Location
 *  org.bukkit.Material
 *  org.bukkit.World
 *  org.bukkit.block.Block
 *  org.bukkit.command.CommandSender
 *  org.bukkit.entity.Entity
 *  org.bukkit.entity.Player
 *  org.bukkit.plugin.Plugin
 */
package com.rynix.rtpq.rtp;

import com.rynix.rtpq.RynixRtpqPlugin;
import com.rynix.rtpq.config.ConfigManager;
import com.rynix.rtpq.utils.ChatUtil;
import com.rynix.rtpq.utils.LoggerUtil;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public class RTPService {
    private final RynixRtpqPlugin plugin;
    private final ConfigManager configManager;
    private static final Set<Material> DEFAULT_UNSAFE = Set.of(Material.LAVA, Material.MAGMA_BLOCK, Material.CACTUS, Material.FIRE, Material.SOUL_FIRE);

    public RTPService(RynixRtpqPlugin plugin) {
        this.plugin = plugin;
        this.configManager = plugin.getConfigManager();
    }

    public CompletableFuture<Location> findSafeLocationAsync(String worldName, Player player) {
        return this.findSafeLocationAsync(worldName);
    }

    public CompletableFuture<Location> findSafeLocationAsync(String worldName) {
        World world;
        CompletableFuture<Location> future = new CompletableFuture<Location>();
        ConfigManager.WorldConfig wc = this.configManager.getWorldConfig(worldName);
        if (wc == null && (wc = this.configManager.getWorldConfig(this.configManager.getWorldDefault())) == null) {
            if (!this.configManager.getWorldConfigs().isEmpty()) {
                wc = this.configManager.getWorldConfigs().values().iterator().next();
            } else {
                future.completeExceptionally(new IllegalStateException("No world config found"));
                return future;
            }
        }
        if ((world = this.plugin.getServer().getWorld(wc.name)) == null) {
            future.completeExceptionally(new IllegalStateException("World not found: " + wc.name));
            return future;
        }
        ConfigManager.WorldConfig finalWc = wc;
        World finalWorld = world;
        this.plugin.getScheduler().runAsync((Plugin)this.plugin, () -> this.tryFindSafeLocationWithRetry(finalWorld, finalWc, future, 0));
        return future;
    }

    private void tryFindSafeLocationWithRetry(World world, ConfigManager.WorldConfig wc, CompletableFuture<Location> future, int attempt) {
        if (attempt >= wc.maxAttempts) {
            future.complete(null);
            return;
        }
        Location candidate = this.pickRandomLocation(world, wc);
        if (candidate == null) {
            this.plugin.getScheduler().runAsync((Plugin)this.plugin, () -> this.tryFindSafeLocationWithRetry(world, wc, future, attempt + 1));
            return;
        }
        LoggerUtil.debug("RTP attempt " + (attempt + 1) + "/" + wc.maxAttempts + " for " + wc.name + " at " + candidate.getBlockX() + "," + candidate.getBlockY() + "," + candidate.getBlockZ(), this.configManager.isDebug());
        try {
            ((CompletableFuture)world.getChunkAtAsync(candidate).thenAccept(chunk -> {
                Location safe = this.getHighestSafeY(world, candidate.getBlockX(), candidate.getBlockZ(), candidate.getBlockY(), wc);
                if (safe != null) {
                    this.plugin.getScheduler().runAtLocation((Plugin)this.plugin, safe, () -> future.complete(safe));
                } else {
                    this.plugin.getScheduler().runAsync((Plugin)this.plugin, () -> this.tryFindSafeLocationWithRetry(world, wc, future, attempt + 1));
                }
            })).exceptionally(ex -> {
                this.plugin.getScheduler().runAsync((Plugin)this.plugin, () -> this.tryFindSafeLocationWithRetry(world, wc, future, attempt + 1));
                return null;
            });
        }
        catch (NoSuchMethodError | UnsupportedOperationException e) {
            try {
                Location safe = this.getHighestSafeY(world, candidate.getBlockX(), candidate.getBlockZ(), candidate.getBlockY(), wc);
                if (safe != null) {
                    this.plugin.getScheduler().runAtLocation((Plugin)this.plugin, safe, () -> future.complete(safe));
                }
                this.plugin.getScheduler().runAsync((Plugin)this.plugin, () -> this.tryFindSafeLocationWithRetry(world, wc, future, attempt + 1));
            }
            catch (Exception ex2) {
                this.plugin.getScheduler().runAsync((Plugin)this.plugin, () -> this.tryFindSafeLocationWithRetry(world, wc, future, attempt + 1));
            }
        }
        catch (Exception ex2) {
            this.plugin.getScheduler().runAsync((Plugin)this.plugin, () -> this.tryFindSafeLocationWithRetry(world, wc, future, attempt + 1));
        }
    }

    private Location pickRandomLocation(World world, ConfigManager.WorldConfig wc) {
        int cfgMaxY;
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int minRadius = wc.minRadius;
        int maxRadius = wc.maxRadius;
        int radiusDelta = Math.max(1, maxRadius - minRadius);
        double angle = random.nextDouble() * 2.0 * Math.PI;
        double radius = (double)minRadius + random.nextDouble() * (double)radiusDelta;
        int x = wc.centerX + (int)(radius * Math.cos(angle));
        int z = wc.centerZ + (int)(radius * Math.sin(angle));
        int cfgMinY = Math.max(wc.minY, world.getMinHeight());
        if (cfgMinY > (cfgMaxY = Math.min(wc.maxY, world.getMaxHeight() - 2))) {
            cfgMinY = world.getMinHeight();
            cfgMaxY = world.getMaxHeight() - 2;
        }
        int y = random.nextInt(cfgMinY, cfgMaxY + 1);
        return new Location(world, (double)x + 0.5, (double)y, (double)z + 0.5);
    }

    private void loadChunkAndComplete(World world, Location loc, ConfigManager.WorldConfig wc, CompletableFuture<Location> future) {
        try {
            ((CompletableFuture)world.getChunkAtAsync(loc).thenAccept(chunk -> {
                Location safe = this.getHighestSafeY(world, loc.getBlockX(), loc.getBlockZ(), loc.getBlockY(), wc);
                if (safe != null) {
                    this.plugin.getScheduler().runAtLocation((Plugin)this.plugin, safe, () -> future.complete(safe));
                } else {
                    future.complete(loc);
                }
            })).exceptionally(ex -> {
                future.complete(loc);
                return null;
            });
        }
        catch (NoSuchMethodError | UnsupportedOperationException e) {
            future.complete(loc);
        }
        catch (Exception ex2) {
            future.complete(loc);
        }
    }

    private Location findSafeLocationSync(World world, ConfigManager.WorldConfig wc) {
        return this.pickRandomLocation(world, wc);
    }

    private Location getHighestSafeY(World world, int x, int z, int startY, ConfigManager.WorldConfig wc) {
        Location loc;
        int y;
        int minY = world.getMinHeight();
        int maxY = world.getMaxHeight() - 2;
        int worldMin = wc.minY;
        int worldMax = wc.maxY;
        for (y = Math.max(worldMin, startY); y <= Math.min(worldMax, maxY); ++y) {
            loc = new Location(world, (double)x + 0.5, (double)y, (double)z + 0.5);
            if (!this.isSafeLocation(loc, wc)) continue;
            return loc;
        }
        for (y = Math.min(worldMax, startY - 1); y >= Math.max(worldMin, minY); --y) {
            loc = new Location(world, (double)x + 0.5, (double)y, (double)z + 0.5);
            if (!this.isSafeLocation(loc, wc)) continue;
            return loc;
        }
        try {
            int highest = world.getHighestBlockYAt(x, z);
            if (highest >= worldMin && highest <= worldMax && this.isSafeLocation(loc = new Location(world, (double)x + 0.5, (double)(highest + 1), (double)z + 0.5), wc)) {
                return loc;
            }
        }
        catch (Exception exception) {
            // empty catch block
        }
        return null;
    }

    public boolean isSafeLocation(Location loc, ConfigManager.WorldConfig wc) {
        if (loc == null || loc.getWorld() == null) {
            return false;
        }
        World world = loc.getWorld();
        int x = loc.getBlockX();
        int y = loc.getBlockY();
        int z = loc.getBlockZ();
        if (y < world.getMinHeight() || y > world.getMaxHeight() - 2) {
            return false;
        }
        if (!wc.safe) {
            return true;
        }
        try {
            Set<String> unsafe;
            Block feet = world.getBlockAt(x, y, z);
            Block head = world.getBlockAt(x, y + 1, z);
            Block ground = world.getBlockAt(x, y - 1, z);
            if (!feet.getType().isAir() && feet.getType() != Material.WATER) {
                return false;
            }
            if (!head.getType().isAir()) {
                return false;
            }
            if (!ground.getType().isSolid() || ground.isLiquid()) {
                if (ground.getType() == Material.AIR) {
                    return false;
                }
                if (!ground.getType().isSolid()) {
                    return false;
                }
            }
            if ((unsafe = wc.unsafeBlocks) != null && !unsafe.isEmpty()) {
                if (unsafe.contains(feet.getType().name()) || unsafe.contains(head.getType().name()) || unsafe.contains(ground.getType().name())) {
                    return false;
                }
                if (unsafe.contains("VOID") && y <= world.getMinHeight() + 2) {
                    return false;
                }
            }
            return !DEFAULT_UNSAFE.contains(feet.getType()) && !DEFAULT_UNSAFE.contains(ground.getType());
        }
        catch (Exception e) {
            return false;
        }
    }

    public boolean isSafeLocation(Location loc) {
        ConfigManager.WorldConfig wc = this.configManager.getWorldConfig(loc.getWorld() != null ? loc.getWorld().getName() : this.configManager.getWorldDefault());
        if (wc == null) {
            return false;
        }
        return this.isSafeLocation(loc, wc);
    }

    public void teleportPlayer(Player player, Location location, Runnable onSuccess, Runnable onFail) {
        if (player == null || location == null) {
            if (onFail != null) {
                onFail.run();
            }
            return;
        }
        this.plugin.getScheduler().runForEntity((Plugin)this.plugin, (Entity)player, () -> {
            block8: {
                try {
                    try {
                        player.teleportAsync(location).thenAccept(result -> {
                            if (result.booleanValue()) {
                                this.plugin.getScheduler().runForEntity((Plugin)this.plugin, (Entity)player, onSuccess);
                            } else {
                                this.plugin.getScheduler().runForEntity((Plugin)this.plugin, (Entity)player, onFail);
                            }
                        });
                    }
                    catch (NoSuchMethodError e) {
                        boolean success = player.teleport(location);
                        if (success) {
                            if (onSuccess != null) {
                                onSuccess.run();
                            }
                        } else if (onFail != null) {
                            onFail.run();
                        }
                    }
                }
                catch (Exception ex) {
                    LoggerUtil.warn("Teleport failed for " + player.getName() + ": " + ex.getMessage());
                    if (onFail == null) break block8;
                    onFail.run();
                }
            }
        });
    }

    public void teleportWithRetry(Player player, String worldName) {
        ConfigManager.WorldConfig wc = this.configManager.getWorldConfig(worldName);
        if (wc == null) {
            wc = this.configManager.getWorldConfig(this.configManager.getWorldDefault());
        }
        if (wc == null) {
            if (!this.configManager.getWorldConfigs().isEmpty()) {
                wc = this.configManager.getWorldConfigs().values().iterator().next();
            } else {
                ChatUtil.send((CommandSender)player, this.configManager.getMessage("location", Map.of("attempts", "0")));
                return;
            }
        }
        ConfigManager.WorldConfig finalWc = wc;
        World world = this.plugin.getServer().getWorld(finalWc.name);
        if (world == null) {
            ChatUtil.send((CommandSender)player, this.configManager.getMessage("world-error", Map.of("world", finalWc.name)));
            return;
        }
        ChatUtil.send((CommandSender)player, this.configManager.getMessage("location", Map.of("attempts", "1")).replace("cannot find", "\u0110ang t\u00ecm..."));
        ((CompletableFuture)this.findSafeLocationAsync(finalWc.name).thenAccept(location -> {
            if (location == null) {
                this.plugin.getScheduler().runForEntity((Plugin)this.plugin, (Entity)player, () -> {
                    ChatUtil.send((CommandSender)player, this.configManager.getMessage("location", Map.of("attempts", String.valueOf(finalWc.maxAttempts))));
                    this.plugin.getQueueManager().handleTeleportFail(player);
                });
                return;
            }
            this.plugin.getScheduler().runAtLocation((Plugin)this.plugin, (Location)location, () -> {
                Location safe = this.getHighestSafeY(world, location.getBlockX(), location.getBlockZ(), location.getBlockY(), finalWc);
                Location target = safe != null ? safe : location;
                this.teleportPlayer(player, target, () -> {
                    ChatUtil.send((CommandSender)player, this.configManager.getMessage("join", Map.of()));
                    if (this.configManager.isInvulnerabilityEnabled()) {
                        this.plugin.getQueueManager().giveInvulnerability(player);
                    }
                    if (this.configManager.isCooldownEnabled() && !player.hasPermission("rynixrtpq.bypass.cooldown") && !player.hasPermission("rtpqueue.bypass.cooldown") && !player.hasPermission("rtpq.bypass.cooldown")) {
                        this.plugin.getCooldownManager().setCooldown(player.getUniqueId(), this.configManager.getCooldownTime());
                    }
                    this.plugin.getSoundManager().playTeleportSound(player);
                }, () -> {
                    ChatUtil.send((CommandSender)player, this.configManager.getMessage("location", Map.of("attempts", String.valueOf(finalWc.maxAttempts))));
                    this.plugin.getQueueManager().handleTeleportFail(player);
                });
            });
        })).exceptionally(ex -> {
            String msg = ex instanceof Throwable ? ((Throwable)ex).getMessage() : String.valueOf(ex);
            this.plugin.getScheduler().runForEntity((Plugin)this.plugin, (Entity)player, () -> ChatUtil.send((CommandSender)player, "&cL\u1ed7i RTPQ: " + msg));
            return null;
        });
    }

    public void teleportDuoWithRetry(List<Player> players, String worldName, Runnable onSuccess, Runnable onFail) {
        if (players == null || players.isEmpty()) {
            if (onFail != null) {
                onFail.run();
            }
            return;
        }
        ConfigManager.WorldConfig wc = this.configManager.getWorldConfig(worldName);
        if (wc == null) {
            wc = this.configManager.getWorldConfig(this.configManager.getWorldDefault());
        }
        if (wc == null) {
            if (!this.configManager.getWorldConfigs().isEmpty()) {
                wc = this.configManager.getWorldConfigs().values().iterator().next();
            } else {
                for (Player p : players) {
                    ChatUtil.send((CommandSender)p, this.configManager.getMessage("location", Map.of("attempts", "0")));
                }
                if (onFail != null) {
                    onFail.run();
                }
                return;
            }
        }
        ConfigManager.WorldConfig finalWc = wc;
        World world = this.plugin.getServer().getWorld(finalWc.name);
        if (world == null) {
            for (Player p : players) {
                ChatUtil.send((CommandSender)p, this.configManager.getMessage("world-error", Map.of("world", finalWc.name)));
            }
            if (onFail != null) {
                onFail.run();
            }
            return;
        }
        for (Player p : players) {
            ChatUtil.send((CommandSender)p, "&a\u0110ang t\u00ecm v\u1ecb tr\u00ed an to\u00e0n cho " + players.size() + " ng\u01b0\u1eddi...");
        }
        ((CompletableFuture)this.findSafeLocationAsync(finalWc.name).thenAccept(location -> {
            if (location == null) {
                for (Player p : players) {
                    this.plugin.getScheduler().runForEntity((Plugin)this.plugin, (Entity)p, () -> ChatUtil.send((CommandSender)p, this.configManager.getMessage("location", Map.of("attempts", String.valueOf(finalWc.maxAttempts)))));
                }
                if (onFail != null) {
                    this.plugin.getScheduler().run((Plugin)this.plugin, onFail);
                }
                return;
            }
            this.plugin.getScheduler().runAtLocation((Plugin)this.plugin, (Location)location, () -> {
                Location safe = this.getHighestSafeY(world, location.getBlockX(), location.getBlockZ(), location.getBlockY(), finalWc);
                Location baseTarget = safe != null ? safe : location;
                int spread = this.configManager.getDuoSpreadDistance();
                ThreadLocalRandom random = ThreadLocalRandom.current();
                for (int i = 0; i < players.size(); ++i) {
                    Location target;
                    Player player = (Player)players.get(i);
                    if (i == 0) {
                        target = baseTarget;
                    } else {
                        double offsetX = random.nextDouble(-spread, spread + 1);
                        double offsetZ = random.nextDouble(-spread, spread + 1);
                        target = baseTarget.clone().add(offsetX, 0.0, offsetZ);
                        Location safeSpread = this.getHighestSafeY(world, target.getBlockX(), target.getBlockZ(), target.getBlockY(), finalWc);
                        if (safeSpread != null) {
                            target = safeSpread;
                        }
                    }
                    Location finalTarget = target;
                    this.teleportPlayer(player, finalTarget, () -> {
                        List<String> otherNames = players.stream().filter(pl -> !pl.getUniqueId().equals(player.getUniqueId())).map(Player::getName).toList();
                        String partnerStr = String.join((CharSequence)", ", otherNames);
                        ChatUtil.send((CommandSender)player, this.configManager.getMessage("duo-teleported", Map.of("partners", partnerStr, "world", finalWc.name)));
                        if (this.configManager.isInvulnerabilityEnabled()) {
                            this.plugin.getQueueManager().giveInvulnerability(player);
                        }
                        if (this.configManager.isCooldownEnabled() && !player.hasPermission("rynixrtpq.bypass.cooldown") && !player.hasPermission("rtpqueue.bypass.cooldown") && !player.hasPermission("rtpq.bypass.cooldown")) {
                            this.plugin.getCooldownManager().setCooldown(player.getUniqueId(), this.configManager.getCooldownTime());
                        }
                        this.plugin.getSoundManager().playTeleportSound(player);
                        this.plugin.getSoundManager().playSuccessSound(player);
                    }, () -> ChatUtil.send((CommandSender)player, this.configManager.getMessage("location", Map.of("attempts", String.valueOf(finalWc.maxAttempts)))));
                }
                if (onSuccess != null) {
                    this.plugin.getScheduler().run((Plugin)this.plugin, onSuccess);
                }
            });
        })).exceptionally(ex -> {
            String msg = ex instanceof Throwable ? ((Throwable)ex).getMessage() : String.valueOf(ex);
            for (Player p : players) {
                this.plugin.getScheduler().runForEntity((Plugin)this.plugin, (Entity)p, () -> ChatUtil.send((CommandSender)p, "&cL\u1ed7i RTPQ: " + msg));
            }
            if (onFail != null) {
                this.plugin.getScheduler().run((Plugin)this.plugin, onFail);
            }
            return null;
        });
    }
}

