// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** Pins the structured members of the answers, which both the server and the client read (CAP-501). */
class ProblemMembersTest {

    @Test
    void theMemberNamesArePinned() {
        assertEquals("reason", ProblemMembers.REASON);
        assertEquals("firstFilingId", ProblemMembers.FIRST_FILING_ID);
        assertEquals("errors", ProblemMembers.ERRORS);
        assertEquals("rejectionReason", ProblemMembers.REJECTION_REASON);
    }

    @Test
    void everyRefusalReasonHasACodeThatReadsBack() {
        assertEquals("final-status", RefusalReason.FINAL_STATUS.code());
        assertEquals("invalid-transition", RefusalReason.INVALID_TRANSITION.code());
        for (RefusalReason r : RefusalReason.values()) {
            assertEquals(r, RefusalReason.fromCode(r.code()));
        }
        assertThrows(IllegalArgumentException.class, () -> RefusalReason.fromCode("other"));
    }

    @Test
    void theRegistryExceptionsKeepTheirFacts() {
        RegistryProblemException p = new RegistryProblemException(409, "idempotency-key-in-use", "still running",
                List.of("a"));
        assertEquals(409, p.status());
        assertEquals("idempotency-key-in-use", p.type());
        assertEquals(List.of("a"), p.errors());
        assertEquals("still running", p.detail());
        assertEquals(Map.of(), p.members());
        RegistryProblemException withMembers = new RegistryProblemException(409, "idempotency-key-in-use", "x",
                List.of(), Map.of(ProblemMembers.FIRST_FILING_ID, "id-1"));
        assertEquals(Map.of(ProblemMembers.FIRST_FILING_ID, "id-1"), withMembers.members());
        RegistryUnavailableException u = new RegistryUnavailableException(503, "down", null);
        assertEquals(503, u.status());
        assertEquals("down", u.getMessage());
    }
}
