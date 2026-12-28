// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

/** An idempotency key was sent again with another request; the REST layer answers 422 (CAP-503). */
public final class IdempotencyKeyReusedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** The id of the record that the first request wrote. */
    private final String firstId;

    /**
     * Creates the exception.
     *
     * @param firstId the id of the record that the first request wrote
     */
    public IdempotencyKeyReusedException(String firstId) {
        super("the idempotency key was already used with another request, for " + firstId);
        this.firstId = firstId;
    }

    /**
     * Returns the id of the record that the first request wrote.
     *
     * @return the id
     */
    public String firstId() {
        return firstId;
    }
}
