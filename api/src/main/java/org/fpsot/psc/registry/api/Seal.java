// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import java.util.Arrays;
import java.util.Objects;

/**
 * The seal of a filing: its salt, its commitment and its entry in the log (REG-031).
 *
 * <p>
 * The commitment is SHA-256 over the salt, then the sealed bytes, in lowercase hexadecimal. The register keeps the salt
 * with the sealed record and destroys both together (LOG-031, LOG-081).
 *
 * @param salt the random salt, 32 bytes or more
 * @param commitment the commitment, in lowercase hexadecimal
 * @param logEntryId the id of the entry of the commitment in the log
 */
public record Seal(byte[] salt, String commitment, String logEntryId) {

    /** The shortest salt accepted, in bytes. */
    public static final int MIN_SALT_LENGTH = 32;

    /**
     * Creates the seal: a missing value or a salt shorter than {@value #MIN_SALT_LENGTH} bytes is rejected.
     */
    public Seal {
        Objects.requireNonNull(salt, "salt");
        if (salt.length < MIN_SALT_LENGTH) {
            throw new IllegalArgumentException("salt must hold at least " + MIN_SALT_LENGTH + " bytes");
        }
        salt = salt.clone();
        Objects.requireNonNull(commitment, "commitment");
        Objects.requireNonNull(logEntryId, "logEntryId");
    }

    /**
     * Returns a copy of the salt.
     *
     * @return the salt
     */
    @Override
    public byte[] salt() {
        return salt.clone();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Seal that && Arrays.equals(salt, that.salt) && commitment.equals(that.commitment)
                && logEntryId.equals(that.logEntryId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(Arrays.hashCode(salt), commitment, logEntryId);
    }

    /**
     * Returns the commitment and the log entry; the salt stays out of logs and messages.
     *
     * @return a text without the salt
     */
    @Override
    public String toString() {
        return "Seal[salt=(" + salt.length + " bytes), commitment=" + commitment + ", logEntryId=" + logEntryId + "]";
    }
}
