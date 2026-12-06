package com.novinitygames.clientid.client.records;

import com.novinitygames.clientid.ClientID;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.List;

/**
 * The client's answer to {@link CheckRequestS2CPayload}: its ClientID version, the SHA-256 of its
 * ClientID JAR, its mod IDs and its enabled resource packs.
 */
public record CheckResponseC2SPayload(String version, String jarHash, List<String> mods, List<String> packs) implements CustomPayload {
    public static final int MAX_NAME_LENGTH = 256;
    public static final int MAX_MODS = 2048;
    public static final int MAX_PACKS = 512;

    public static final Id<CheckResponseC2SPayload> ID = new Id<>(Identifier.of(ClientID.MOD_ID, "check_response"));
    public static final PacketCodec<ByteBuf, CheckResponseC2SPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.string(128), CheckResponseC2SPayload::version,
            PacketCodecs.string(128), CheckResponseC2SPayload::jarHash,
            PacketCodecs.string(MAX_NAME_LENGTH).collect(PacketCodecs.toList(MAX_MODS)), CheckResponseC2SPayload::mods,
            PacketCodecs.string(MAX_NAME_LENGTH).collect(PacketCodecs.toList(MAX_PACKS)), CheckResponseC2SPayload::packs,
            CheckResponseC2SPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
