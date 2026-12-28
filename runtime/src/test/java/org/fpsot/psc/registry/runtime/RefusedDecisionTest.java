// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.fpsot.psc.registry.api.CompletionRequest;
import org.fpsot.psc.registry.api.CompletionResult;
import org.fpsot.psc.registry.api.DecisionResult;
import org.fpsot.psc.registry.api.FilingId;
import org.fpsot.psc.registry.api.IdempotencyKey;
import org.fpsot.psc.registry.api.SubmitResult;
import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.ProcessingStatus;
import org.junit.jupiter.api.Test;

/** A refused eligibility decision rejects the filing and leaves no trace in the register (REG-026, REG-029). */
class RefusedDecisionTest {

    @Test
    void aRefusedDecisionRejectsTheFilingWithNoRowNoChainEntryAndNoEvent() {
        ServiceFixture fx = new ServiceFixture();
        fx.decisions = request -> new DecisionResult.Decided("019a1b2c-3d4e-7f06-8a06-0000000009ff", "refused");
        LocalFilingService service = fx.service();
        Filing received = ((SubmitResult.Accepted) service.submit(ServiceFixture.licenseIssue(),
                new IdempotencyKey("k-1"))).stored();

        CompletionResult r = service.complete(new FilingId(received.id()), new IdempotencyKey("c-1"),
                new CompletionRequest(ProcessingStatus.COMPLETED, ServiceFixture.REGISTRAR, null));

        CompletionResult.Rejected rejected = assertInstanceOf(CompletionResult.Rejected.class, r);
        assertEquals(ProcessingStatus.REJECTED, rejected.filing().processingStatus());
        assertTrue(rejected.reason().contains("refused"), rejected.reason());
        assertNull(rejected.filing().sequence());
        assertEquals(ProcessingStatus.REJECTED, fx.stores.filings.get(received.id()).processingStatus());
        assertTrue(fx.stores.chain.isEmpty(), "no chain entry");
        assertTrue(fx.stores.salts.isEmpty(), "no salt");
        assertTrue(fx.stores.leaves.isEmpty(), "no log leaf");
        assertTrue(fx.stores.versions.isEmpty(), "no row");
        assertTrue(fx.stores.outbox.isEmpty(), "no event in the outbox");
        assertTrue(fx.fired.isEmpty(), "no event in process");
        assertEquals(1.0, fx.meters.counter("fpsot.registry.filings.rejected").count());
    }
}
