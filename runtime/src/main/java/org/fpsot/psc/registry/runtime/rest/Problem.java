// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime.rest;

import java.net.URI;

/** The problem types that the registry REST API answers with: the shared types of API-032. */
public enum Problem {

    /** The body or the syntax of the request is invalid. */
    MALFORMED_REQUEST("malformed-request", 400),
    /** A query parameter or a header has a wrong value, or is missing. */
    INVALID_PARAMETER("invalid-parameter", 400),
    /** The client may not do this. */
    FORBIDDEN("forbidden", 403),
    /** The resource does not exist. */
    NOT_FOUND("not-found", 404),
    /** The request conflicts with the current state of the resource. */
    CONFLICT("conflict", 409),
    /** A request with the same idempotency key is still running. */
    IDEMPOTENCY_KEY_IN_USE("idempotency-key-in-use", 409),
    /** One or more values in the body break a rule. */
    VALIDATION_FAILED("validation-failed", 422),
    /** The idempotency key was already used for a different request. */
    IDEMPOTENCY_KEY_REUSED("idempotency-key-reused", 422),
    /** The server failed. */
    INTERNAL_ERROR("internal-error", 500);

    /** The prefix of every shared problem type (API-032). */
    public static final String TYPE_PREFIX = "https://fpsot.org/problems/";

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
     * Returns the type URI.
     *
     * @return the absolute URI
     */
    public URI type() {
        return URI.create(TYPE_PREFIX + code);
    }
}
