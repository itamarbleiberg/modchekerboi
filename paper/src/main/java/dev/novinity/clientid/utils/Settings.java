package dev.novinity.clientid.utils;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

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
        List<String> playerBypass,
        boolean reversePlayerBypass,
        boolean disablePieChart,
        boolean logModsOnJoin
) {
    public static Settings from(YamlConfiguration yaml) throws InvalidConfigurationException {
        return new Settings(
                bool(yaml, "requireMod"),
                bool(yaml, "requireIdenticalJar"),
                string(yaml, "downloadLink"),
                matchList(yaml, "keywordBans"),
                matchList(yaml, "blacklist"),
                matchList(yaml, "whitelist"),
                plainList(yaml, "playerBypass"),
                bool(yaml, "reversePlayerBypass"),
                bool(yaml, "disablePieChart"),
                bool(yaml, "logModsOnJoin")
        );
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
