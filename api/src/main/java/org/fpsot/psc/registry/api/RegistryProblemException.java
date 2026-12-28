// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import java.util.List;
import java.util.Map;

/**
 * A {@link FilingService} refused a call for a problem of the request that the operation has no result for, such as an
 * idempotency key reused on a completion or an unknown register.
 *
 * <p>
 * Any implementation of the port may throw it, in either mode. The remote adapter throws it for such a problem answer
 * of the REST API, and neither retries the call nor counts it as a failure of its circuit breaker.
 */
public final class RegistryProblemException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** The HTTP status of the answer. */
    private final int status;
    /** The name of the problem type, or {@code null}. */
    private final String type;
    /** The rules that the request breaks. */
    private final List<String> errors;
    /** What went wrong this time, or {@code null}. */
    private final String detail;
    /** The structured members of the problem, by the names of {@link ProblemMembers}. */
    private final Map<String, Object> members;

    /**
     * Creates the exception.
     *
     * @param status the HTTP status of the problem
     * @param type the name of the problem type, such as {@code idempotency-key-reused}, or {@code null}
     * @param detail the detail of the problem
     * @param errors the rules that the request breaks, or an empty list
     */
    public RegistryProblemException(int status, String type, String detail, List<String> errors) {
        this(status, type, detail, errors, Map.of());
    }

    /**
     * Creates the exception with structured members, such as {@link ProblemMembers#FIRST_FILING_ID}.
     *
     * @param status the HTTP status of the problem
     * @param type the name of the problem type, such as {@code idempotency-key-in-use}, or {@code null}
     * @param detail the detail of the problem
     * @param errors the rules that the request breaks, or an empty list
     * @param members the structured members, by the names of {@link ProblemMembers}; no null key or value
     */
    public RegistryProblemException(int status, String type, String detail, List<String> errors,
            Map<String, ?> members) {
        super("the registry answered " + status + (type == null ? "" : " " + type)
                + (detail == null ? "" : ": " + detail));
        this.status = status;
        this.type = type;
        this.detail = detail;
        this.errors = List.copyOf(errors);
        this.members = Map.copyOf(members);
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
     * @return a name of {@link ProblemTypes}, or {@code null} for another type
     */
    public String type() {
        return type;
    }

    /**
     * Returns what went wrong this time.
     *
     * @return the detail of the problem, or {@code null}
     */
    public String detail() {
        return detail;
    }

    /**
     * Returns the structured members of the problem.
     *
     * @return the members by the names of {@link ProblemMembers}, possibly empty
     */
    public Map<String, Object> members() {
        return members;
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
