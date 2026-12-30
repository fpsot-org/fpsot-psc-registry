// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Pins the problem types that the registry API answers with, which both the server and the client read. */
class ProblemTypesTest {

    @Test
    void theNamesAreTheSharedTypesOfTheApiSpecification() {
        assertEquals("https://fpsot.org/problems/", ProblemTypes.PREFIX);
        assertEquals("malformed-request", ProblemTypes.MALFORMED_REQUEST);
        assertEquals("invalid-parameter", ProblemTypes.INVALID_PARAMETER);
        assertEquals("forbidden", ProblemTypes.FORBIDDEN);
        assertEquals("not-found", ProblemTypes.NOT_FOUND);
        assertEquals("conflict", ProblemTypes.CONFLICT);
        assertEquals("idempotency-key-in-use", ProblemTypes.IDEMPOTENCY_KEY_IN_USE);
        assertEquals("validation-failed", ProblemTypes.VALIDATION_FAILED);
        assertEquals("idempotency-key-reused", ProblemTypes.IDEMPOTENCY_KEY_REUSED);
        assertEquals("internal-error", ProblemTypes.INTERNAL_ERROR);
    }

    @Test
    void aTypeUriIsThePrefixAndTheName() {
        assertEquals("https://fpsot.org/problems/not-found", ProblemTypes.uri(ProblemTypes.NOT_FOUND));
    }

    @Test
    void theNameOfATypeUriIsItsLastSegment() {
        assertEquals("not-found", ProblemTypes.name("https://fpsot.org/problems/not-found"));
        assertEquals(null, ProblemTypes.name("https://example.org/problems/not-found"));
        assertEquals(null, ProblemTypes.name(null));
        assertEquals(null, ProblemTypes.name("https://fpsot.org/problems/not-a-shared-type"));
    }
}
