package com.novinitygames.clientid.client.records;

import com.novinitygames.clientid.ClientID;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.List;

/**
 * Sent while playing whenever the client's enabled resource packs change.
 * The packs are sent as a list: the old comma-joined string split pack names that contain a comma.
 */
public record PackListC2SPayload(List<String> packs) implements CustomPayload {
    public static final Id<PackListC2SPayload> ID = new Id<>(Identifier.of(ClientID.MOD_ID, "packs"));
    public static final PacketCodec<ByteBuf, PackListC2SPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.string(CheckResponseC2SPayload.MAX_NAME_LENGTH).collect(PacketCodecs.toList(CheckResponseC2SPayload.MAX_PACKS)),
            PackListC2SPayload::packs,
            PackListC2SPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
