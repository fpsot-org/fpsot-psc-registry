// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

/** A request with the same idempotency key is still running; the REST layer answers 409 (CAP-503). */
public final class IdempotencyKeyInFlightException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** The id of the record that the running request writes. */
    private final String firstId;

    /**
     * Creates the exception.
     *
     * @param firstId the id of the record that the running request writes
     */
    public IdempotencyKeyInFlightException(String firstId) {
        super("a request with the same idempotency key is in flight, for " + firstId);
        this.firstId = firstId;
    }

    /**
     * Returns the id of the record that the running request writes.
     *
     * @return the id
     */
    public String firstId() {
        return firstId;
    }
}
