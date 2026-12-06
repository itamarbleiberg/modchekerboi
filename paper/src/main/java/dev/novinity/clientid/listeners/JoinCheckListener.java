package dev.novinity.clientid.listeners;

import com.destroystokyo.paper.profile.PlayerProfile;
import dev.novinity.clientid.ClientID;
import dev.novinity.clientid.packet.ClientReport;
import dev.novinity.clientid.packet.PayloadReader;
import dev.novinity.clientid.utils.CheckUtils;
import dev.novinity.clientid.utils.ClientInfo;
import dev.novinity.clientid.utils.FlaggedMod;
import dev.novinity.clientid.utils.GeyserUtils;
import dev.novinity.clientid.utils.KickMessages;
import dev.novinity.clientid.utils.Notifications;
import dev.novinity.clientid.utils.Settings;
import io.papermc.paper.connection.PlayerConfigurationConnection;
import io.papermc.paper.connection.PlayerConnection;
import io.papermc.paper.event.connection.configuration.AsyncPlayerConnectionConfigureEvent;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Checks every joining player while they are on the "Joining world" loading screen. Paper keeps the
 * player there, before any part of the world is sent, until this handler returns. The original plugin
 * checked players after they had spawned, which gave every client, including ones without the mod,
 * about five seconds in the world before the kick.
 */
public final class JoinCheckListener implements Listener {
    private static final long ANSWER_TIMEOUT_NANOS = TimeUnit.SECONDS.toNanos(10);

    private final ClientID plugin;
    /** Checks waiting for the player's game to answer. Keyed by connection object. */
    private final Map<PlayerConnection, PendingCheck> pending = new ConcurrentHashMap<>();

    private static final class PendingCheck {
        volatile byte[] report;
    }

    public JoinCheckListener(ClientID plugin) {
        this.plugin = plugin;
    }

    /** Called on the main thread when a configuring player's game sends its report. Only the first report counts. */
    public void receiveReport(PlayerConnection connection, byte[] data) {
        PendingCheck check = pending.get(connection);
        if (check != null && check.report == null) {
            check.report = data;
        }
    }

    @EventHandler
    public void onConfigure(AsyncPlayerConnectionConfigureEvent event) {
        PlayerConfigurationConnection connection = event.getConnection();
        PlayerProfile profile = connection.getProfile();
        String name = profile.getName() == null ? "<unknown>" : profile.getName();
        UUID uuid = profile.getId();

        Settings settings = plugin.settings();
        if (settings == null) {
            plugin.getLogger().warning("Refused " + name + " because config.yml has an error");
            connection.disconnect(KickMessages.configError());
            return;
        }
        if (GeyserUtils.isBedrockPlayer(uuid)) {
            if (settings.logModsOnJoin()) plugin.getLogger().info(name + " is a Bedrock player. Ignoring.");
            return;
        }

        boolean enforce = !CheckUtils.isBypassed(name, uuid, settings);
        try {
            check(connection, name, uuid, settings, enforce);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            if (enforce) connection.disconnect(KickMessages.checkError());
        } catch (Throwable t) {
            // Never let a player in because the check itself broke.
            plugin.getLogger().log(Level.SEVERE, "ClientID check failed for " + name, t);
            if (enforce) connection.disconnect(KickMessages.checkError());
        }
    }

    private void check(PlayerConfigurationConnection connection, String name, UUID uuid, Settings settings, boolean enforce)
            throws Exception {
        PendingCheck check = new PendingCheck();
        pending.put(connection, check);
        boolean answered;
        try {
            answered = askForReport(connection);
        } finally {
            pending.remove(connection);
        }
        if (!connection.isConnected()) return;

        ClientInfo client = plugin.clientInfo();
        if (!answered) {
            if (enforce) {
                plugin.getLogger().warning(name + " did not answer the ClientID check in time");
                connection.disconnect(KickMessages.timedOut());
            }
            return;
        }

        byte[] data = check.report;
        if (data == null) {
            if (enforce && settings.requireMod()) {
                plugin.getLogger().info(name + " tried to join without ClientID");
                connection.disconnect(KickMessages.missingMod(client, settings));
            }
            return;
        }

        ClientReport report;
        ClientReport.Details details;
        try {
            report = ClientReport.decode(data);
            if (!client.version().equals(report.version())) {
                // Other versions send their details in another format, so only the version is read.
                if (enforce) {
                    plugin.getLogger().warning(name + " has ClientID " + forLog(report.version()) + " but this server requires exactly " + client.version());
                    connection.disconnect(KickMessages.wrongVersion(client, report.version(), settings));
                }
                return;
            }
            details = report.details();
        } catch (PayloadReader.MalformedPayloadException e) {
            if (enforce) {
                plugin.getLogger().warning(name + " sent an invalid ClientID report (" + e.getMessage() + ")");
                connection.disconnect(KickMessages.modifiedJar(client, settings));
            }
            return;
        }

        List<FlaggedMod> flagged = List.of();
        if (enforce) {
            Component failure = evaluate(name, report, details, client, settings);
            if (failure != null) {
                connection.disconnect(failure);
                return;
            }
            if (settings.checkUnknownMods()) {
                try {
                    flagged = findUnknownMods(details, client, settings);
                } catch (IOException e) {
                    String reason = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                    Bukkit.getScheduler().runTask(plugin, () -> Notifications.lookupFailed(plugin, name, reason));
                }
                if (!flagged.isEmpty() && settings.kickUnknownMods()) {
                    plugin.getLogger().warning(name + " was kicked for mods that are not on Modrinth:");
                    flagged.forEach(mod -> plugin.getLogger().warning("- " + mod.display() + (mod.sha1().isEmpty() ? "" : " SHA-1 " + mod.sha1())));
                    connection.disconnect(KickMessages.unknownMods(flagged));
                    return;
                }
            }
        }
        if (uuid != null) {
            // Admins are told about flagged mods when the player has joined (PlayerListeners).
            plugin.clientData.put(uuid, new ClientID.ClientData(report.version(), details.mods(), details.packs(), flagged));
        }
    }

