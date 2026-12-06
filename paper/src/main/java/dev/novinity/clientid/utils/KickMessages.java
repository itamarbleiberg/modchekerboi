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

    public static Component bannedContent(List<String> mods, List<String> packs) {
        StringBuilder message = new StringBuilder("Failed ClientID check.\n");
        if (!mods.isEmpty()) {
            message.append("The following mods must be removed to play:\n\n");
            mods.forEach(mod -> message.append(mod).append('\n'));
        }
        if (!packs.isEmpty()) {
            if (!mods.isEmpty()) message.append('\n');
            message.append("The following resource packs must be disabled to play:\n\n");
            packs.forEach(pack -> message.append(pack).append('\n'));
        }
        message.append('\n').append(CONTACT);
        return red(message.toString());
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

    private static String downloadLine(Settings settings) {
        return settings.downloadLink().isEmpty() ? "" : "\n\nDownload: " + settings.downloadLink();
    }

    private static Component red(String message) {
        return Component.text(message, NamedTextColor.RED);
    }
}
