// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Computes the commitment of a filing, the salted hash of LOG-031 (REG-031).
 */
public final class Commitment {

    private Commitment() {
    }

    /**
     * Returns the SHA-256 digest of the salt followed by the canonical bytes.
     *
     * @param salt the salt of the filing, kept apart from it
     * @param canonical the sealed bytes: {@link Canonical#bytes(Object)} of the filing record, taken when the register
     *        received it and stored; never the raw bytes of the request, under the contract of {@link Canonical}
     * @return the commitment
     */
    public static Sha256Digest of(byte[] salt, byte[] canonical) {
        MessageDigest sha = sha256();
        sha.update(salt);
        sha.update(canonical);
        return Sha256Digest.of(sha.digest());
    }

    static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("every Java platform has SHA-256", e);
        }
    }
}
