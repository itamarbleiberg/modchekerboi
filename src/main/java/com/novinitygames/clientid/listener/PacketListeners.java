package com.novinitygames.clientid.listener;

import com.novinitygames.clientid.ClientID;
import com.novinitygames.clientid.client.records.CheckResponseC2SPayload;
import com.novinitygames.clientid.client.records.PackListC2SPayload;
import com.novinitygames.clientid.config.ConfigManager;
import com.novinitygames.clientid.utils.CheckUtils;
import com.novinitygames.clientid.utils.KickMessages;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.List;

@Environment(EnvType.SERVER)
public class PacketListeners {
    public static void Register() {
        // Runs on a network thread. ClientCheckTask picks the answer up on the server thread.
        ServerConfigurationNetworking.registerGlobalReceiver(CheckResponseC2SPayload.ID,
                (payload, context) -> ClientCheckTask.receive(context.networkHandler(), payload));

        // Sent by the client when its enabled resource packs change while playing.
        ServerPlayNetworking.registerGlobalReceiver(PackListC2SPayload.ID, (payload, ctx) -> {
            ServerPlayerEntity player = ctx.player();
            ClientID.clientData.computeIfPresent(player.getUuid(), (uuid, data) -> data.withPacks(payload.packs()));

            if (ClientID.isPlayerBypassed(player.getGameProfile())) return;

            boolean log = ConfigManager.CONFIG.logModsOnJoin;
            if (log) ClientID.LOGGER.info("{}'s Enabled Packs:", player.getName().getString());
            List<String> bannedPacks = CheckUtils.findBanned(payload.packs(), log);
            if (!bannedPacks.isEmpty()) {
                player.networkHandler.disconnect(KickMessages.bannedContent(List.of(), bannedPacks));
            }
        });
    }
}
