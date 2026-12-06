package com.novinitygames.clientid.client.util;

import com.novinitygames.clientid.ClientID;
import com.novinitygames.clientid.client.records.CheckResponseC2SPayload;
import com.novinitygames.clientid.report.ClientDetails;
import net.minecraft.util.Identifier;

public final class ClientReport {
    /**
     * Servers ask for the report in one of two ways, both during the configuration phase:
     * Fabric servers send a clientid:check payload, and Paper servers send a cookie request with
     * this key (Paper plugins can't send custom payloads before the client has announced its channels).
     */
    public static final Identifier REQUEST_KEY = Identifier.of(ClientID.MOD_ID, "check");

    private ClientReport() {
    }

    /** Must be called on the client thread, because it reads the enabled resource packs. */
    public static CheckResponseC2SPayload create() {
        ClientDetails details = new ClientDetails(ListerUtil.getMods(), ListerUtil.getEnabledPacks(), ModFiles.get());
        return new CheckResponseC2SPayload(
                ClientID.VERSION,
                ClientID.JAR_SHA256 == null ? "" : ClientID.JAR_SHA256,
                details.encodeCompressed()
        );
    }
}
