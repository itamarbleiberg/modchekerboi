package dev.novinity.clientid.commands;

import dev.novinity.clientid.ClientID;
import dev.novinity.clientid.utils.ConfigManager;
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
import java.util.function.Function;

public final class CommandManager implements TabExecutor {
    private static final String PREFIX = "[ClientID] ";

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

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> {
                if (allowed(sender, "clientid.reload")) reload(sender);
            }
            case "viewmods" -> {
                if (allowed(sender, "clientid.viewmods")) view(sender, args, "mod list", ClientID.ClientData::mods);
            }
            case "viewpacks" -> {
                if (allowed(sender, "clientid.viewpacks")) view(sender, args, "pack list", ClientID.ClientData::packs);
            }
            default -> sender.sendMessage(red("Usage: /clientid [reload | viewmods <player> | viewpacks <player>]"));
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
        if (args.length < 2) {
            sender.sendMessage(red("Usage: /clientid " + args[0].toLowerCase(Locale.ROOT) + " <player>"));
            return;
        }
        Player target = plugin.getServer().getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(red("Player not found."));
            return;
        }
        ClientID.ClientData data = plugin.clientData.get(target.getUniqueId());
        if (data == null) {
            sender.sendMessage(red(target.getName() + " did not send a " + label + " (they joined without ClientID)."));
            return;
        }
        sender.sendMessage(Component.text(target.getName() + "'s " + label + ":", NamedTextColor.GOLD));
        sender.sendMessage(green(String.join(", ", getter.apply(data))));
    }

    private static boolean allowed(CommandSender sender, String permission) {
        if (sender.hasPermission(permission)) return true;
        sender.sendMessage(red("You don't have permission to do that."));
        return false;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        List<String> result = new ArrayList<>();
        if (args.length == 1) {
            for (String sub : List.of("reload", "viewmods", "viewpacks")) {
                if (sub.startsWith(args[0].toLowerCase(Locale.ROOT)) && sender.hasPermission("clientid." + sub)) result.add(sub);
            }
        } else if (args.length == 2 && (args[0].equalsIgnoreCase("viewmods") || args[0].equalsIgnoreCase("viewpacks"))) {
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
