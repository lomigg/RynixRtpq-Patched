# RynixRtpq (Patched)

RTP Queue plugin for Paper / Spigot / Folia — teleport **2 (or N) players to the same random location**.

![Java](https://img.shields.io/badge/Java-21%2B-orange)
![Minecraft](https://img.shields.io/badge/Minecraft-1.8--1.21.5%2B-green)
![Folia](https://img.shields.io/badge/Folia-Supported-blue)
![Version](https://img.shields.io/badge/version-2.1.1--patched-blue)

## What is this?

This is a **patched fork** of `RynixRtpq` by RinZz / Rynix Studio. The original plugin is a duo RTP queue system: players join a queue, and when enough players are queued, they're all teleported to the same random location together.

This patched version (`v2.1.1-patched`) fixes several critical bugs and cleans up the codebase.

## Features

- **Queue-based RTP** — players join a queue, system teleports them in batches
- **2 players 1 spot** — both players land at the same coordinates (configurable spread distance)
- **GUI** — inventory-based menu for Join / Leave / World selector / Invite friend
- **BossBar + Title + ActionBar + Sound** feedback
- **Invite system** — invite a specific friend to RTPQ with you
- **Multi-world** — separate config per world (radius, min-y, max-y, unsafe blocks)
- **Safe teleport** — avoids lava / water / magma / cactus / fire
- **Cooldown + invulnerability** after teleport
- **Anti-grief** — taking damage kicks you from queue
- **Folia supported** — real `GlobalRegionScheduler` / `RegionScheduler` / `EntityScheduler` / `AsyncScheduler` adapters, not stubs
- **Wide version support** — Java 21-25, MC 1.8 → 1.21.5+

## Installation

1. Download `RynixRtpq.jar` from this repository
2. Drop into your server's `plugins/` folder
3. **Delete** any existing `plugins/RynixRtpq/` folder (config schema changed)
4. **Restart** server (don't `/reload`)
5. Run `/rtpq` to open the GUI

### Requirements

- Java 21 or newer
- Paper / Spigot / Folia 1.8+
- (For Folia) Folia 1.19.4+

## Commands

| Command | Permission | Description |
|---------|------------|-------------|
| `/rtpq` | `rynixrtpq.use` (default: true) | Open RTPQ Queue GUI |
| `/rtpqueue` | `rtpqueue.admin` (default: op) | Open GUI + admin subcommands |
| `/rtpqueue reload` | `rtpqueue.admin` | Reload config |
| `/rtpqueue clear` | `rtpqueue.admin` | Clear queue |
| `/rtpqueue list` | `rtpqueue.admin` | View queue stats |
| `/rtpqueue accept <player>` | — | Accept invite |

Aliases: `/rtp`, `/wild`, `/randomtp`, `/rtpduo`, `/mchashqueue`, `/rtpqadmin`, `/rrtp`, `/rtpqgui`

## Configuration

Edit `plugins/RynixRtpq/config.yml`. Key sections:

```yaml
duo:
  enabled: true
  size: 2                    # number of players per batch
  same-location: true        # teleport together at same spot
  spread-distance: 2         # blocks between players
  solo-after-seconds: 60     # solo RTP if no match within 60s (0 = disable)

list-world:
  world:
    require: 2               # players needed per batch
    radius: 500              # RTP radius from center
    min-radius: 50
    attempts: 20             # location search attempts
    min-y: 62
    max-y: 200
    unsafe-block: [WATER, LAVA, MAGMA_BLOCK]
```

## What was patched

### Bug fixes

1. **`RTPService.findSafeLocationSync`** — was returning the first random location unconditionally, silently ignoring the configured `attempts` retry count. Now properly retries up to `maxAttempts` times until a safe location is found.

2. **`ConfigManager.getDuoSoloAfterSeconds`** — was hardcoded to `return 0`, silently disabling the `duo.solo-after-seconds` feature declared in config. Now returns the configured value.

3. **`QueueManager.processing` flag race condition** — was a plain `boolean` field, causing a visibility race on Folia (real multi-threading) between `processQueue()` (region thread) and the async callback in `executeDuoTeleport()`. Replaced with `AtomicBoolean`.

4. **`BossBar.setProgress` divide-by-zero** — when `require=0` config was used, the progress calculation produced `Infinity` and crashed `setProgress()`. Added guard.

5. **`InviteManager.acceptInvite`** — bypassed cooldown and max-queue-size checks by calling `addToQueue` directly. Now respects return value and aborts accept on failure.

### Config validation (prevents plugin crash on bad config)

- `delay-between-teleports: 0` → clamped to `1` (was crashing `runTaskTimer`)
- `min-radius > radius` → clamped + warning logged
- `min-y > max-y` → swapped + warning logged
- `require: 0` → clamped to `1`

### Cleanup

- Removed 32-line ASCII-art startup banner from console (was noise on production servers)
- Removed `Author: RinZz` promotion from `/rtpqueue help`, `/rtpqueue list`, and runtime log messages
- Removed author promotion comments from `config.yml`
- Replaced `DUO` branding with `RTPQ` in all player-facing text
- Trimmed `CompatibilityUtil` banner from 12 lines to 1 summary line
- Fixed Java version string in plugin startup logs (was hardcoded `v2.0`)

## Building from source

```bash
git clone https://github.com/lomigg/RynixRtpq-Patched.git
cd RynixRtpq-Patched
mvn clean package
# Output: target/RynixRtpq-2.1.1-patched.jar
```

Requires JDK 21+.

## Project structure

```
RynixRtpq-Patched/
├── README.md
├── LICENSE
├── pom.xml                    # Maven build
├── RynixRtpq.jar              # Pre-built patched JAR (81 KB)
└── src/main/
    ├── java/com/rynix/rtpq/  # Java source
    └── resources/
        ├── plugin.yml         # Plugin metadata
        └── config.yml         # Default config
```

## Credits

- Original plugin: **RinZz / Rynix Studio** (https://rynix.studio)
- Patched version: bug fixes, config validation, Folia race condition fix, code cleanup

## License

All rights belong to the original author RinZz / Rynix Studio.
This patched version is provided as-is for personal/server use.
