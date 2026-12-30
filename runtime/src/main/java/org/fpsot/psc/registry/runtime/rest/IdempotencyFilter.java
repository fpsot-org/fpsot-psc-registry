// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime.rest;

import java.util.List;

import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.ext.Provider;

import org.fpsot.psc.registry.api.IdempotencyKey;

import io.quarkus.arc.properties.IfBuildProperty;

/**
 * Refuses a write of the registry API that has no valid {@code Idempotency-Key} header, with a 400 problem (API-060,
 * CAP-503).
 *
 * <p>
 * It applies only to the methods marked {@link IdempotencyKeyRequired}. A reused key and a key in flight are answered
 * by the filing service, with 422 and 409.
 */
@Provider
@IdempotencyKeyRequired
@Priority(Priorities.HEADER_DECORATOR)
@IfBuildProperty(name = "fpsot.registry.mode", stringValue = "embedded", enableIfMissing = true)
public class IdempotencyFilter implements ContainerRequestFilter {

    /** Creates the filter. */
    public IdempotencyFilter() {
    }

    /** The name of the header. */
    public static final String HEADER = "Idempotency-Key";

    @Override
    public void filter(ContainerRequestContext request) {
        String key = request.getHeaderString(HEADER);
        String problem = null;
        if (key == null || key.isBlank()) {
            problem = "the " + HEADER + " header is required on this request (CAP-503)";
        } else if (key.length() > IdempotencyKey.MAX_LENGTH) {
            problem = "the " + HEADER + " header must be at most " + IdempotencyKey.MAX_LENGTH + " characters";
        }
        if (problem != null) {
            request.abortWith(ProblemMapper.problem(Problem.INVALID_PARAMETER, problem, List.of(),
                    request.getAcceptableLanguages()));
        }
    }
}
