package dev.novinity.clientid.utils;

import org.bukkit.Bukkit;
import org.geysermc.geyser.api.GeyserApi;

import java.util.UUID;

public final class GeyserUtils {
    private GeyserUtils() {
    }

    /** Bedrock players (joining through Geyser) can't install Java mods, so they are not checked. */
    public static boolean isBedrockPlayer(UUID uuid) {
        if (uuid == null || Bukkit.getPluginManager().getPlugin("Geyser-Spigot") == null) return false;
        try {
            return GeyserApi.api().connectionByUuid(uuid) != null;
        } catch (Throwable t) {
            // If Geyser can't answer, treat the player as a Java player and check them.
            return false;
        }
    }
}