    /**
     * Sends the cookie request that the ClientID mod answers with its report. Every 1.20.5+ client
     * answers cookie requests, so a game without the mod is noticed right away instead of after a
     * timeout. Returns false if the game didn't answer in time or disconnected.
     */
    private boolean askForReport(PlayerConfigurationConnection connection) throws Exception {
        CompletableFuture<byte[]> cookie = connection.retrieveCookie(ClientID.CHECK_REQUEST_KEY);
        long deadline = System.nanoTime() + ANSWER_TIMEOUT_NANOS;
        while (true) {
            try {
                cookie.get(250, TimeUnit.MILLISECONDS);
                break;
            } catch (TimeoutException e) {
                if (!connection.isConnected() || System.nanoTime() - deadline > 0) return false;
            }
        }

        // The mod sends its report just before the cookie answer, so the report has already reached
        // the server. But Paper hands custom payloads to plugins on the main thread, while cookie
        // answers are handled at once on the network thread. Every tick starts by handling the
        // waiting packets, so after two main-thread ticks a report that arrived first has been passed
        // to receiveReport.
        CompletableFuture<Void> fence = new CompletableFuture<>();
        Bukkit.getScheduler().runTask(plugin, () -> Bukkit.getScheduler().runTask(plugin, () -> fence.complete(null)));
        fence.get(30, TimeUnit.SECONDS);
        return true;
    }

    /** @return the kick message, or null if the player may join */
    private Component evaluate(String name, ClientReport report, ClientReport.Details details, ClientInfo client, Settings settings) {
        Logger logger = plugin.getLogger();
        if (settings.requireIdenticalJar() && !client.sha256().equalsIgnoreCase(report.jarHash())) {
            logger.warning(name + "'s ClientID JAR does not match the one this server accepts (SHA-256: "
                    + (report.jarHash().isEmpty() ? "unavailable" : forLog(report.jarHash())) + ")");
            return KickMessages.modifiedJar(client, settings);
        }
        // Banned and required mods can't be checked on a cut-down list.
        if (details.listsTruncated()) {
            logger.warning(name + " has more mods or resource packs than ClientID can check");
            return KickMessages.tooManyMods();
        }

        boolean log = settings.logModsOnJoin();
        if (log) logger.info(name + "'s Mods:");
        List<String> bannedMods = CheckUtils.findBanned(details.mods(), settings, logger, log);
        if (log) logger.info(name + "'s Enabled Packs:");
        List<String> bannedPacks = CheckUtils.findBanned(details.packs(), settings, logger, log);

        Set<String> installed = new HashSet<>();
        details.mods().forEach(mod -> installed.add(mod.toLowerCase(Locale.ROOT)));
        List<String> missing = settings.requiredMods().stream().filter(mod -> !installed.contains(mod)).toList();
        if (!missing.isEmpty()) logger.info(name + " is missing required mods: " + String.join(", ", missing));

        if (!bannedMods.isEmpty() || !bannedPacks.isEmpty() || !missing.isEmpty()) {
            return KickMessages.failedCheck(bannedMods, bannedPacks, missing);
        }
        return null;
    }

    /**
     * The player's mod files that Modrinth doesn't publish and that aren't trusted. ClientID's own file
     * isn't on Modrinth; it was already checked by its SHA-256.
     */
    private List<FlaggedMod> findUnknownMods(ClientReport.Details details, ClientInfo client, Settings settings)
            throws IOException, InterruptedException {
        List<ClientReport.ModFile> toCheck = new ArrayList<>();
        for (ClientReport.ModFile file : details.files()) {
            boolean isClientId = ClientID.NAMESPACE.equals(file.modId())
                    && (client.sha1().equalsIgnoreCase(file.sha1()) || !settings.requireIdenticalJar());
            if (!isClientId && !settings.isTrusted(file.modId(), file.sha1())) toCheck.add(file);
        }

        Set<String> hashes = new HashSet<>();
        for (ClientReport.ModFile file : toCheck) {
            if (!file.sha1().isEmpty()) hashes.add(file.sha1());
        }
        Set<String> published = hashes.isEmpty() ? Set.of() : plugin.modrinth().findPublished(hashes);

        List<FlaggedMod> flagged = new ArrayList<>();
        for (ClientReport.ModFile file : toCheck) {
            if (file.sha1().isEmpty() || !published.contains(file.sha1())) flagged.add(FlaggedMod.of(file));
        }
        // The report had to leave mod files out to fit. They couldn't be checked, so that is flagged too.
        if (details.filesTruncated()) flagged.add(FlaggedMod.truncated());
        return List.copyOf(flagged);
    }

    /** Text from the player's game, made safe to write to the console (no line breaks or control codes). */
    static String forLog(String value) {
        StringBuilder result = new StringBuilder(value.length());
        value.codePoints().forEach(c -> result.appendCodePoint(Character.isISOControl(c) ? '?' : c));
        return result.toString();
    }
}
