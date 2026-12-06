package dev.novinity.clientid.utils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import java.util.List;

public final class KickMessages {
    private static final String CONTACT = "If this is believed to be an error, please contact the server owner.";

    private KickMessages() {
    }

    public static Component missingMod(ClientInfo client, Settings settings) {
        return red("You need the ClientID mod to join this server.\n\n"
                + "Download ClientID version " + client.version() + " and put it in your mods folder."
                + downloadLine(settings));
    }

    public static Component wrongVersion(ClientInfo client, String playerVersion, Settings settings) {
        return red("Wrong ClientID version.\n\n"
                + "This server requires exactly ClientID " + client.version() + ".\n"
                + "You have ClientID " + playerVersion + ".\n\n"
                + "Replace it with version " + client.version() + "."
                + downloadLine(settings));
    }

    public static Component modifiedJar(ClientInfo client, Settings settings) {
        return red("Your ClientID file has been modified or is not the one this server uses.\n\n"
                + "Delete it and download ClientID " + client.version() + " again."
                + downloadLine(settings));
    }

    /** Banned mods and packs, and required mods that are missing, in one message. */
    public static Component failedCheck(List<String> mods, List<String> packs, List<String> missing) {
        StringBuilder message = new StringBuilder("Failed ClientID check.\n");
        boolean first = true;
        first = section(message, first, "The following mods must be removed to play:", mods);
        first = section(message, first, "The following resource packs must be disabled to play:", packs);
        section(message, first, "You need these mods to play here:", missing);
        message.append('\n').append(CONTACT);
        return red(message.toString());
    }

    public static Component bannedContent(List<String> mods, List<String> packs) {
        return failedCheck(mods, packs, List.of());
    }

    public static Component unknownMods(List<FlaggedMod> flagged) {
        StringBuilder message = new StringBuilder("Failed ClientID check.\n");
        section(message, true, "These mods aren't on Modrinth, so this server doesn't allow them:",
                flagged.stream().map(FlaggedMod::display).toList());
        message.append('\n').append(CONTACT);
        return red(message.toString());
    }

    public static Component kickedByAdmin(List<FlaggedMod> flagged) {
        if (flagged.isEmpty()) return red("You were kicked by a server admin.");
        StringBuilder message = new StringBuilder();
        section(message, true, "A server admin kicked you because of these mods:",
                flagged.stream().map(FlaggedMod::display).toList());
        message.append("\nRemove them to play here. ").append(CONTACT);
        return red(message.toString());
    }

    public static Component tooManyMods() {
        return red("Failed ClientID check.\n"
                + "You have more mods or resource packs than ClientID can check.\n\n"
                + "Remove some of them to join. " + CONTACT);
    }

    public static Component timedOut() {
        return red("Failed ClientID check.\n"
                + "Your game did not answer the ClientID check in time.\n\n"
                + "Try joining again. " + CONTACT);
    }

    public static Component checkError() {
        return red("Failed ClientID check because of a server error.\n\n" + CONTACT);
    }

    public static Component configError() {
        return red("This server's ClientID settings have an error, so nobody can join right now.\n\n"
                + "Please tell the server owner.");
    }

    /**
     * Appends a title, a blank line and one item per line. Sections after the first get a blank line
     * before them. Empty sections are skipped.
     *
     * @return whether the next section is still the first one
     */
    private static boolean section(StringBuilder message, boolean first, String title, List<String> items) {
        if (items.isEmpty()) return first;
        if (!first) message.append('\n');
        message.append(title).append("\n\n");
        items.forEach(item -> message.append(item).append('\n'));
        return false;
    }

    private static String downloadLine(Settings settings) {
        return settings.downloadLink().isEmpty() ? "" : "\n\nDownload: " + settings.downloadLink();
    }

    private static Component red(String message) {
        return Component.text(message, NamedTextColor.RED);
    }
}
