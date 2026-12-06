package com.novinitygames.clientid.listener;

import com.mojang.authlib.GameProfile;
import com.novinitygames.clientid.ClientID;
import com.novinitygames.clientid.client.records.ChartsS2CPayload;
import com.novinitygames.clientid.client.records.CheckRequestS2CPayload;
import com.novinitygames.clientid.config.ConfigManager;
import com.novinitygames.clientid.utils.KickMessages;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.fabricmc.fabric.api.networking.v1.S2CPlayChannelEvents;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

@Environment(EnvType.SERVER)
public class ConnectionListeners {
    public static void Register() {
        // Fabric has already exchanged channel lists with the client at this point, so canSend tells
        // us whether the client has ClientID installed.
        ServerConfigurationConnectionEvents.CONFIGURE.register((handler, server) -> {
            GameProfile profile = handler.getDebugProfile();
            boolean bypassed = ClientID.isPlayerBypassed(profile);
            boolean hasMod = ServerConfigurationNetworking.canSend(handler, CheckRequestS2CPayload.ID);

            if (hasMod) {
                handler.addTask(ClientCheckTask.check(handler, profile, !bypassed));
            } else if (!bypassed && ConfigManager.CONFIG.requireMod) {
                ClientID.LOGGER.info("{} tried to join without ClientID", profile.name());
                // This event can run on a network thread. The task kicks from the server thread instead.
                handler.addTask(ClientCheckTask.reject(handler, profile, KickMessages.missingMod()));
            }
        });

        ServerConfigurationConnectionEvents.DISCONNECT.register((handler, server) -> ClientCheckTask.forget(handler));

        // The pie chart setting goes to everyone whose client can receive it, as soon as they join.
        // The old code only sent it from the acceptance loop, so it never reached players when
        // requireMod was false, and arrived late otherwise.
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (ServerPlayNetworking.canSend(handler, ChartsS2CPayload.ID)) sendChartsSetting(sender);
        });
        // Covers clients that announce their channels after joining. Fabric also fires this while the
        // connection is still being set up, before the player is in the player list; JOIN covers
        // that case, so it is skipped here.
        S2CPlayChannelEvents.REGISTER.register((handler, sender, server, channels) -> {
            boolean joined = server.getPlayerManager().getPlayer(handler.getPlayer().getUuid()) == handler.getPlayer();
            if (joined && channels.contains(ChartsS2CPayload.CHARTS_PAYLOAD_ID)) {
                sendChartsSetting(sender);
            }
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> ClientID.clientData.remove(handler.getPlayer().getUuid()));
    }

    private static void sendChartsSetting(PacketSender sender) {
        sender.sendPacket(new ChartsS2CPayload(ConfigManager.CONFIG.disablePieChart));
    }
}
