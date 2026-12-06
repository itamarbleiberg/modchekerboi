package com.novinitygames.clientid.utils;

import com.mojang.authlib.GameProfile;
import com.novinitygames.clientid.ClientID;
import com.novinitygames.clientid.client.records.CheckResponseC2SPayload;
import com.novinitygames.clientid.config.ConfigManager;
import com.novinitygames.clientid.report.ClientDetails;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CheckUtils {
    /**
     * Checks a client's answer against the config.
     *
     * @param details the decoded mod and pack lists, or null if they could not be read
     * @return the kick message, or null if the player may join
     */
    public static Text evaluate(GameProfile profile, CheckResponseC2SPayload answer, ClientDetails details) {
        if (!ClientID.VERSION.equals(answer.version())) {
            ClientID.LOGGER.warn("{} has ClientID {} but this server requires exactly {}", profile.name(), answer.version(), ClientID.VERSION);
            return KickMessages.wrongVersion(answer.version());
        }

        if (ConfigManager.CONFIG.requireIdenticalJar && ClientID.JAR_SHA256 != null
                && !ClientID.JAR_SHA256.equalsIgnoreCase(answer.jarHash())) {
            ClientID.LOGGER.warn("{}'s ClientID JAR does not match the server's (client SHA-256: {})", profile.name(),
                    answer.jarHash().isEmpty() ? "unavailable" : answer.jarHash());
            return KickMessages.modifiedJar();
        }
        if (details == null) {
            ClientID.LOGGER.warn("{} sent an invalid ClientID report", profile.name());
            return KickMessages.modifiedJar();
        }
        if (details.listsTruncated()) {
            ClientID.LOGGER.warn("{} has more mods or resource packs than ClientID can check", profile.name());
            return KickMessages.tooManyMods();
        }

        boolean log = ConfigManager.CONFIG.logModsOnJoin;
        if (log) ClientID.LOGGER.info("{}'s Mods:", profile.name());
        List<String> bannedMods = findBanned(details.mods(), log);
        if (log) ClientID.LOGGER.info("{}'s Enabled Packs:", profile.name());
        List<String> bannedPacks = findBanned(details.packs(), log);

        if (!bannedMods.isEmpty() || !bannedPacks.isEmpty()) {
            return KickMessages.bannedContent(bannedMods, bannedPacks);
        }
        return null;
    }

    /**
     * Applies the whitelist, blacklist and keywordBans from the config to mod IDs or resource pack names.
     * Matching is case-insensitive and keywords match anywhere in the name.
     */
    public static List<String> findBanned(List<String> names, boolean log) {
        List<String> keywordBans = lowercase(ConfigManager.CONFIG.keywordBans);
        List<String> blacklist = lowercase(ConfigManager.CONFIG.blacklist);
        List<String> whitelist = lowercase(ConfigManager.CONFIG.whitelist);

        List<String> banned = new ArrayList<>();
        for (String name : names) {
            String lowercase = name.toLowerCase(Locale.ROOT);
            boolean illicit = false;
            if (!whitelist.contains(lowercase)) {
                if (blacklist.contains(lowercase)) {
                    illicit = true;
                } else {
                    for (String keyword : keywordBans) {
                        // An empty keyword would match every name and lock everyone out.
                        if (!keyword.isEmpty() && lowercase.contains(keyword)) {
                            illicit = true;
                            break;
                        }
                    }
                }
            }
            if (illicit) {
                banned.add(name);
                if (log) ClientID.LOGGER.error("- " + name);
            } else if (log) {
                ClientID.LOGGER.info("- " + name);
            }
        }
        return banned;
    }

    // Locale.ROOT: with the default locale on a Turkish-language server, "I" lowercases to a
    // dotless "ı", so a name like "KillAura" would not match the keyword "killaura".
    private static List<String> lowercase(List<String> values) {
        List<String> result = new ArrayList<>();
        for (String value : values) {
            if (value != null) result.add(value.trim().toLowerCase(Locale.ROOT));
        }
        return result;
    }
}
