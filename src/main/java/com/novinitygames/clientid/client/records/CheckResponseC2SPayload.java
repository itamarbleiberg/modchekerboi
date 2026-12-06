package com.novinitygames.clientid.client.records;

import com.novinitygames.clientid.ClientID;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * The client's answer to the ClientID check: its ClientID version, the SHA-256 of its ClientID JAR,
 * and the compressed {@link com.novinitygames.clientid.report.ClientDetails}.
 *
 * <p>Version and hash come first and uncompressed in every ClientID build, so a server can always
 * read them and tell players with another version which version it needs.
 */
public record CheckResponseC2SPayload(String version, String jarHash, byte[] details) implements CustomPayload {
    public static final Id<CheckResponseC2SPayload> ID = new Id<>(Identifier.of(ClientID.MOD_ID, "check_response"));
    public static final PacketCodec<PacketByteBuf, CheckResponseC2SPayload> CODEC =
            PacketCodec.of(CheckResponseC2SPayload::write, CheckResponseC2SPayload::read);

    private void write(PacketByteBuf buf) {
        buf.writeString(version, 128);
        buf.writeString(jarHash, 128);
        buf.writeBytes(details);
    }

    private static CheckResponseC2SPayload read(PacketByteBuf buf) {
        String version = buf.readString(128);
        String jarHash = buf.readString(128);
        byte[] details = new byte[buf.readableBytes()];
        buf.readBytes(details);
        return new CheckResponseC2SPayload(version, jarHash, details);
    }

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
