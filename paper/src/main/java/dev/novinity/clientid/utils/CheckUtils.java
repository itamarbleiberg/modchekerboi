package dev.novinity.clientid.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.logging.Logger;

public final class CheckUtils {
    private CheckUtils() {
    }

    /**
     * Applies the whitelist, blacklist and keywordBans to mod IDs or resource pack names.
     * Matching ignores capitalisation, and keywords match anywhere in the name.
     */
    public static List<String> findBanned(List<String> names, Settings settings, Logger logger, boolean log) {
        List<String> banned = new ArrayList<>();
        for (String name : names) {
            String lowercase = name.toLowerCase(Locale.ROOT);
            boolean illicit = false;
            if (!settings.whitelist().contains(lowercase)) {
                if (settings.blacklist().contains(lowercase)) {
                    illicit = true;
                } else {
                    for (String keyword : settings.keywordBans()) {
                        if (lowercase.contains(keyword)) {
                            illicit = true;
                            break;
                        }
                    }
                }
            }
            if (illicit) {
                banned.add(name);
                if (log) logger.severe("- " + name);
            } else if (log) {
                logger.info("- " + name);
            }
        }
        return banned;
    }

    /**
     * Whether the player skips all checks. Entries in playerBypass can be player names
     * (any capitalisation) or UUIDs.
     */
    public static boolean isBypassed(String name, UUID uuid, Settings settings) {
        boolean listed = false;
        for (String entry : settings.playerBypass()) {
            UUID entryUuid = parseUuid(entry);
            if (entryUuid != null ? entryUuid.equals(uuid) : entry.equalsIgnoreCase(name)) {
                listed = true;
                break;
            }
        }
        return listed != settings.reversePlayerBypass();
    }

    private static UUID parseUuid(String value) {
        if (value.length() != 36) return null;
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
