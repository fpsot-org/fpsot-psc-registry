// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import java.util.Set;

/**
 * The problem types that the registry REST API answers with: the shared types of the API specification (API-032).
 *
 * <p>
 * A type URI is {@link #PREFIX} followed by one of the names below. The server writes these types in its RFC 9457
 * problem details, and the remote client reads them back to choose the result of a call. Both sides read the names
 * from this class, so they cannot drift apart.
 */
public final class ProblemTypes {

    /** The prefix of every shared problem type. */
    public static final String PREFIX = "https://fpsot.org/problems/";

    /** The body or the syntax of the request is invalid (400). */
    public static final String MALFORMED_REQUEST = "malformed-request";
    /** A query parameter or a header has a wrong value, or is missing (400). */
    public static final String INVALID_PARAMETER = "invalid-parameter";
    /** The client may not do this (403). */
    public static final String FORBIDDEN = "forbidden";
    /** The resource does not exist (404). */
    public static final String NOT_FOUND = "not-found";
    /** The request conflicts with the current state of the resource (409). */
    public static final String CONFLICT = "conflict";
    /** A request with the same idempotency key is still running (409). */
    public static final String IDEMPOTENCY_KEY_IN_USE = "idempotency-key-in-use";
    /** One or more values in the body break a rule (422). */
    public static final String VALIDATION_FAILED = "validation-failed";
    /** The idempotency key was already used for a different request (422). */
    public static final String IDEMPOTENCY_KEY_REUSED = "idempotency-key-reused";
    /** The server failed (500). */
    public static final String INTERNAL_ERROR = "internal-error";
    /** The server cannot answer for now (503), such as a registry that cannot be reached or locked. */
    public static final String UNAVAILABLE = "unavailable";

    private ProblemTypes() {
    }

    /**
     * Returns the type URI of a name.
     *
     * @param name a name of this class, such as {@link #NOT_FOUND}
     * @return the absolute URI, as a string
     */
    public static String uri(String name) {
        return PREFIX + name;
    }

    /** Every name of this class. */
    private static final Set<String> NAMES = Set.of(MALFORMED_REQUEST, INVALID_PARAMETER, FORBIDDEN, NOT_FOUND,
            CONFLICT, IDEMPOTENCY_KEY_IN_USE, VALIDATION_FAILED, IDEMPOTENCY_KEY_REUSED, INTERNAL_ERROR, UNAVAILABLE);

    /**
     * Returns the name of a shared type URI.
     *
     * @param uri the {@code type} member of a problem, or {@code null}
     * @return one of the names of this class, or {@code null} when the URI is not one of the shared types
     */
    public static String name(String uri) {
        if (uri == null || !uri.startsWith(PREFIX)) {
            return null;
        }
        String name = uri.substring(PREFIX.length());
        return NAMES.contains(name) ? name : null;
    }
}
