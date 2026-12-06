package com.novinitygames.clientid.client.util;

import com.novinitygames.clientid.report.ModFile;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.fabricmc.loader.api.metadata.ModOrigin;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * The mod JARs the game loaded, with their SHA-1. Hashing every JAR takes a moment, so it starts in
 * the background when the game starts. Mods can't change while the game runs.
 */
public final class ModFiles {
    private static final Logger LOGGER = LoggerFactory.getLogger("clientid");
    private static CompletableFuture<List<ModFile>> files;

    private ModFiles() {
    }

    public static synchronized void start() {
        if (files != null) return;
        files = new CompletableFuture<>();
        Thread thread = new Thread(() -> files.complete(collect()), "ClientID mod hashing");
        thread.setDaemon(true);
        thread.start();
    }

    /** Waits for the hashing to finish if it is still running. */
    public static List<ModFile> get() {
        start();
        return files.join();
    }

    private static List<ModFile> collect() {
        List<ModFile> result = new ArrayList<>();
        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            ModMetadata meta = mod.getMetadata();
            // Nested mods are part of their parent's file. Minecraft, Java and Fabric Loader are not mod files.
            if (mod.getContainingMod().isPresent()) continue;
            if ("builtin".equals(meta.getType()) || "fabricloader".equals(meta.getId())) continue;

            Path file = null;
            ModOrigin origin = mod.getOrigin();
            if (origin.getKind() == ModOrigin.Kind.PATH && origin.getPaths().size() == 1 && Files.isRegularFile(origin.getPaths().get(0))) {
                file = origin.getPaths().get(0);
            }
            byte[] sha1 = file == null ? new byte[0] : sha1(file);
            result.add(new ModFile(meta.getId(), meta.getName(), meta.getVersion().getFriendlyString(),
                    file == null ? "" : file.getFileName().toString(), sha1));
        }
        return List.copyOf(result);
    }

    private static byte[] sha1(Path file) {
        try (InputStream in = Files.newInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer)) != -1) digest.update(buffer, 0, read);
            return digest.digest();
        } catch (Exception e) {
            LOGGER.warn("Could not hash mod file {}", file, e);
            return new byte[0];
        }
    }
}
