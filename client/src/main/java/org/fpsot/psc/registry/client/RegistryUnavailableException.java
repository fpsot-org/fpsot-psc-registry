// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.client;

/**
 * The registry failed to answer a call: a server error, or an answer that the client cannot read.
 *
 * <p>
 * The remote adapter retries an idempotent call that fails this way, and counts the failure in its circuit breaker.
 */
public final class RegistryUnavailableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** The HTTP status of the answer, or 0. */
    private final int status;

    /**
     * Creates the exception.
     *
     * @param status the HTTP status of the answer, or 0 when the answer cannot be read
     * @param message what failed
     * @param cause the cause, or {@code null}
     */
    public RegistryUnavailableException(int status, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
    }

    /**
     * Returns the HTTP status of the answer.
     *
     * @return the status, or 0 when the answer cannot be read
     */
    public int status() {
        return status;
    }
}
