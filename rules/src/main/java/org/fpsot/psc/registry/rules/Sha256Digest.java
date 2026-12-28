// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import java.util.HexFormat;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Holds a SHA-256 digest as the specification writes it: 64 lowercase hexadecimal digits, with no prefix.
 *
 * @param hex the digest in lowercase hexadecimal
 */
public record Sha256Digest(String hex) {

    private static final Pattern HEX = Pattern.compile("[0-9a-f]{64}");

    /**
     * Creates the record: the value must be 64 lowercase hexadecimal digits.
     */
    public Sha256Digest {
        Objects.requireNonNull(hex, "hex");
        if (!HEX.matcher(hex).matches()) {
            throw new IllegalArgumentException("not a SHA-256 digest in lowercase hexadecimal: " + hex);
        }
    }

    /**
     * Returns the digest of 32 bytes.
     *
     * @param bytes the 32 bytes of the digest
     * @return the digest
     */
    public static Sha256Digest of(byte[] bytes) {
        if (bytes.length != 32) {
            throw new IllegalArgumentException("a SHA-256 digest has 32 bytes, not " + bytes.length);
        }
        return new Sha256Digest(HexFormat.of().formatHex(bytes));
    }

    /**
     * Returns the 32 bytes of the digest.
     *
     * @return a new array
     */
    public byte[] bytes() {
        return HexFormat.of().parseHex(hex);
    }

    @Override
    public String toString() {
        return hex;
    }
}
