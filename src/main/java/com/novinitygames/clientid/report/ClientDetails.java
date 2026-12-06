package com.novinitygames.clientid.report;

import io.netty.buffer.Unpooled;
import net.minecraft.network.PacketByteBuf;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * The part of the ClientID report that comes after the version and JAR hash: the player's mod IDs,
 * enabled resource packs and mod files. It is zlib-compressed so that large mod lists stay under
 * Minecraft's 32 KiB limit for packets sent by the client.
 *
 * <p>The Paper plugin reads the same format (dev.novinity.clientid.packet.ClientReport).
 *
 * @param filesTruncated some mod files were left out to fit. Servers flag this.
 * @param listsTruncated some mod IDs or resource packs were left out. Servers refuse the player,
 *                       because banned and required mods can't be checked.
 */
public record ClientDetails(List<String> mods, List<String> packs, List<ModFile> files, boolean filesTruncated, boolean listsTruncated) {
    public static final int FORMAT = 1;
    public static final int MAX_TEXT = 256;
    public static final int MAX_ENTRIES = 4096;
    /** Leaves room for the version, hash and packet header within the 32767-byte limit. */
    public static final int MAX_COMPRESSED = 30_000;
    private static final int MAX_INFLATED = 1 << 20;

    public ClientDetails(List<String> mods, List<String> packs, List<ModFile> files) {
        this(mods, packs, files, false, false);
    }

    /**
     * Compresses the details. If they don't fit, file display names are dropped first, then files,
     * and as a last resort mod IDs and packs (servers then refuse the player with a clear message
     * instead of the game failing to send the packet).
     */
    public byte[] encodeCompressed() {
        boolean listsCut = mods.size() > MAX_ENTRIES || packs.size() > MAX_ENTRIES;
        List<String> modList = mods.subList(0, Math.min(mods.size(), MAX_ENTRIES));
        List<String> packList = packs.subList(0, Math.min(packs.size(), MAX_ENTRIES));
        List<ModFile> fileList = files.subList(0, Math.min(files.size(), MAX_ENTRIES));
        boolean filesCut = files.size() > MAX_ENTRIES;

        byte[] compressed = compress(encode(modList, packList, fileList, filesCut, listsCut));
        if (compressed.length <= MAX_COMPRESSED) return compressed;

        List<ModFile> bare = new ArrayList<>();
        for (ModFile file : fileList) bare.add(new ModFile(file.modId(), "", "", file.fileName(), file.sha1()));
        compressed = compress(encode(modList, packList, bare, filesCut, listsCut));
        int keep = bare.size();
        while (compressed.length > MAX_COMPRESSED && keep > 0) {
            keep = keep * 3 / 4;
            compressed = compress(encode(modList, packList, bare.subList(0, keep), true, listsCut));
        }
        while (compressed.length > MAX_COMPRESSED && (modList.size() > 1 || packList.size() > 1)) {
            modList = modList.subList(0, modList.size() * 3 / 4);
            packList = packList.subList(0, packList.size() * 3 / 4);
            compressed = compress(encode(modList, packList, List.of(), true, true));
        }
        return compressed;
    }

