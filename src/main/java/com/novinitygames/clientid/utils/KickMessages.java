package com.novinitygames.clientid.utils;

import com.novinitygames.clientid.ClientID;
import com.novinitygames.clientid.config.ConfigManager;
import net.minecraft.text.Text;

import java.util.List;

public final class KickMessages {
    private static final int RED = 0xFF5555;
    private static final String CONTACT = "If this is believed to be an error, please contact the server owner.";

    private KickMessages() {
    }

    public static Text missingMod() {
        return red("You need the ClientID mod to join this server.\n\n"
                + "Download ClientID version " + ClientID.VERSION + " and put it in your mods folder."
                + downloadLine());
    }

    public static Text wrongVersion(String clientVersion) {
        return red("Wrong ClientID version.\n\n"
                + "This server requires exactly ClientID " + ClientID.VERSION + ".\n"
                + "You have ClientID " + clientVersion + ".\n\n"
                + "Replace it with version " + ClientID.VERSION + "."
                + downloadLine());
    }

    public static Text modifiedJar() {
        return red("Your ClientID file has been modified or is not the one this server uses.\n\n"
                + "Delete it and download ClientID " + ClientID.VERSION + " again."
                + downloadLine());
    }

    public static Text bannedContent(List<String> mods, List<String> packs) {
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

    public static Text tooManyMods() {
        return red("Failed ClientID check.\n"
                + "You have more mods or resource packs than ClientID can check.\n\n"
                + "Remove some of them to join. " + CONTACT);
    }

    public static Text timedOut() {
        return red("Failed ClientID check.\n"
                + "Your game did not answer the ClientID check in time.\n\n"
                + "Try joining again. " + CONTACT);
    }

    public static Text checkError() {
        return red("Failed ClientID check because of a server error.\n\n" + CONTACT);
    }

    private static String downloadLine() {
        String link = ConfigManager.CONFIG.downloadLink;
        return link == null || link.isBlank() ? "" : "\n\nDownload: " + link.trim();
    }

    private static Text red(String message) {
        return Text.literal(message).withColor(RED);
    }
}
