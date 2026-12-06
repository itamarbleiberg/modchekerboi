package com.novinitygames.clientid.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.novinitygames.clientid.ClientID;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class ConfigManager {
    public static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("clientid.json");

    // volatile: the join check reads this on network threads while /clientid reload replaces it.
    public static volatile ModConfig CONFIG;

    /**
     * Loads the config at server start. A broken config stops the server instead of silently
     * running with different rules than the owner wrote.
     */
    public static void load() {
        try {
            CONFIG = read();
        } catch (IOException | JsonParseException e) {
            throw new IllegalStateException("config/clientid.json could not be read: " + e.getMessage(), e);
        }
        // Rewrites the file so options added in newer versions show up in it.
        save();
    }

    /** Reloads the config. On failure the previous config stays active and false is returned. */
    public static boolean reload() {
        try {
            CONFIG = read();
        } catch (IOException | JsonParseException e) {
            ClientID.LOGGER.error("Failed to reload config/clientid.json, keeping the previous config", e);
            return false;
        }
        save();
        return true;
    }

    private static ModConfig read() throws IOException {
        if (!Files.exists(CONFIG_PATH)) return new ModConfig();
        ModConfig config = GSON.fromJson(Files.readString(CONFIG_PATH), ModConfig.class);
        if (config == null) throw new JsonParseException("the file is empty");
        config.fillMissing();
        return config;
    }

    public static void save() {
        try {
            Files.writeString(CONFIG_PATH, GSON.toJson(CONFIG));
        } catch (IOException e) {
            ClientID.LOGGER.error("Failed to save config!", e);
        }
    }
}
