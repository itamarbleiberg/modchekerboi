package com.novinitygames.clientid.client;

import com.novinitygames.clientid.client.records.ChartsS2CPayload;
import com.novinitygames.clientid.client.records.CheckRequestS2CPayload;
import com.novinitygames.clientid.client.util.ClientReport;
import com.novinitygames.clientid.client.util.ModFiles;
import com.novinitygames.clientid.client.watcher.ResourcePackWatcher;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class ClientIDClient implements ClientModInitializer {
    ResourcePackWatcher watcher;

    public static Boolean isConnectedToServer = false;
    public static Boolean pieChartDisabled = false;

    @Override
    public void onInitializeClient() {
        watcher = new ResourcePackWatcher();
        // Hash the mod files in the background now, so the join report is ready without a delay.
        ModFiles.start();

        // Fabric servers ask while the player is still on the loading screen, before the world is sent.
        // (Paper servers ask with a cookie request instead, see CookieRequestMixin.)
        // Configuration handlers run on a network thread, so the game state is read on the client thread.
        ClientConfigurationNetworking.registerGlobalReceiver(CheckRequestS2CPayload.ID, (payload, context) ->
                context.client().execute(() -> context.responseSender().sendPacket(ClientReport.create())));

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> isConnectedToServer = true);

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            isConnectedToServer = false;
            pieChartDisabled = false;
        });

        ClientPlayNetworking.registerGlobalReceiver(ChartsS2CPayload.ID, (payload, ctx) -> {
            pieChartDisabled = payload.val();
        });
    }
}
