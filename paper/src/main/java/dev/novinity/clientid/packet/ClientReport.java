package dev.novinity.clientid.packet;

import dev.novinity.clientid.packet.PayloadReader.MalformedPayloadException;

import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/**
 * What the ClientID mod reports when it is asked. The version and the SHA-256 of the mod's own JAR
 * come first and uncompressed in every ClientID build, so even other versions can be told which
 * version to get. The rest (mods, packs and mod files) is compressed; see ClientDetails in the mod.
 */
public record ClientReport(String version, String jarHash, byte[] compressedDetails) {
    public static final int MAX_TEXT = 256;
    public static final int MAX_ENTRIES = 4096;
    private static final int DETAILS_FORMAT = 1;
    private static final int MAX_INFLATED = 1 << 20;

    public static ClientReport decode(byte[] data) throws MalformedPayloadException {
        PayloadReader reader = new PayloadReader(data);
        return new ClientReport(reader.readString(128), reader.readString(128), reader.readRest());
    }

    /** One mod JAR the player's game loaded. sha1 is empty when the mod wasn't loaded from a single file. */
    public record ModFile(String modId, String name, String version, String fileName, String sha1) {
    }

    /**
     * @param mods every loaded mod ID, including mods nested in other mods
     * @param filesTruncated the game had more mod files than fit in the report
     * @param listsTruncated the game had more mod IDs or resource packs than fit in the report
     */
    public record Details(List<String> mods, List<String> packs, List<ModFile> files, boolean filesTruncated, boolean listsTruncated) {
    }

    public Details details() throws MalformedPayloadException {
        PayloadReader reader = new PayloadReader(PayloadReader.inflate(compressedDetails, MAX_INFLATED));
        if (reader.readVarInt() != DETAILS_FORMAT) throw new MalformedPayloadException("unknown report format");
        List<String> mods = reader.readStringList(MAX_ENTRIES, MAX_TEXT);
        List<String> packs = reader.readStringList(MAX_ENTRIES, MAX_TEXT);
        int count = reader.readCount(MAX_ENTRIES);
        List<ModFile> files = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            String modId = reader.readString(MAX_TEXT);
            String name = reader.readString(MAX_TEXT);
            String version = reader.readString(MAX_TEXT);
            String fileName = reader.readString(MAX_TEXT);
            byte[] sha1 = reader.readByteArray(20);
            if (sha1.length != 0 && sha1.length != 20) throw new MalformedPayloadException("bad file hash");
            files.add(new ModFile(modId, name, version, fileName, HexFormat.of().formatHex(sha1)));
        }
        boolean filesTruncated = reader.readBoolean();
        boolean listsTruncated = reader.readBoolean();
        reader.expectEnd();
        return new Details(mods, packs, List.copyOf(files), filesTruncated, listsTruncated);
    }

    /** The resource pack list the mod sends while playing, whenever the player changes packs. */
    public static List<String> decodePackList(byte[] compressed) throws MalformedPayloadException {
        PayloadReader reader = new PayloadReader(PayloadReader.inflate(compressed, MAX_INFLATED));
        List<String> packs = reader.readStringList(MAX_ENTRIES, MAX_TEXT);
        reader.expectEnd();
        return packs;
    }
}
