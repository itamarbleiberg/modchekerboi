package com.novinitygames.clientid.client.records;

import com.novinitygames.clientid.ClientID;
import com.novinitygames.clientid.report.ClientDetails;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.List;
import java.util.zip.DataFormatException;

/**
 * Sent while playing whenever the client's enabled resource packs change. The list is compressed
 * like the join report, because every mod adds its own pack and large mod lists would otherwise
 * exceed the packet size limit.
 */
public record PackListC2SPayload(byte[] compressed) implements CustomPayload {
    public static final Id<PackListC2SPayload> ID = new Id<>(Identifier.of(ClientID.MOD_ID, "packs"));
    public static final PacketCodec<PacketByteBuf, PackListC2SPayload> CODEC = PacketCodec.of(
            (payload, buf) -> buf.writeBytes(payload.compressed),
            buf -> {
                byte[] data = new byte[buf.readableBytes()];
                buf.readBytes(data);
                return new PackListC2SPayload(data);
            });

    public static PackListC2SPayload of(List<String> packs) {
        return new PackListC2SPayload(ClientDetails.encodeStringList(packs));
    }

    public List<String> packs() throws DataFormatException {
        return ClientDetails.decodeStringList(compressed);
    }

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
