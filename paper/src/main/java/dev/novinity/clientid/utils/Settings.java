package dev.novinity.clientid.utils;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * A snapshot of config.yml. Read on the threads that check joining players, and replaced as a whole
 * by /clientid reload.
 */
public record Settings(
        boolean requireMod,
        boolean requireIdenticalJar,
        String downloadLink,
        List<String> keywordBans,
        List<String> blacklist,
        List<String> whitelist,
        List<String> requiredMods,
        boolean checkUnknownMods,
        boolean kickUnknownMods,
        Set<String> trustedSha1s,
        Set<String> trustedModIds,
        List<String> playerBypass,
        boolean reversePlayerBypass,
        boolean disablePieChart,
        boolean logModsOnJoin
) {
    private static final Pattern SHA1 = Pattern.compile("[0-9a-f]{40}");

    public static Settings from(YamlConfiguration yaml) throws InvalidConfigurationException {
        Set<String> trustedSha1s = new HashSet<>();
        Set<String> trustedModIds = new HashSet<>();
        for (String entry : matchList(yaml, "trustedMods")) {
            // An entry is a SHA-1 (optionally followed by a description) or a mod ID.
            String first = entry.split("\\s+", 2)[0];
            if (SHA1.matcher(first).matches()) trustedSha1s.add(first);
            else trustedModIds.add(first);
        }

        return new Settings(
                bool(yaml, "requireMod"),
                bool(yaml, "requireIdenticalJar"),
                string(yaml, "downloadLink"),
                matchList(yaml, "keywordBans"),
                matchList(yaml, "blacklist"),
                matchList(yaml, "whitelist"),
                matchList(yaml, "requiredMods"),
                bool(yaml, "checkUnknownMods"),
                unknownModAction(yaml),
                Set.copyOf(trustedSha1s),
                Set.copyOf(trustedModIds),
                plainList(yaml, "playerBypass"),
                bool(yaml, "reversePlayerBypass"),
                bool(yaml, "disablePieChart"),
                bool(yaml, "logModsOnJoin")
        );
    }

    public boolean isTrusted(String modId, String sha1) {
        return (!sha1.isEmpty() && trustedSha1s.contains(sha1)) || trustedModIds.contains(modId.toLowerCase(Locale.ROOT));
    }

    /** @return true for "kick", false for "notify" */
    private static boolean unknownModAction(YamlConfiguration yaml) throws InvalidConfigurationException {
        String value = string(yaml, "unknownModAction").toLowerCase(Locale.ROOT);
        return switch (value) {
            case "kick" -> true;
            case "notify" -> false;
            default -> throw new InvalidConfigurationException("unknownModAction must be notify or kick");
        };
    }

    // Wrong types are errors. Bukkit would otherwise quietly use false, so a typo like
    // "requireMod: yes please" would turn the check off.
    private static boolean bool(YamlConfiguration yaml, String key) throws InvalidConfigurationException {
        if (!yaml.isBoolean(key)) throw new InvalidConfigurationException(key + " must be true or false");
        return yaml.getBoolean(key);
    }

    private static String string(YamlConfiguration yaml, String key) throws InvalidConfigurationException {
        Object value = yaml.get(key);
        if (value == null) return "";
        if (!(value instanceof String text)) throw new InvalidConfigurationException(key + " must be text in quotes");
        return text.trim();
    }

    private static List<String> plainList(YamlConfiguration yaml, String key) throws InvalidConfigurationException {
        if (!yaml.isList(key)) throw new InvalidConfigurationException(key + " must be a list, for example: " + key + ": [] or one \"- item\" per line");
        List<String> result = new ArrayList<>();
        for (String value : yaml.getStringList(key)) {
            if (value != null && !value.isBlank()) result.add(value.trim());
        }
        return List.copyOf(result);
    }

    // Locale.ROOT: on a server whose system language is Turkish, "I" would otherwise lowercase to a
    // dotless "ı" and "KillAura" would not match "killaura". Empty entries are dropped because an
    // empty keyword would match every name.
    private static List<String> matchList(YamlConfiguration yaml, String key) throws InvalidConfigurationException {
        List<String> result = new ArrayList<>();
        for (String value : plainList(yaml, key)) {
            result.add(value.toLowerCase(Locale.ROOT));
        }
        return List.copyOf(result);
    }
}
