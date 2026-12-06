package dev.novinity.clientid.utils;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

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
}
