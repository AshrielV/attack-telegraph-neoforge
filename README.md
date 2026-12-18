# Attack Telegraph

Mobs briefly flash white (and optionally play a warning sound) before attacking
players, so shields and dodging are meaningful.

This is a modified derivative of **"Simple attack telegraph" by Leviathon001**
(https://www.curseforge.com/minecraft/mc-mods/simple-attack-telegraph), extended
to cover ranged attacks and brain-based melee attacks. See [License](#license).

- Minecraft **1.21.1**, NeoForge **21.1.x**, Java **21**
- Install on **both client and server** (the server decides when attacks wind up;
  the client renders the flash)
- Mod id `telegraph`, version `1.1.0`

## What gets telegraphed

The hooks are on shared vanilla AI classes, not on individual mobs, so modded mobs
that use the same vanilla goals/behaviors are covered automatically. Telegraphs
only trigger when the target is a living, non-creative, non-spectator **player**,
and the mob passes the configured blacklist/whitelist (see Config).

| Attack seam (vanilla class) | Examples |
|---|---|
| `MeleeAttackGoal` | zombies, skeletons (melee), most goal-based melee mobs |
| `LeapAtTargetGoal` | spiders |
| Brain `MeleeAttack.create(cooldown)` behavior | **hoglin, zoglin, warden (melee), piglin, piglin brute**, modded brain mobs |
| `RangedBowAttackGoal` | **skeletons** and other bow mobs |
| `RangedCrossbowAttackGoal` | **pillagers** and other crossbow-goal mobs |
| Brain `CrossbowAttack` behavior | piglins with crossbows, modded brain mobs |
| `RangedAttackGoal` | **witches** (thrown potions) and other generic ranged mobs |

### Timing

- **Melee / leap / brain melee:** the flash starts when the hit would have landed;
  the hit is delayed by `windupTicks` (default 10). If you dodge out of range or
  out of sight during the wind-up, the attack whiffs. Attack cadence is preserved:
  the wind-up counts as part of the mob's normal cooldown.
- **Ranged:** the flash is fitted inside the vanilla draw/charge/cooldown window
  (bow draw, crossbow charged delay, witch attack interval), so with the default
  wind-up the projectile is fired on the vanilla schedule. A wind-up longer than
  that window — or line of sight regained only at the last moment — holds the shot
  for the remainder, and the next interval is shortened by the held time.

### What is not telegraphed

- Attacks that don't go through the classes above: custom modded attack goals or
  behaviors, direct `doHurtTarget` calls, creeper explosions, warden sonic boom,
  guardian beams, evoker fangs, etc.
- Blaze, ghast and vex attacks are intentionally not pursued (they already have
  attack indicators); they are not excluded by any special rule either.

## Config

Common config: `config/telegraph-common.toml` (server-authoritative for gameplay;
keep client and server in sync for consistent flash/sound settings).

| Key | Default | Meaning |
|---|---|---|
| `windupTicks` | `10` | Ticks a mob winds up before its melee/leap/brain-melee attack lands (20 = 1s). |
| `extraCooldownTicks` | `10` | Extra ticks added to goal-melee attack cooldown vs players; wind-up happens inside this time. `0` = vanilla timing. |
| `extraReach` | `0.6` | Extra melee reach (blocks) when a goal-melee hit lands after a wind-up. |
| `leapMobs` | `["minecraft:spider", "minecraft:cave_spider"]` | Mobs that attack by leaping; they don't get the `extraReach` bonus. |
| `leapCooldownTicks` | `40` | Minimum ticks between a mob's leaps. |
| `telegraphRangedAttacks` | `true` | Telegraph bow/crossbow/ranged projectile attacks. |
| `rangedWindupTicks` | `0` | Ticks before a projectile fires that the flash starts. `0` = use `windupTicks`. |
| `playSound` | `true` | Play a short warning sound at wind-up start. |
| `soundVolume` | `0.12` | Warning sound volume (1.0 = full). |
| `showFlash` | `true` | Flash the mob white on the client while it winds up. |
| `listMode` | `BLACKLIST` | `BLACKLIST`: every mob is affected except `mobList`. `WHITELIST`: only `mobList` mobs are affected. |
| `mobList` | `[]` | Entity ids used by `listMode`, e.g. `["minecraft:zombie", "somemod:some_mob"]`. |

`extraCooldownTicks` and `extraReach` are melee-only and are not applied to
ranged attacks.

## Building

JDK 21 (e.g. Eclipse Temurin 21 LTS) + the included Gradle wrapper
(ModDevGradle, NeoForge 21.1.268):

```
./gradlew build
```

## License

Dual licensing:

- The **original mod and its code** are © **Leviathon001**, licensed under the
  **Creative Commons Attribution 4.0 International License (CC BY 4.0)**:
  https://creativecommons.org/licenses/by/4.0/
  Original project: https://www.curseforge.com/minecraft/mc-mods/simple-attack-telegraph
  Changes were made to the original work in this derivative version.
  (The original `telegraph-1.0.1.jar` metadata still said "All Rights Reserved";
  the author has confirmed on CurseForge that the project is CC BY 4.0 and that
  the jar metadata was not updated.)
- **Modifications and new code** in this derivative version are © AshrielV,
  licensed under the **MIT License** (see `LICENSE`).

See `NOTICE` for the full attribution statement.
