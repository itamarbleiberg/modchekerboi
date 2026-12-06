package dev.novinity.clientid.packet;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads data in Minecraft's network format (VarInt-prefixed UTF-8 strings and lists), the way the
 * ClientID mod writes it. Anything that doesn't match exactly is rejected.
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
        int count = readVarInt();
        if (count < 0 || count > maxItems) throw new MalformedPayloadException("list is too long");
        List<String> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            list.add(readString(maxChars));
        }
        return List.copyOf(list);
    }

    public void expectEnd() throws MalformedPayloadException {
        if (buffer.hasRemaining()) throw new MalformedPayloadException("unexpected extra data");
    }

    public static final class MalformedPayloadException extends Exception {
        public MalformedPayloadException(String message) {
            super(message);
        }
    }
}
