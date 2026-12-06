package dev.novinity.clientid.commands;

import dev.novinity.clientid.ClientID;
import dev.novinity.clientid.utils.ConfigManager;
import dev.novinity.clientid.utils.FlaggedMod;
import dev.novinity.clientid.utils.KickMessages;
import dev.novinity.clientid.utils.Notifications;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

public final class CommandManager implements TabExecutor {
    private static final String PREFIX = "[ClientID] ";
    private static final Map<String, String> PERMISSIONS = Map.of(
            "reload", "clientid.reload",
            "viewmods", "clientid.viewmods",
            "viewpacks", "clientid.viewpacks",
            "flagged", Notifications.PERMISSION,
            "kick", "clientid.kick",
            "trust", "clientid.trust");
    private static final List<String> SUBCOMMANDS = List.of("reload", "viewmods", "viewpacks", "flagged", "kick", "trust");

    private final ClientID plugin;

    public CommandManager(ClientID plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            sender.sendMessage(green(PREFIX + "Plugin version " + plugin.getPluginMeta().getVersion()));
            sender.sendMessage(green(PREFIX + "Players need ClientID " + plugin.clientInfo().version()
                    + " (" + plugin.clientInfo().fileName() + ")"));
            sender.sendMessage(green(PREFIX + "Mod JAR SHA-256 " + plugin.clientInfo().sha256()));
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        String permission = PERMISSIONS.get(sub);
        if (permission == null) {
            sender.sendMessage(red("Usage: /clientid [reload | viewmods <player> | viewpacks <player> | flagged | kick <player> | trust <player>]"));
            return true;
        }
        if (!sender.hasPermission(permission)) {
            sender.sendMessage(red("You don't have permission to do that."));
            return true;
        }
        switch (sub) {
            case "reload" -> reload(sender);
            case "viewmods" -> view(sender, args, "mod list", ClientID.ClientData::mods);
            case "viewpacks" -> view(sender, args, "pack list", ClientID.ClientData::packs);
            case "flagged" -> flagged(sender);
            case "kick" -> kick(sender, args);
            case "trust" -> trust(sender, args);
            default -> { }
        }
        return true;
    }

    private void reload(CommandSender sender) {
        boolean hadSettings = plugin.settings() != null;
        try {
            plugin.setSettings(ConfigManager.load(plugin));
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to reload config.yml: " + e.getMessage());
            sender.sendMessage(red(PREFIX + "config.yml has an error: " + e.getMessage() + ". "
                    + (hadSettings ? "The previous settings are still active." : "Nobody can join until it is fixed.")));
            return;
        }
        sender.sendMessage(green(PREFIX + "Reloaded config!"));
        plugin.getLogger().info("Reloaded config!");
        // Everyone is checked again under the new settings.
        for (Player player : List.copyOf(plugin.getServer().getOnlinePlayers())) {
            player.kick(red("Config reloaded. Please rejoin."));
        }
    }

    private void view(CommandSender sender, String[] args, String label, Function<ClientID.ClientData, List<String>> getter) {
        Player target = target(sender, args);
        if (target == null) return;
        ClientID.ClientData data = plugin.clientData.get(target.getUniqueId());
        if (data == null) {
            sender.sendMessage(red(target.getName() + " did not send a " + label + " (they joined without ClientID)."));
            return;
        }
        sender.sendMessage(Component.text(target.getName() + "'s " + label + ":", NamedTextColor.GOLD));
        sender.sendMessage(green(String.join(", ", getter.apply(data))));
    }

    private void flagged(CommandSender sender) {
        boolean any = false;
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            ClientID.ClientData data = plugin.clientData.get(player.getUniqueId());
            if (data == null || data.flagged().isEmpty()) continue;
            any = true;
            sender.sendMessage(Notifications.flaggedMessage(player.getName(), data.flagged(), sender instanceof Player));
        }
        if (!any) sender.sendMessage(green(PREFIX + "No online players have mods that aren't on Modrinth."));
    }

    private void kick(CommandSender sender, String[] args) {
        Player target = target(sender, args);
        if (target == null) return;
        ClientID.ClientData data = plugin.clientData.get(target.getUniqueId());
        List<FlaggedMod> flagged = data == null ? List.of() : data.flagged();
        target.kick(KickMessages.kickedByAdmin(flagged));
        sender.sendMessage(green(PREFIX + "Kicked " + target.getName() + "."));
        plugin.getLogger().info(sender.getName() + " kicked " + target.getName() + " for their flagged mods");
    }

    private void trust(CommandSender sender, String[] args) {
        Player target = target(sender, args);
        if (target == null) return;
        ClientID.ClientData data = plugin.clientData.get(target.getUniqueId());
        if (data == null || data.flagged().isEmpty()) {
            sender.sendMessage(red(target.getName() + " has no flagged mods."));
            return;
        }
        List<String> entries = data.flagged().stream().map(FlaggedMod::trustEntry).filter(Objects::nonNull).toList();
        if (entries.isEmpty()) {
            sender.sendMessage(red(target.getName() + "'s flagged mods can't be trusted (ClientID couldn't report all of their mod files)."));
            return;
        }
        try {
            plugin.setSettings(ConfigManager.addTrustedMods(plugin, entries));
        } catch (Exception e) {
            plugin.getLogger().severe("Could not add trusted mods to config.yml: " + e.getMessage());
            sender.sendMessage(red(PREFIX + "Could not update config.yml: " + e.getMessage()));
            return;
        }

        // Clear these mods from every online player who has the same files.
        for (Map.Entry<java.util.UUID, ClientID.ClientData> entry : plugin.clientData.entrySet()) {
            List<FlaggedMod> remaining = entry.getValue().flagged().stream()
                    .filter(mod -> mod.isTruncated() || !plugin.settings().isTrusted(mod.modId(), mod.sha1()))
                    .toList();
            plugin.clientData.computeIfPresent(entry.getKey(), (uuid, old) -> old.withFlagged(remaining));
        }
        sender.sendMessage(green(PREFIX + "Trusted " + entries.size() + (entries.size() == 1 ? " mod" : " mods")
                + " from " + target.getName() + ". They were added to trustedMods in config.yml."));
        plugin.getLogger().info(sender.getName() + " trusted " + target.getName() + "'s flagged mods: " + String.join(", ", entries));
    }

    private Player target(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(red("Usage: /clientid " + args[0].toLowerCase(Locale.ROOT) + " <player>"));
            return null;
        }
        Player target = plugin.getServer().getPlayerExact(args[1]);
        if (target == null) sender.sendMessage(red("Player not found."));
        return target;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        List<String> result = new ArrayList<>();
        if (args.length == 1) {
            for (String sub : SUBCOMMANDS) {
                if (sub.startsWith(args[0].toLowerCase(Locale.ROOT)) && sender.hasPermission(PERMISSIONS.get(sub))) result.add(sub);
            }
        } else if (args.length == 2 && List.of("viewmods", "viewpacks", "kick", "trust").contains(args[0].toLowerCase(Locale.ROOT))) {
            for (Player player : plugin.getServer().getOnlinePlayers()) {
                if (player.getName().toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT))) result.add(player.getName());
            }
        }
        return result;
    }

    private static Component green(String text) {
        return Component.text(text, NamedTextColor.GREEN);
    }

    private static Component red(String text) {
        return Component.text(text, NamedTextColor.RED);
    }
}
