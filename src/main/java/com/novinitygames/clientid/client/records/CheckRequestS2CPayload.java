package com.novinitygames.clientid.client.records;

import com.novinitygames.clientid.ClientID;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * Sent by the server during the configuration phase (the "Joining world" loading screen),
 * before any part of the world is sent. The client answers with {@link CheckResponseC2SPayload}.
 */
public record CheckRequestS2CPayload() implements CustomPayload {
    public static final Id<CheckRequestS2CPayload> ID = new Id<>(Identifier.of(ClientID.MOD_ID, "check"));
    public static final CheckRequestS2CPayload INSTANCE = new CheckRequestS2CPayload();
    public static final PacketCodec<ByteBuf, CheckRequestS2CPayload> CODEC = PacketCodec.unit(INSTANCE);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
