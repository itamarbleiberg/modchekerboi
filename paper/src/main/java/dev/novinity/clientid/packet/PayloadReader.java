package dev.novinity.clientid.packet;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/**
 * Reads data in Minecraft's network format (VarInt-prefixed UTF-8 strings, byte arrays and lists),
 * the way the ClientID mod writes it. Anything that doesn't match exactly is rejected.
 */
public final class PayloadReader {
    private final ByteBuffer buffer;

    public PayloadReader(byte[] data) {
        this.buffer = ByteBuffer.wrap(data);
    }

    public int readVarInt() throws MalformedPayloadException {
        int result = 0;
        for (int i = 0; i < 5; i++) {
            if (!buffer.hasRemaining()) throw new MalformedPayloadException("data ended inside a number");
            byte b = buffer.get();
            result |= (b & 0x7F) << (7 * i);
            if ((b & 0x80) == 0) return result;
        }
        throw new MalformedPayloadException("number is too long");
    }

    public String readString(int maxChars) throws MalformedPayloadException {
        int byteLength = readVarInt();
        if (byteLength < 0 || byteLength > maxChars * 3) throw new MalformedPayloadException("text is too long");
        if (byteLength > buffer.remaining()) throw new MalformedPayloadException("data ended inside a text");
        ByteBuffer slice = buffer.slice(buffer.position(), byteLength);
        buffer.position(buffer.position() + byteLength);
        String value;
        try {
            value = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(slice)
                    .toString();
        } catch (CharacterCodingException e) {
            throw new MalformedPayloadException("text is not valid UTF-8");
        }
        if (value.length() > maxChars) throw new MalformedPayloadException("text is too long");
        return value;
    }

    public List<String> readStringList(int maxItems, int maxChars) throws MalformedPayloadException {
        int count = readCount(maxItems);
        List<String> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            list.add(readString(maxChars));
        }
        return List.copyOf(list);
    }

    public int readCount(int maxItems) throws MalformedPayloadException {
        int count = readVarInt();
        if (count < 0 || count > maxItems) throw new MalformedPayloadException("list is too long");
        return count;
    }

    public byte[] readByteArray(int maxLength) throws MalformedPayloadException {
        int length = readVarInt();
        if (length < 0 || length > maxLength || length > buffer.remaining()) throw new MalformedPayloadException("bad byte array");
        byte[] out = new byte[length];
        buffer.get(out);
        return out;
    }

    public boolean readBoolean() throws MalformedPayloadException {
        if (!buffer.hasRemaining()) throw new MalformedPayloadException("data ended inside a flag");
        byte b = buffer.get();
        if (b != 0 && b != 1) throw new MalformedPayloadException("bad flag");
        return b == 1;
    }

    public byte[] readRest() {
        byte[] out = new byte[buffer.remaining()];
        buffer.get(out);
        return out;
    }

    public void expectEnd() throws MalformedPayloadException {
        if (buffer.hasRemaining()) throw new MalformedPayloadException("unexpected extra data");
    }

    /** Inflates zlib data, refusing to produce more than maxSize bytes (so a tiny "zip bomb" can't use lots of memory). */
    public static byte[] inflate(byte[] compressed, int maxSize) throws MalformedPayloadException {
        Inflater inflater = new Inflater();
        try {
            inflater.setInput(compressed);
            ByteArrayOutputStream out = new ByteArrayOutputStream(Math.min(maxSize, compressed.length * 3 + 64));
            byte[] chunk = new byte[8192];
            while (!inflater.finished()) {
                int n = inflater.inflate(chunk);
                if (n == 0 && (inflater.needsInput() || inflater.needsDictionary())) {
                    throw new MalformedPayloadException("compressed data ended early");
                }
                out.write(chunk, 0, n);
                if (out.size() > maxSize) throw new MalformedPayloadException("data is too large");
            }
            if (inflater.getRemaining() > 0) throw new MalformedPayloadException("unexpected extra data");
            return out.toByteArray();
        } catch (DataFormatException e) {
            throw new MalformedPayloadException("bad compressed data");
        } finally {
            inflater.end();
        }
    }

    public static final class MalformedPayloadException extends Exception {
        public MalformedPayloadException(String message) {
            super(message);
        }
    }
}
