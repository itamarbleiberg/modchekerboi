package dev.novinity.clientid.utils;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Asks Modrinth which mod files it publishes, by SHA-1 of the exact file. Lunar Client's Fabric mods
 * are downloaded from Modrinth too, so they are found the same way. Answers are cached so a player
 * rejoining doesn't cause new requests.
 */
public final class ModrinthLookup {
    private static final URI ENDPOINT = URI.create(System.getProperty("clientid.modrinthUrl", "https://api.modrinth.com/v2/version_files"));
    private static final long KNOWN_TTL = TimeUnit.HOURS.toNanos(24);
    // Shorter, so a mod that gets published on Modrinth later stops being flagged.
    private static final long UNKNOWN_TTL = TimeUnit.HOURS.toNanos(1);
    private static final int BATCH = 500;

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final String userAgent;
    private final Map<String, Entry> cache = new ConcurrentHashMap<>();

    private record Entry(boolean known, long expires) {
    }

    public ModrinthLookup(String pluginVersion) {
        // Modrinth asks API users to send a User-Agent that identifies the project.
        this.userAgent = "itamarbleiberg/modchekerboi/" + pluginVersion + " (ClientID Paper plugin)";
    }

    /**
     * @param sha1s lowercase hex SHA-1 hashes
     * @return the hashes Modrinth publishes a file for
     * @throws IOException if Modrinth couldn't be reached or gave an error
     */
    public Set<String> findPublished(Collection<String> sha1s) throws IOException, InterruptedException {
        Set<String> published = new HashSet<>();
        List<String> toAsk = new ArrayList<>();
        long now = System.nanoTime();
        for (String sha1 : new HashSet<>(sha1s)) {
            Entry entry = cache.get(sha1);
            if (entry != null && entry.expires - now > 0) {
                if (entry.known) published.add(sha1);
            } else {
                toAsk.add(sha1);
            }
        }

        for (int i = 0; i < toAsk.size(); i += BATCH) {
            List<String> batch = toAsk.subList(i, Math.min(toAsk.size(), i + BATCH));
            JsonArray hashes = new JsonArray();
            batch.forEach(hashes::add);
            JsonObject body = new JsonObject();
            body.add("hashes", hashes);
            body.addProperty("algorithm", "sha1");

            HttpRequest request = HttpRequest.newBuilder(ENDPOINT)
                    .timeout(Duration.ofSeconds(5))
                    .header("User-Agent", userAgent)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) throw new IOException("Modrinth answered HTTP " + response.statusCode());

            JsonElement parsed;
            try {
                parsed = JsonParser.parseString(response.body());
            } catch (RuntimeException e) {
                throw new IOException("Modrinth sent an unreadable answer");
            }
            if (!parsed.isJsonObject()) throw new IOException("Modrinth sent an unexpected answer");
            JsonObject result = parsed.getAsJsonObject();

            long stamp = System.nanoTime();
            for (String sha1 : batch) {
                boolean known = result.has(sha1);
                cache.put(sha1, new Entry(known, stamp + (known ? KNOWN_TTL : UNKNOWN_TTL)));
                if (known) published.add(sha1);
            }
        }
        return published;
    }
}
