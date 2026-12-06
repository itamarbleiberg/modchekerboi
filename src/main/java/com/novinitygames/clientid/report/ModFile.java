package com.novinitygames.clientid.report;

/**
 * One mod JAR the player's game loaded (mods nested inside another JAR, like Fabric API's modules,
 * belong to that JAR). The SHA-1 lets servers look the exact file up on Modrinth.
 *
 * @param sha1 20 bytes, or empty when the mod wasn't loaded from a single file (development setups)
 */
public record ModFile(String modId, String name, String version, String fileName, byte[] sha1) {
    public String sha1Hex() {
        StringBuilder hex = new StringBuilder(sha1.length * 2);
        for (byte b : sha1) hex.append(String.format("%02x", b));
        return hex.toString();
    }
}
