// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.fpsot.psc.registry.api.CompletionRequest;
import org.fpsot.psc.registry.api.CompletionResult;
import org.fpsot.psc.registry.api.FilingId;
import org.fpsot.psc.registry.api.IdempotencyKey;
import org.fpsot.psc.registry.api.SubmitResult;
import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.ProcessingStatus;
import org.fpsot.psc.registry.rules.RuleViolation;
import org.junit.jupiter.api.Test;

/** I5 of the review: only a rule refusal seals a rejection; a fault of the replay fails the request. */
class ReplayFaultTest {

    private final ServiceFixture fx = new ServiceFixture();

    private Filing submitted(LocalFilingService service) {
        return assertInstanceOf(SubmitResult.Accepted.class,
                service.submit(ServiceFixture.licenseIssue(), new IdempotencyKey("k-1"))).stored();
    }

    private static CompletionResult complete(LocalFilingService service, Filing f) {
        return service.complete(new FilingId(f.id()), new IdempotencyKey("c-1"),
                new CompletionRequest(ProcessingStatus.COMPLETED, null));
    }

    @Test
    void aFaultOfTheReplayFailsTheRequestAndSealsNothing() {
        fx.replay = (held, tombstones) -> {
            throw new IllegalStateException("a bug in the replay");
        };
        LocalFilingService service = fx.service();
        Filing f = submitted(service);

        IllegalStateException e = assertThrows(IllegalStateException.class, () -> complete(service, f));

        assertTrue(e.getMessage().contains(f.id()), e.getMessage());
        assertTrue(fx.stores.chain.isEmpty(), "no sequence");
        assertTrue(fx.stores.leaves.isEmpty(), "no leaf");
        assertEquals(ProcessingStatus.RECEIVED, fx.stores.filings.get(f.id()).processingStatus());
    }

    @Test
    void anIllegalArgumentOfTheReplayIsAFaultTooNotARejection() {
        fx.replay = (held, tombstones) -> {
            throw new IllegalArgumentException("filing repeats a sequence");
        };
        LocalFilingService service = fx.service();
        Filing f = submitted(service);

        assertThrows(IllegalStateException.class, () -> complete(service, f));
        assertTrue(fx.stores.chain.isEmpty());
    }

    @Test
    void aRuleViolationIsASealedRejection() {
        fx.replay = (held, tombstones) -> {
            throw new RuleViolation("the rows overlap");
        };
        LocalFilingService service = fx.service();
        Filing f = submitted(service);

        CompletionResult.Rejected r = assertInstanceOf(CompletionResult.Rejected.class, complete(service, f));

        assertEquals("the rows overlap", r.reason());
        assertEquals(1L, r.filing().sequence());
        assertEquals(1, fx.stores.chain.size());
    }
}
