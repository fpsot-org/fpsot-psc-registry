// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.client;

import java.util.List;

/**
 * The registry answered a call with a problem that the port has no result for, such as a reused idempotency key on a
 * completion or an unknown register.
 *
 * <p>
 * The problem comes from the request, not from the registry, so the remote adapter neither retries the call nor counts
 * it as a failure of its circuit breaker.
 */
public final class RegistryProblemException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** The HTTP status of the answer. */
    private final int status;
    /** The name of the problem type, or {@code null}. */
    private final String type;
    /** The rules that the request breaks. */
    private final List<String> errors;

    /**
     * Creates the exception.
     *
     * @param status the HTTP status of the answer
     * @param type the name of the problem type, such as {@code idempotency-key-reused}, or {@code null}
     * @param detail the detail of the problem
     * @param errors the rules that the request breaks, or an empty list
     */
    public RegistryProblemException(int status, String type, String detail, List<String> errors) {
        super("the registry answered " + status + (type == null ? "" : " " + type)
                + (detail == null ? "" : ": " + detail));
        this.status = status;
        this.type = type;
        this.errors = List.copyOf(errors);
    }

    /**
     * Returns the HTTP status of the answer.
     *
     * @return the status
     */
    public int status() {
        return status;
    }

    /**
     * Returns the name of the problem type.
     *
     * @return a name of {@link org.fpsot.psc.registry.api.ProblemTypes}, or {@code null} for another type
     */
    public String type() {
        return type;
    }

    /**
     * Returns the rules that the request breaks.
     *
     * @return the messages, possibly empty
     */
    public List<String> errors() {
        return errors;
    }
}
