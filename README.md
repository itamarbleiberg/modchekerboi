# ClientID 1.2.0-fixed (Minecraft 1.21.11)

A modified build of [ClientID by Novinity](https://github.com/Novinity/ClientID). Players can only join if they have **exactly this version** of the mod, and by default **the exact same file**. Their mods and resource packs are checked on the "Joining world" loading screen, before they get any part of the world.

## Downloads

| File | Where it goes |
|---|---|
| [ClientID-Fabric-1.2.0-fixed-1.21.11.jar](https://github.com/itamarbleiberg/modchekerboi/raw/main/ClientID-Fabric-1.2.0-fixed-1.21.11.jar) | **Every player's** `mods` folder (they also need Fabric API). On a **Fabric server**, this same file also goes in the server's `mods` folder. |
| [ClientID-Paper-1.2.0-fixed-1.21.11.jar](https://github.com/itamarbleiberg/modchekerboi/raw/main/ClientID-Paper-1.2.0-fixed-1.21.11.jar) | The `plugins` folder of a **Paper server**. |

Players must delete any older ClientID file from their `mods` folder.

## Install on a Paper server

1. Put `ClientID-Paper-1.2.0-fixed-1.21.11.jar` in the server's `plugins` folder. Remove any ClientID file from the server's `mods` folder, because Paper doesn't load mods.
2. Restart the server. The plugin creates **`plugins/ClientID/config.yml`**.
3. The console should show `Players must have exactly ClientID 1.2.0-fixed`. If it doesn't, the plugin didn't load, and nobody is being checked.

Requires Paper for Minecraft 1.21.11. It was tested on Paper 1.21.11 build 132. The plugin has the mod file's SHA-256 built in, so the plugin and the mod must come from the same release.

## Install on a Fabric server

1. Put `ClientID-Fabric-1.2.0-fixed-1.21.11.jar` in the server's `mods` folder, next to Fabric API. Delete any older ClientID file.
2. Restart the server. The mod creates **`config/clientid.json`**.

## What happens when a player joins

A player is kicked while still on the loading screen if:

| Situation | Kick message says |
|---|---|
| No ClientID installed | You need the ClientID mod, download version 1.2.0-fixed (plus your `downloadLink`) |
| Different ClientID version, older or newer | The exact version required and the version they have |
| Same version, but a different file (anything inside it edited, or another build) | Their ClientID file was modified, download it again |
| Banned mods or resource packs | Every mod to remove and every pack to disable, in one message |
| Their game doesn't answer the check within 10 seconds | Try again |

Resource packs are checked again whenever a player changes them while playing. If `disablePieChart` is on, the F3 pie chart and the other debug charts stop working for every player who has the mod, including charts that were already open.

## Settings

Both versions have the same options: `plugins/ClientID/config.yml` on Paper, `config/clientid.json` on Fabric.

| Option | Default | What it does |
|---|---|---|
| `requireMod` | `true` | Kick players who don't have ClientID. If `false`, players without it can join, but players who have it are still checked. |
| `requireIdenticalJar` | `true` | The player's ClientID file must be exactly the official file (same SHA-256). |
| `downloadLink` | `""` | Link added to the kick messages that tell players to download ClientID. |
| `keywordBans` | `xray`, `x-ray`, `freecam` | Any mod ID or resource pack name **containing** one of these is banned. |
| `blacklist` | `wurst` | Mod IDs or resource pack names that are banned (exact name, any capitalisation). |
| `whitelist` | `legacy-freecam` | Names here are never banned, even if they match a keyword. |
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

On Paper these need the permissions `clientid.command`, `clientid.reload`, `clientid.viewmods` and `clientid.viewpacks` (operators have them). On Fabric they need operator level 4.

## Limits

- **Everything the server knows comes from the player's own game.** The file check catches edited or swapped files and other versions. It can't catch someone who rebuilds ClientID to report fake values. No mod that checks players' files can.
- **The files are not obfuscated.** ClientID is GPL-3.0, so its source code has to be available (it is in this repository), and obfuscating it would not hide anything.
- **Mod IDs are chosen by each mod.** A cheat mod whose ID was renamed won't match the blacklist.
- **Resource packs are matched by name.** Renaming a pack's file changes its name.
- **Bypass on offline-mode servers:** anyone can join with any name, and offline UUIDs are calculated from the name, so a bypass entry can be impersonated. On online-mode servers, prefer UUIDs, because names can change owners.
- Shader packs (for example Iris shaders) are not checked.
- Paper: Bedrock players joining through Geyser can't install mods, so they are not checked (same as the original plugin). This, and running behind Velocity or BungeeCord, have not been tested. Folia is not supported.

## Changes from the original ClientID

- Players need exactly this ClientID version (the original accepted 1.1.0 or newer on Paper and 1.1.1 or newer on Fabric), and by default the identical file.
- Version 1.2.0-fixed is numbered above 1.1.4, so if a player has both the old and the new file, Fabric loads the new one.
- The check runs on the loading screen. Before, players spawned first and spent about 5 seconds in the world before being kicked, even without the mod.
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

This builds both files: `build/libs/ClientID-Fabric-1.2.0-fixed-1.21.11.jar` and `paper/build/libs/ClientID-Paper-1.2.0-fixed-1.21.11.jar`. The builds are reproducible, so the same source always gives the same SHA-256. Build them together: the plugin stores the mod file's SHA-256.

## License

GPL-3.0, see [LICENCE](LICENCE) and [paper/LICENSE](paper/LICENSE). Original mod and plugin by Novinity: https://github.com/Novinity/ClientID
