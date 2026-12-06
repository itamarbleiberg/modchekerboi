# ClientID 1.1.4-fixed.2 (Fabric, Minecraft 1.21.11)

A modified build of [ClientID by Novinity](https://github.com/Novinity/ClientID). The server only lets players in if they have **exactly this version** of the mod, and by default **the exact same file** as the server.

**Download:** [ClientID-Fabric-1.1.4-fixed.2-1.21.11.jar](https://github.com/itamarbleiberg/modchekerboi/raw/main/ClientID-Fabric-1.1.4-fixed.2-1.21.11.jar)

It is one file. The same JAR is the server mod and the player mod.

## Install

1. **Server:** put the JAR in the server's `mods` folder, next to Fabric API. Delete any older ClientID JAR from that folder.
2. **Players:** put the **same file** in their `mods` folder (they also need Fabric API). They must delete any older ClientID JAR.
3. Start the server once. It creates `config/clientid.json` (or adds the new options to your existing one).

The server prints its JAR's SHA-256 at startup, and `/clientid` shows it too.

## What happens when a player joins

The check runs on the "Joining world" loading screen, before the player receives any part of the world. A player is kicked if:

| Situation | Kick message says |
|---|---|
| No ClientID installed | You need the ClientID mod, download version 1.1.4-fixed.2 (plus your `downloadLink`) |
| Different ClientID version (older or newer) | The exact version required and the version they have |
| Same version, but the JAR file differs from the server's (any file inside it edited, or a different build) | Their ClientID file was modified, download it again |
| Banned mods or resource packs | Every mod to remove and every pack to disable, in one message |
| Their game doesn't answer the check within 10 seconds | Try again |

Resource packs are checked again whenever the player changes them in-game. If `disablePieChart` is on, the F3 pie chart and the other debug charts stop working for every player who has the mod, including charts that were already open.

## Config (`config/clientid.json`)

| Option | Default | What it does |
|---|---|---|
| `requireMod` | `true` | Kick players who don't have ClientID. If `false`, players without it can join, but players who have it are still checked. |
| `requireIdenticalJar` | `true` | Player's ClientID JAR must be byte-for-byte the same file as the server's. |
| `downloadLink` | `""` | Link added to the kick messages that tell players to download ClientID, for example the download link above. |
| `keywordBans` | `xray`, `x-ray`, `freecam` | Any mod ID or resource pack name **containing** one of these is banned. |
| `blacklist` | `wurst` | Mod IDs or resource pack names that are banned (exact name, any capitalisation). |
| `whitelist` | `legacy-freecam` | Exceptions: names here are never banned, even if they match a keyword. |
| `playerBypass` | empty | Player names or UUIDs that skip every check (they can join without the mod and with any mods). |
| `reversePlayerBypass` | `false` | If `true`, everyone **except** the players in `playerBypass` skips the checks. |
| `disablePieChart` | `false` | Turns off the F3 pie chart and debug charts on this server. |
| `logModsOnJoin` | `true` | Logs every player's mods and packs; banned ones are logged as errors. |

Mods are matched by their mod ID (shown by `/clientid viewmods <player>`). Resource packs are matched by the name shown in the resource pack menu.

Run `/clientid reload` after editing. It kicks everyone so they are re-checked. If the file has a mistake, the reload is refused and the old config stays active.

## Commands (operator level 4)

- `/clientid`: version and JAR SHA-256
- `/clientid reload`: reload the config
- `/clientid viewmods <player>` / `/clientid viewpacks <player>`: what that player's game reported

## Limits

- **Everything the server knows comes from the player's own game.** The JAR check catches edited or swapped files and old or other builds. It cannot catch someone who decompiles ClientID and rebuilds it to report fake values. No client-side mod checker can.
- **The JAR is not obfuscated.** ClientID is GPL-3.0, so its source must be available to anyone you give the JAR to (it is in this repository). Obfuscating it would not hide anything.
- **Mod IDs are chosen by each mod.** A cheat mod whose ID was renamed in its `fabric.mod.json` will not match the blacklist.
- **Resource packs are matched by name.** Renaming a pack's file changes its name.
- **Bypass on offline-mode servers:** anyone can join with any name, and offline UUIDs are calculated from the name, so a bypass entry can be impersonated. On online-mode servers, prefer UUIDs: names can change owners.
- Shader packs (for example Iris shaders) are not checked.

## Changes from ClientID 1.1.4 (modified 2026-12-05)

- Players must have exactly the server's ClientID version (was: 1.1.1 or newer), and by default the identical JAR file.
- The check runs during the loading screen. Before, players spawned first and got about 5 seconds of world data before being kicked, even without the mod.
- Clear kick message for players without the mod, with an optional download link.
- Resource pack kicks now name the packs (before: "One of your resource packs was deemed to be malicious").
- Pack names containing a comma can now be blacklisted (the old list format split them apart).
- Packs with translated names (built-in and mod-provided packs) are now reported; they were left out before.
- The pie chart setting now reaches players when `requireMod` is `false` and bypassed players who have the mod; before, neither got it. Charts that were already open are now hidden too.
- `playerBypass` accepts UUIDs and is empty by default. The old default bypassed the accounts `User1` and `User2`.
- Removed the update checker. When a newer Fabric ClientID appeared on Modrinth, it crashed the server on the next player join unless fabric-permissions-api was installed, and it told admins to install upstream builds that would not match this one.
- `/clientid viewmods` and `viewpacks` no longer error for players without data.
- `/clientid reload` refuses an empty or broken config and keeps the old one. Before, an empty file was accepted and then every join failed with "Invalid player data".
- An empty entry in `keywordBans` no longer bans every mod, and name matching no longer depends on the server's system language.

## Building

Requires Java 21.

```
./gradlew build
```

The JAR is written to `build/libs/ClientID-Fabric-1.1.4-fixed.2-1.21.11.jar`.

## License

GPL-3.0, see [LICENCE](LICENCE). Original mod by Novinity: https://github.com/Novinity/ClientID
