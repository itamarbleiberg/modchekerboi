package dev.novinity.clientid.utils;

import dev.novinity.clientid.ClientID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;

/** Tells admins (players with clientid.notify, and the console) about flagged mods. */
public final class Notifications {
    public static final String PERMISSION = "clientid.notify";
    private static final int MAX_LINES = 10;

    private Notifications() {
    }

    public static void playerFlagged(ClientID plugin, String playerName, List<FlaggedMod> flagged) {
        Component message = flaggedMessage(playerName, flagged, true);
        for (Player admin : Bukkit.getOnlinePlayers()) {
            if (admin.hasPermission(PERMISSION)) admin.sendMessage(message);
        }
        plugin.getLogger().warning(playerName + " joined with mods that are not on Modrinth:");
        for (FlaggedMod mod : flagged) {
            plugin.getLogger().warning("- " + mod.display() + (mod.sha1().isEmpty() ? "" : " SHA-1 " + mod.sha1()));
        }
        plugin.getLogger().warning("Use /clientid kick " + playerName + " or /clientid trust " + playerName);
    }

    public static void lookupFailed(ClientID plugin, String playerName, String reason) {
        Component message = Component.text("[ClientID] Couldn't check " + playerName + "'s mods on Modrinth (" + reason
                + "), so they were let in without that check.", NamedTextColor.GOLD);
        for (Player admin : Bukkit.getOnlinePlayers()) {
            if (admin.hasPermission(PERMISSION)) admin.sendMessage(message);
        }
        plugin.getLogger().warning("Couldn't check " + playerName + "'s mods on Modrinth (" + reason + "), so they were let in without that check");
    }

    /**
     * @param buttons add clickable [Kick] and [Trust] buttons (chat only; the console gets plain text)
     */
    public static Component flaggedMessage(String playerName, List<FlaggedMod> flagged, boolean buttons) {
        Component message = Component.text("[ClientID] " + playerName + " joined with "
                + (flagged.size() == 1 ? "a mod that isn't" : flagged.size() + " mods that aren't") + " on Modrinth:", NamedTextColor.GOLD);
        int shown = 0;
        for (FlaggedMod mod : flagged) {
            if (shown++ == MAX_LINES) {
                message = message.append(Component.newline())
                        .append(Component.text("  and " + (flagged.size() - MAX_LINES) + " more (/clientid flagged)", NamedTextColor.YELLOW));
                break;
            }
            Component line = Component.text("  - " + mod.display(), NamedTextColor.YELLOW);
            if (!mod.sha1().isEmpty()) {
                line = line.hoverEvent(HoverEvent.showText(Component.text("SHA-1 " + mod.sha1() + "\nClick to copy", NamedTextColor.GRAY)))
                        .clickEvent(ClickEvent.copyToClipboard(mod.sha1()));
            }
            message = message.append(Component.newline()).append(line);
        }
        if (buttons) {
            boolean canTrust = flagged.stream().anyMatch(mod -> !mod.isTruncated());
            message = message.append(Component.newline())
                    .append(button("[Kick " + playerName + "]", NamedTextColor.RED, "/clientid kick " + playerName,
                            "Kick " + playerName + " and tell them which mods to remove"));
            if (canTrust) {
                message = message.append(Component.text("  "))
                        .append(button("[Trust these mods]", NamedTextColor.GREEN, "/clientid trust " + playerName,
                                "Stop flagging these exact mod files for every player"));
            }
        }
        return message;
    }

    public static void send(CommandSender sender, Component message) {
        sender.sendMessage(message);
    }

    private static Component button(String label, NamedTextColor color, String command, String hover) {
        return Component.text(label, color, TextDecoration.BOLD)
                .clickEvent(ClickEvent.runCommand(command))
                .hoverEvent(HoverEvent.showText(Component.text(hover, NamedTextColor.GRAY)));
    }
}
