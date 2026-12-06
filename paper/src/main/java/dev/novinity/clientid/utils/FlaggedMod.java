package dev.novinity.clientid.utils;

import dev.novinity.clientid.packet.ClientReport;

/**
 * A mod file that was not found on Modrinth and is not trusted.
 *
 * @param sha1 lowercase hex, or empty when the game couldn't give the file's hash
 */
public record FlaggedMod(String modId, String name, String version, String fileName, String sha1) {
    public static FlaggedMod of(ClientReport.ModFile file) {
        return new FlaggedMod(file.modId(), file.name(), file.version(), file.fileName(), file.sha1());
    }

    /** Stands for the mod files that didn't fit in the report. Can't be trusted. */
    public static FlaggedMod truncated() {
        return new FlaggedMod("", "More mods than ClientID can report", "", "", "");
    }

    public boolean isTruncated() {
        return modId.isEmpty() && sha1.isEmpty();
    }

    /** For example: Meteor Client (meteor-client 0.5.8, file meteor-client-0.5.8.jar) */
    public String display() {
        if (isTruncated()) return name;
        StringBuilder text = new StringBuilder(clean(name.isBlank() ? modId : name));
        text.append(" (").append(clean(modId));
        if (!version.isBlank()) text.append(' ').append(clean(version));
        text.append(fileName.isBlank() ? ", no file" : ", file " + clean(fileName)).append(')');
        return text.toString();
    }

    /**
     * The trustedMods entry for this mod: the SHA-1 (trusts this exact file) followed by a description,
     * or the mod ID when there is no hash.
     */
    public String trustEntry() {
        if (isTruncated()) return null;
        if (sha1.isEmpty()) return clean(modId);
        return sha1 + " " + clean(name.isBlank() ? modId : name) + (fileName.isBlank() ? "" : " (" + clean(fileName) + ")");
    }

    /**
     * Text from the player's game, made safe to show to admins: no line breaks, control characters or
     * § formatting codes (which could fake other chat lines), and at most 80 characters.
     */
    public static String clean(String value) {
        StringBuilder result = new StringBuilder(Math.min(value.length(), 80));
        value.codePoints().forEach(c -> {
            if (result.length() < 80) result.appendCodePoint(Character.isISOControl(c) || c == '§' ? '?' : c);
        });
        return result.toString();
    }
}
