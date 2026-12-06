package com.novinitygames.clientid.listener;

import com.mojang.authlib.GameProfile;
import com.novinitygames.clientid.ClientID;
import com.novinitygames.clientid.client.records.CheckRequestS2CPayload;
import com.novinitygames.clientid.client.records.CheckResponseC2SPayload;
import com.novinitygames.clientid.report.ClientDetails;
import com.novinitygames.clientid.utils.CheckUtils;
import com.novinitygames.clientid.utils.KickMessages;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationNetworking;
import net.minecraft.network.packet.Packet;
import net.minecraft.server.network.ServerConfigurationNetworkHandler;
import net.minecraft.server.network.ServerPlayerConfigurationTask;
import net.minecraft.text.Text;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.zip.DataFormatException;

/**
 * Runs while the player is on the "Joining world" screen (configuration phase). The player cannot
 * enter the world, and no chunks are sent, until this task finishes. The old check ran after the
 * player had spawned, which gave every client, including ones without the mod, about five seconds
 * of world data before the kick.
 *
 * <p>sendPacket can be called on a network thread; hasFinished is always called on the server
 * thread, so kicks happen there.
 */
@Environment(EnvType.SERVER)
public final class ClientCheckTask implements ServerPlayerConfigurationTask {
    public static final Key KEY = new Key(ClientID.MOD_ID + ":check");
    private static final long TIMEOUT_NANOS = TimeUnit.SECONDS.toNanos(10);

    /** Tasks waiting for an answer, looked up by network threads when the answer arrives. */
    private static final Map<ServerConfigurationNetworkHandler, ClientCheckTask> WAITING = new ConcurrentHashMap<>();

    private final ServerConfigurationNetworkHandler handler;
    private final GameProfile profile;
    /** False for bypassed players: their answer is only recorded for /clientid viewmods, never enforced. */
    private final boolean enforce;
    /** Set when the player is refused before any check (no ClientID installed). */
    private final Text rejectReason;

    private volatile CheckResponseC2SPayload answer;
    private volatile long deadline;
    private boolean closed;

    private ClientCheckTask(ServerConfigurationNetworkHandler handler, GameProfile profile, boolean enforce, Text rejectReason) {
        this.handler = handler;
        this.profile = profile;
        this.enforce = enforce;
        this.rejectReason = rejectReason;
    }

    /** Asks the client for its version, JAR hash, mods and packs, then checks them. */
    public static ClientCheckTask check(ServerConfigurationNetworkHandler handler, GameProfile profile, boolean enforce) {
        return new ClientCheckTask(handler, profile, enforce, null);
    }

    /** Disconnects the player with the given reason without asking the client anything. */
    public static ClientCheckTask reject(ServerConfigurationNetworkHandler handler, GameProfile profile, Text reason) {
        return new ClientCheckTask(handler, profile, true, reason);
    }

    @Override
    public void sendPacket(Consumer<Packet<?>> sender) {
        if (rejectReason != null) return;
        deadline = System.nanoTime() + TIMEOUT_NANOS;
        WAITING.put(handler, this);
        sender.accept(ServerConfigurationNetworking.createS2CPacket(CheckRequestS2CPayload.INSTANCE));
    }

    /** Called on a network thread when a client answers. Only the first answer counts. */
    public static void receive(ServerConfigurationNetworkHandler handler, CheckResponseC2SPayload payload) {
        ClientCheckTask task = WAITING.get(handler);
        if (task != null && task.answer == null) {
            task.answer = payload;
        }
    }

    public static void forget(ServerConfigurationNetworkHandler handler) {
        WAITING.remove(handler);
    }

    /**
     * Polled by Minecraft on the server thread every network tick. This keeps running while the
     * server is paused because it is empty, unlike server tick events.
     */
    @Override
    public boolean hasFinished() {
        if (closed) return false;

        if (rejectReason != null) {
            fail(rejectReason);
            return false;
        }

        CheckResponseC2SPayload response = answer;
        if (response == null) {
            if (System.nanoTime() - deadline > 0) {
                if (!enforce) {
                    WAITING.remove(handler);
                    return true;
                }
                ClientID.LOGGER.warn("{} did not answer the ClientID check in time", profile.name());
                fail(KickMessages.timedOut());
            }
            return false;
        }
        WAITING.remove(handler);

        // Only this exact version's report format is read. Other versions are told which version to get.
        ClientDetails details = null;
        if (ClientID.VERSION.equals(response.version())) {
            try {
                details = ClientDetails.decodeCompressed(response.details());
            } catch (DataFormatException e) {
                ClientID.LOGGER.warn("Could not read {}'s ClientID report: {}", profile.name(), e.getMessage());
            }
        }

        if (enforce) {
            Text failure;
            try {
                failure = CheckUtils.evaluate(profile, response, details);
            } catch (RuntimeException e) {
                ClientID.LOGGER.error("ClientID check failed for {}", profile.name(), e);
                failure = KickMessages.checkError();
            }
            if (failure != null) {
                fail(failure);
                return false;
            }
        }

        if (details != null) {
            ClientID.clientData.put(profile.id(), new ClientID.ClientData(response.version(), details.mods(), details.packs()));
        }
        return true;
    }

    private void fail(Text reason) {
        closed = true;
        WAITING.remove(handler);
        handler.disconnect(reason);
    }

    @Override
    public Key getKey() {
        return KEY;
    }
}
