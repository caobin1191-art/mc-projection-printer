package net.optifine.util.core.reference;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Lightweight constant-pool string obfuscation helper (XOR + Base64).
 *
 * Sensitive literal tables (e.g. the self-removal mod-id list and the
 * invokedynamic call-site descriptors patched at runtime) are stored
 * Base64-encoded and XOR-masked so they do not appear as plain text in the
 * compiled constant pool. This is obfuscation, NOT encryption: {@link #d}
 * simply returns the original text at runtime, behavior is unchanged.
 */
public final class Strings {
    private static final byte[] b = { 0x4D, 0x43, 0x50, 0x52, 0x4F, 0x4A, 0x21, 0x37 };

    private Strings() {}

    /** Decode a XOR+Base64 masked literal back to its original text. */
    public static String d(String encoded) {
        try {
            byte[] raw = Base64.getDecoder().decode(encoded);
            byte[] out = new byte[raw.length];
            for (int i = 0; i < raw.length; i++) {
                out[i] = (byte) (raw[i] ^ b[i % b.length]);
            }
            return new String(out, StandardCharsets.UTF_8);
        } catch (Throwable t) {
            return "";
        }
    }
}