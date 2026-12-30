// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

/**
 * The value of the {@code Idempotency-Key} header of a request that creates a filing (API-060, REG-104).
 *
 * <p>
 * A client sends a new key for each distinct request and the same key when it retries (API-061).
 *
 * @param value a non-blank string of at most {@value #MAX_LENGTH} characters
 */
public record IdempotencyKey(String value) {

    /** The longest key accepted. */
    public static final int MAX_LENGTH = 255;

    /**
     * Creates the key: a missing, blank or too long value is rejected.
     */
    public IdempotencyKey {
        Codes.notBlank(value, "idempotency key");
        if (value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("idempotency key must be at most " + MAX_LENGTH + " characters");
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