    public static ClientDetails decodeCompressed(byte[] compressed) throws DataFormatException {
        byte[] raw = inflate(compressed);
        PacketByteBuf buf = new PacketByteBuf(Unpooled.wrappedBuffer(raw));
        try {
            if (buf.readVarInt() != FORMAT) throw new DataFormatException("unknown report format");
            List<String> mods = readStrings(buf);
            List<String> packs = readStrings(buf);
            int count = readCount(buf);
            List<ModFile> files = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                String modId = buf.readString(MAX_TEXT);
                String name = buf.readString(MAX_TEXT);
                String version = buf.readString(MAX_TEXT);
                String fileName = buf.readString(MAX_TEXT);
                byte[] sha1 = buf.readByteArray(20);
                if (sha1.length != 0 && sha1.length != 20) throw new DataFormatException("bad file hash");
                files.add(new ModFile(modId, name, version, fileName, sha1));
            }
            boolean filesTruncated = buf.readBoolean();
            boolean listsTruncated = buf.readBoolean();
            if (buf.isReadable()) throw new DataFormatException("unexpected extra data");
            return new ClientDetails(List.copyOf(mods), List.copyOf(packs), List.copyOf(files), filesTruncated, listsTruncated);
        } catch (RuntimeException e) {
            throw new DataFormatException("malformed report: " + e.getMessage());
        } finally {
            buf.release();
        }
    }

    /** Compressed list of texts, used for resource pack updates while playing. */
    public static byte[] encodeStringList(List<String> values) {
        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
        try {
            writeStrings(buf, values.subList(0, Math.min(values.size(), MAX_ENTRIES)));
            byte[] out = new byte[buf.readableBytes()];
            buf.readBytes(out);
            return compress(out);
        } finally {
            buf.release();
        }
    }

    public static List<String> decodeStringList(byte[] compressed) throws DataFormatException {
        PacketByteBuf buf = new PacketByteBuf(Unpooled.wrappedBuffer(inflate(compressed)));
        try {
            List<String> values = readStrings(buf);
            if (buf.isReadable()) throw new DataFormatException("unexpected extra data");
            return List.copyOf(values);
        } catch (RuntimeException e) {
            throw new DataFormatException("malformed list: " + e.getMessage());
        } finally {
            buf.release();
        }
    }

    private static byte[] encode(List<String> mods, List<String> packs, List<ModFile> files, boolean filesTruncated, boolean listsTruncated) {
        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer());
        try {
            buf.writeVarInt(FORMAT);
            writeStrings(buf, mods);
            writeStrings(buf, packs);
            buf.writeVarInt(files.size());
            for (ModFile file : files) {
                buf.writeString(clip(file.modId()), MAX_TEXT);
                buf.writeString(clip(file.name()), MAX_TEXT);
                buf.writeString(clip(file.version()), MAX_TEXT);
                buf.writeString(clip(file.fileName()), MAX_TEXT);
                buf.writeByteArray(file.sha1());
            }
            buf.writeBoolean(filesTruncated);
            buf.writeBoolean(listsTruncated);
            byte[] out = new byte[buf.readableBytes()];
            buf.readBytes(out);
            return out;
        } finally {
            buf.release();
        }
    }

    private static void writeStrings(PacketByteBuf buf, List<String> values) {
        buf.writeVarInt(values.size());
        for (String value : values) buf.writeString(clip(value), MAX_TEXT);
    }

    private static List<String> readStrings(PacketByteBuf buf) throws DataFormatException {
        int count = readCount(buf);
        List<String> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) list.add(buf.readString(MAX_TEXT));
        return list;
    }

    private static int readCount(PacketByteBuf buf) throws DataFormatException {
        int count = buf.readVarInt();
        if (count < 0 || count > MAX_ENTRIES) throw new DataFormatException("list is too long");
        return count;
    }

    private static String clip(String value) {
        if (value == null) return "";
        return value.length() > MAX_TEXT ? value.substring(0, MAX_TEXT) : value;
    }

    private static byte[] compress(byte[] raw) {
        Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION);
        try {
            deflater.setInput(raw);
            deflater.finish();
            ByteArrayOutputStream out = new ByteArrayOutputStream(raw.length / 2 + 64);
            byte[] chunk = new byte[8192];
            while (!deflater.finished()) {
                out.write(chunk, 0, deflater.deflate(chunk));
            }
            return out.toByteArray();
        } finally {
            deflater.end();
        }
    }

    // Stops at MAX_INFLATED, so a small "zip bomb" can't make the server use lots of memory.
    private static byte[] inflate(byte[] compressed) throws DataFormatException {
        Inflater inflater = new Inflater();
        try {
            inflater.setInput(compressed);
            ByteArrayOutputStream out = new ByteArrayOutputStream(compressed.length * 3);
            byte[] chunk = new byte[8192];
            while (!inflater.finished()) {
                int n = inflater.inflate(chunk);
                if (n == 0 && (inflater.needsInput() || inflater.needsDictionary())) {
                    throw new DataFormatException("report data ended early");
                }
                out.write(chunk, 0, n);
                if (out.size() > MAX_INFLATED) throw new DataFormatException("report is too large");
            }
            if (inflater.getRemaining() > 0) throw new DataFormatException("unexpected extra data");
            return out.toByteArray();
        } finally {
            inflater.end();
        }
    }
}
