# ClientID 1.3.0-fixed (Minecraft 1.21.11)

A modified build of [ClientID by Novinity](https://github.com/Novinity/ClientID). Players can only join if they have **exactly this version** of the mod, and by default **the exact same file**. Their mods and resource packs are checked on the "Joining world" loading screen, before they get any part of the world. On Paper, every mod file is also looked up on Modrinth, and mods that aren't there are shown to admins.

## Downloads

| File | Where it goes |
|---|---|
| [ClientID-Fabric-1.3.0-fixed-1.21.11.jar](https://github.com/itamarbleiberg/modchekerboi/raw/main/ClientID-Fabric-1.3.0-fixed-1.21.11.jar) | **Every player's** `mods` folder (they also need Fabric API). On a **Fabric server**, this same file also goes in the server's `mods` folder. |
| [ClientID-Paper-1.3.0-fixed-1.21.11.jar](https://github.com/itamarbleiberg/modchekerboi/raw/main/ClientID-Paper-1.3.0-fixed-1.21.11.jar) | The `plugins` folder of a **Paper server**. |

Players should delete any older ClientID file from their `mods` folder. If they forget, Fabric still loads the newer one, because 1.3.0-fixed has the higher version number.

## Install on a Paper server

1. Put `ClientID-Paper-1.3.0-fixed-1.21.11.jar` in the server's `plugins` folder and delete any older ClientID plugin. Remove any ClientID file from the server's `mods` folder, because Paper doesn't load mods.
2. Restart the server. The plugin creates **`plugins/ClientID/config.yml`**, or adds the new options to your existing one.
3. The console should show `Players must have exactly ClientID 1.3.0-fixed`. If it doesn't, the plugin didn't load, and nobody is being checked.

Requires Paper for Minecraft 1.21.11. It was tested on Paper 1.21.11 build 132. The plugin has the mod file's SHA-256 built in, so the plugin and the mod must come from the same release. The Modrinth check needs the server to reach `api.modrinth.com`.

## Install on a Fabric server

1. Put `ClientID-Fabric-1.3.0-fixed-1.21.11.jar` in the server's `mods` folder, next to Fabric API. Delete any older ClientID file.
2. Restart the server. The mod creates **`config/clientid.json`**.

The Fabric server version doesn't have the required-mods list or the Modrinth check. Those are only in the Paper plugin.

## What happens when a player joins

A player is kicked while still on the loading screen if:

| Situation | Kick message says |
|---|---|
| No ClientID installed | You need the ClientID mod, download version 1.3.0-fixed (plus your `downloadLink`) |
| Different ClientID version, older or newer | The exact version required and the version they have |
| Same version, but a different file (anything inside it edited, or another build) | Their ClientID file was modified, download it again |
| Banned mods or resource packs, or missing required mods (Paper) | Every mod to remove, every pack to disable and every mod they need, in one message |
| Mods that aren't on Modrinth, when `unknownModAction` is `kick` (Paper) | Each mod's name, ID, version and file name |
| Their game doesn't answer the check within 10 seconds | Try again |

Resource packs are checked again whenever a player changes them while playing. If `disablePieChart` is on, the F3 pie chart and the other debug charts stop working for every player who has the mod, including charts that were already open.

## Mods that aren't on Modrinth (Paper)

The mod sends the SHA-1 of every mod file the player's game loaded. The plugin asks Modrinth which of those exact files it publishes. Any other file is **flagged**. That includes a cheat mod that was renamed to look like a normal mod, because renaming changes the file.

With `unknownModAction: notify` (the default), the player can join, and admins see this in chat:

```
[ClientID] Steve joined with a mod that isn't on Modrinth:
  - Secret Helper (secret-helper 1.0.0, file secret-helper-1.0.0.jar)
[Kick Steve] [Trust these mods]
```

- **Kick** kicks the player and tells them which mods to remove.
- **Trust** adds those exact files to `trustedMods`, so nobody is flagged for them again.
- Clicking a mod line copies its SHA-1.

Admins are players with the `clientid.notify` permission (operators have it). Admins who join later are told how many online players have flagged mods. `/clientid flagged` lists them again. The console always logs the flagged mods.

With `unknownModAction: kick`, players with flagged mods are kicked on the loading screen instead.

If Modrinth can't be reached, players are let in without this one check, and admins and the console are told. All the other checks still run.

**Lunar Client:** Lunar doesn't publish a list of its mods that a server could check. The Fabric mods Lunar offers come from Modrinth, so the Modrinth check recognizes them. ClientID hasn't been tested inside Lunar Client.

## Settings

`plugins/ClientID/config.yml` on Paper, `config/clientid.json` on Fabric.

| Option | Default | What it does |
|---|---|---|
| `requireMod` | `true` | Kick players who don't have ClientID. If `false`, players without it can join, but players who have it are still checked. |
| `requireIdenticalJar` | `true` | The player's ClientID file must be exactly the official file (same SHA-256). |
| `downloadLink` | `""` | Link added to the kick messages that tell players to download ClientID. |
| `keywordBans` | `xray`, `x-ray`, `freecam` | Any mod ID or resource pack name **containing** one of these is banned. |
| `blacklist` | `wurst` | Mod IDs or resource pack names that are banned (exact name, any capitalisation). |
| `whitelist` | `legacy-freecam` | Names here are never banned, even if they match a keyword. |
| `requiredMods` | empty | Paper only. Mod IDs every player must have, for example `sodium`. Players missing any are kicked with the list. |
| `checkUnknownMods` | `true` | Paper only. Look up every mod file on Modrinth and flag the ones that aren't there. |
| `unknownModAction` | `notify` | Paper only. `notify`: the player joins and admins get the Kick and Trust buttons. `kick`: the player is kicked. |
| `trustedMods` | empty | Paper only. Mods that are never flagged. A SHA-1 trusts that exact file (the Trust button adds these). A mod ID trusts any file with that ID. |
| `playerBypass` | empty | Player names or UUIDs that skip every check: they can join without the mod and with any mods or packs. |
| `reversePlayerBypass` | `false` | If `true`, only the players in `playerBypass` are checked. |
| `disablePieChart` | `false` | Turns off the F3 pie chart and debug charts on this server. |
| `logModsOnJoin` | `true` | Logs every player's mods and packs to the console. Banned ones are logged as errors. |

Mods are matched by their mod ID (see `/clientid viewmods <player>`). Resource packs are matched by the name shown in the game's resource pack menu, for example `XRay Pack.zip`.

Run `/clientid reload` after editing. It kicks everyone so they are checked again. If the file has a mistake, the reload is refused and the old settings stay active. On Paper, if the file has a mistake when the server starts, nobody can join until it is fixed and reloaded, so the server is never left without checks.

## Commands

- `/clientid`: versions and the mod file's SHA-256
- `/clientid reload`: reload the settings
- `/clientid viewmods <player>` and `/clientid viewpacks <player>`: what that player's game reported
- `/clientid flagged` (Paper): online players with mods that aren't on Modrinth
- `/clientid kick <player>` (Paper): kick a player and tell them which flagged mods to remove (the Kick button)
- `/clientid trust <player>` (Paper): trust that player's flagged mod files (the Trust button)

On Paper the permissions are `clientid.command`, `clientid.reload`, `clientid.viewmods`, `clientid.viewpacks`, `clientid.notify`, `clientid.kick` and `clientid.trust`. Operators have all of them. On Fabric the commands need operator level 4.

## Limits

- **Everything the server knows comes from the player's own game.** The file checks catch edited or swapped files and other versions. They can't catch someone who rebuilds ClientID to report fake values. No mod that checks players' files can.
- **Mods that are only on CurseForge or a developer's own site get flagged,** because only Modrinth is checked. CurseForge's API needs a private key. Use the Trust button or `trustedMods` for mods you allow.
- **The files are not obfuscated.** ClientID is GPL-3.0, so its source code has to be available (it is in this repository), and obfuscating it would not hide anything.
- **Resource packs are matched by name.** Renaming a pack's file changes its name.
- **Bypass on offline-mode servers:** anyone can join with any name, and offline UUIDs are calculated from the name, so a bypass entry can be impersonated. On online-mode servers, prefer UUIDs, because names can change owners.
- Shader packs (for example Iris shaders) are not checked.
- A game with thousands of mods may not fit in one report. Mod files that don't fit are flagged as "More mods than ClientID can report". If even the mod list doesn't fit, the player is told they have too many mods.
- Paper: Bedrock players joining through Geyser can't install mods, so they are not checked (same as the original plugin). This, and running behind Velocity or BungeeCord, have not been tested. Folia is not supported.

## Changes from the original ClientID

- Players need exactly this ClientID version (the original accepted 1.1.0 or newer on Paper and 1.1.1 or newer on Fabric), and by default the identical file.
- The check runs on the loading screen. Before, players spawned first and spent about 5 seconds in the world before being kicked, even without the mod.
- New in 1.3.0 (Paper): required mods, and every mod file is looked up on Modrinth, with Kick and Trust buttons for admins.
- The version is numbered above the original's, so if a player has an old file too, Fabric loads the new one.
- Players without the mod get a clear message with an optional download link.
- Resource pack kicks name the packs. The original said only "One of your resource packs was deemed to be malicious".
- Pack names containing a comma can be blacklisted. Before, the list format split them apart.
- Packs with translated names (built-in and mod-provided packs) are reported. They were left out before.
- The pie chart setting reaches every player who has the mod, including bypassed players and when `requireMod` is false. Charts that were already open are hidden too.
- `playerBypass` accepts UUIDs and is empty by default. The original default bypassed the accounts `User1` and `User2`.
- Removed the update checkers. On Fabric it could crash the server when a player joined, and both pointed server owners to original builds that don't match this one. Removed bStats from the plugin, so this build doesn't send statistics under the original plugin's ID.
- `/clientid viewmods` and `viewpacks` no longer fail for players without data. `/clientid reload` refuses broken settings files and keeps the old settings. An empty keyword no longer bans every mod, and name matching no longer depends on the server's system language.

## Building

Requires Java 21.

```
./gradlew build
```

This builds both files: `build/libs/ClientID-Fabric-1.3.0-fixed-1.21.11.jar` and `paper/build/libs/ClientID-Paper-1.3.0-fixed-1.21.11.jar`. The builds are reproducible, so the same source always gives the same SHA-256. Build them together: the plugin stores the mod file's SHA-256 and SHA-1.

## License

GPL-3.0, see [LICENCE](LICENCE) and [paper/LICENSE](paper/LICENSE). Original mod and plugin by Novinity: https://github.com/Novinity/ClientID
