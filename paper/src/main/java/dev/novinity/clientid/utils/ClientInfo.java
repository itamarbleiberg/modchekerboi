package dev.novinity.clientid.utils;

import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Properties;

/**
 * The ClientID mod build this plugin accepts. Written into the plugin at build time from the mod JAR,
 * so the plugin and the mod always come as a matching pair.
 */
public record ClientInfo(String version, String sha256, String sha1, String fileName) {
    public static ClientInfo load(JavaPlugin plugin) {
        try (InputStream in = plugin.getResource("clientid-client.properties")) {
            if (in == null) throw new IllegalStateException("clientid-client.properties is missing from the plugin JAR");
            Properties properties = new Properties();
            properties.load(in);
            String version = properties.getProperty("version", "");
            String sha256 = properties.getProperty("sha256", "");
            String sha1 = properties.getProperty("sha1", "");
            if (version.isEmpty() || sha256.length() != 64 || sha1.length() != 40) {
                throw new IllegalStateException("clientid-client.properties is incomplete");
            }
            return new ClientInfo(version, sha256, sha1, properties.getProperty("file", ""));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
