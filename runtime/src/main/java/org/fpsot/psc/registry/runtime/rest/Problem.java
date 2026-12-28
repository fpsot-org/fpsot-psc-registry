// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime.rest;

import java.net.URI;
import java.util.Optional;

import org.fpsot.psc.registry.api.ProblemTypes;

/** The problem types that the registry REST API answers with: the shared types of API-032 ({@link ProblemTypes}). */
public enum Problem {

    /** The body or the syntax of the request is invalid. */
    MALFORMED_REQUEST(ProblemTypes.MALFORMED_REQUEST, 400),
    /** A query parameter or a header has a wrong value, or is missing. */
    INVALID_PARAMETER(ProblemTypes.INVALID_PARAMETER, 400),
    /** The client may not do this. */
    FORBIDDEN(ProblemTypes.FORBIDDEN, 403),
    /** The resource does not exist. */
    NOT_FOUND(ProblemTypes.NOT_FOUND, 404),
    /** The request conflicts with the current state of the resource. */
    CONFLICT(ProblemTypes.CONFLICT, 409),
    /** A request with the same idempotency key is still running. */
    IDEMPOTENCY_KEY_IN_USE(ProblemTypes.IDEMPOTENCY_KEY_IN_USE, 409),
    /** One or more values in the body break a rule. */
    VALIDATION_FAILED(ProblemTypes.VALIDATION_FAILED, 422),
    /** The idempotency key was already used for a different request. */
    IDEMPOTENCY_KEY_REUSED(ProblemTypes.IDEMPOTENCY_KEY_REUSED, 422),
    /** The server failed. */
    INTERNAL_ERROR(ProblemTypes.INTERNAL_ERROR, 500),
    /** The server cannot answer for now. */
    UNAVAILABLE(ProblemTypes.UNAVAILABLE, 503);

    /** The prefix of every shared problem type (API-032). */
    public static final String TYPE_PREFIX = ProblemTypes.PREFIX;

    private final String code;
    private final int status;

    Problem(String code, int status) {
        this.code = code;
        this.status = status;
    }

    /**
     * Returns the name of the type, which is also the key of its title.
     *
     * @return the name, such as {@code not-found}
     */
    public String code() {
        return code;
    }

    /**
     * Returns the status code of the type.
     *
     * @return the HTTP status
     */
    public int status() {
        return status;
    }

    /**
     * Returns the problem type of a name of {@link ProblemTypes}.
     *
     * @param code the name, or {@code null}
     * @return the type, or empty when the name is not a shared type of the registry
     */
    public static Optional<Problem> of(String code) {
        for (Problem p : values()) {
            if (p.code.equals(code)) {
                return Optional.of(p);
            }
        }
        return Optional.empty();
    }

    /**
     * Returns the type URI.
     *
     * @return the absolute URI
     */
    public URI type() {
        return URI.create(TYPE_PREFIX + code);
    }
}
