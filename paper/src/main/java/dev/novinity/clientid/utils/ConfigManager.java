package dev.novinity.clientid.utils;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ConfigManager {
    private ConfigManager() {
    }

    /**
     * Reads plugins/ClientID/config.yml, creating it on first start. Options missing from an existing
     * file are added with their default value and comment. Throws if the file can't be read or has a
     * wrong value, instead of quietly running with defaults the owner didn't choose.
     */
    public static Settings load(JavaPlugin plugin) throws IOException, InvalidConfigurationException {
        File file = new File(plugin.getDataFolder(), "config.yml");
        if (!file.exists()) {
            plugin.saveResource("config.yml", false);
        }

        YamlConfiguration defaults;
        try (InputStream in = plugin.getResource("config.yml")) {
            if (in == null) throw new IOException("config.yml is missing from the plugin JAR");
            defaults = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
        }

        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(file);

        boolean added = false;
        for (String key : defaults.getKeys(false)) {
            if (!yaml.contains(key, true)) {
                yaml.set(key, defaults.get(key));
                yaml.setComments(key, defaults.getComments(key));
                added = true;
            }
        }

        Settings settings = Settings.from(yaml);
        if (added) yaml.save(file);
        return settings;
    }

    /**
     * Adds entries to trustedMods in config.yml (keeping its comments) and returns the new settings.
     * Entries already in the list are skipped.
     */
    public static Settings addTrustedMods(JavaPlugin plugin, List<String> entries) throws IOException, InvalidConfigurationException {
        Settings current = load(plugin);
        File file = new File(plugin.getDataFolder(), "config.yml");
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(file);

        List<String> trusted = new ArrayList<>(yaml.getStringList("trustedMods"));
        for (String entry : entries) {
            String key = entry.split("\\s+", 2)[0].toLowerCase(Locale.ROOT);
            boolean present = current.trustedSha1s().contains(key) || current.trustedModIds().contains(key);
            if (!present) trusted.add(entry);
        }
        yaml.set("trustedMods", trusted);

        Settings settings = Settings.from(yaml);
        yaml.save(file);
        return settings;
    }
}
