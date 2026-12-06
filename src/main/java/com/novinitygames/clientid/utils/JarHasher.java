package com.novinitygames.clientid.utils;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModOrigin;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

public final class JarHasher {
    private static final Logger LOGGER = LoggerFactory.getLogger("clientid");

    private JarHasher() {
    }

    /**
     * Returns the lowercase hex SHA-256 of the JAR file the given mod was loaded from, or null when it
     * was not loaded from a single JAR (for example in a development environment or as a nested JAR).
     * Any change to any file inside the JAR changes this value.
     */
    public static String hashModJar(String modId) {
        try {
            Optional<ModContainer> container = FabricLoader.getInstance().getModContainer(modId);
            if (container.isEmpty()) return null;

            ModOrigin origin = container.get().getOrigin();
            if (origin.getKind() != ModOrigin.Kind.PATH) return null;

            List<Path> paths = origin.getPaths();
            if (paths.size() != 1 || !Files.isRegularFile(paths.get(0))) return null;

            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream in = Files.newInputStream(paths.get(0))) {
                byte[] buffer = new byte[64 * 1024];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    digest.update(buffer, 0, read);
                }
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (Exception e) {
            LOGGER.warn("Could not compute the SHA-256 of the {} JAR", modId, e);
            return null;
        }
    }
}
