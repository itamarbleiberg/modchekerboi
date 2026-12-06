package com.novinitygames.clientid;

import com.mojang.authlib.GameProfile;
import com.novinitygames.clientid.client.records.*;
import com.novinitygames.clientid.commands.ModCommandManager;
import com.novinitygames.clientid.config.ConfigManager;
import com.novinitygames.clientid.listener.ConnectionListeners;
import com.novinitygames.clientid.listener.PacketListeners;
import com.novinitygames.clientid.utils.JarHasher;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ClientID implements ModInitializer {
    public static final String MOD_ID = "clientid";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /** Version of this build. The server only accepts clients that report exactly this version. */
    public static final String VERSION = FabricLoader.getInstance().getModContainer(MOD_ID)
            .map(container -> container.getMetadata().getVersion().getFriendlyString())
            .orElse("unknown");

    /**
     * SHA-256 of the JAR this build was loaded from, or null when not running from a single JAR.
     * The server compares the client's value with its own, so players must use the same file as the server.
     */
    public static final String JAR_SHA256 = JarHasher.hashModJar(MOD_ID);

    /** What each checked player's client reported, keyed by UUID. Used by /clientid viewmods and viewpacks. */
    public static final Map<UUID, ClientData> clientData = new ConcurrentHashMap<>();

    public record ClientData(String version, List<String> mods, List<String> packs) {
        public ClientData withPacks(List<String> newPacks) {
            return new ClientData(version, mods, newPacks);
        }
    }

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.configurationS2C().register(CheckRequestS2CPayload.ID, CheckRequestS2CPayload.CODEC);
        PayloadTypeRegistry.configurationC2S().register(CheckResponseC2SPayload.ID, CheckResponseC2SPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(PackListC2SPayload.ID, PackListC2SPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(ChartsS2CPayload.ID, ChartsS2CPayload.CODEC);

        if (FabricLoader.getInstance().getEnvironmentType() != EnvType.SERVER) return;

        ConfigManager.load();
        new ModCommandManager().Init();
        ConnectionListeners.Register();
        PacketListeners.Register();

        LOGGER.info("ClientID {}: players must have exactly this version to join", VERSION);
        if (JAR_SHA256 == null) {
            LOGGER.warn("Could not read this server's ClientID JAR, so the requireIdenticalJar check is off");
        } else {
            LOGGER.info("ClientID JAR SHA-256: {}", JAR_SHA256);
        }
    }

    /**
     * Whether the player skips all ClientID checks. Entries in playerBypass can be player names
     * (case-insensitive) or UUIDs. Prefer UUIDs: names can change hands, and on offline-mode
     * servers anyone can join with any name.
     */
    public static boolean isPlayerBypassed(GameProfile profile) {
        boolean listed = false;
        for (String entry : ConfigManager.CONFIG.playerBypass) {
            if (entry == null || entry.isBlank()) continue;
            String value = entry.trim();
            UUID uuid = parseUuid(value);
            if (uuid != null ? uuid.equals(profile.id()) : value.equalsIgnoreCase(profile.name())) {
                listed = true;
                break;
            }
        }
        return listed != ConfigManager.CONFIG.reversePlayerBypass;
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
