package dev.novinity.clientid.packet;

import java.util.List;

/**
 * What the ClientID mod reports about the player's game. Same format and limits as
 * CheckResponseC2SPayload and PackListC2SPayload in the mod.
 */
public record ClientReport(String version, String jarHash, List<String> mods, List<String> packs) {
    public static final int MAX_NAME_LENGTH = 256;
    public static final int MAX_MODS = 2048;
    public static final int MAX_PACKS = 512;

    public static ClientReport decode(byte[] data) throws PayloadReader.MalformedPayloadException {
        PayloadReader reader = new PayloadReader(data);
        ClientReport report = new ClientReport(
                reader.readString(128),
                reader.readString(128),
                reader.readStringList(MAX_MODS, MAX_NAME_LENGTH),
                reader.readStringList(MAX_PACKS, MAX_NAME_LENGTH)
        );
        reader.expectEnd();
        return report;
    }

    /** The resource pack list the mod sends while playing, whenever the player changes packs. */
    public static List<String> decodePackList(byte[] data) throws PayloadReader.MalformedPayloadException {
        PayloadReader reader = new PayloadReader(data);
        List<String> packs = reader.readStringList(MAX_PACKS, MAX_NAME_LENGTH);
        reader.expectEnd();
        return packs;
    }
}
