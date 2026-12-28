// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.fpsot.psc.registry.api.CompletionRequest;
import org.fpsot.psc.registry.api.CompletionResult;
import org.fpsot.psc.registry.api.DecisionResult;
import org.fpsot.psc.registry.api.FilingId;
import org.fpsot.psc.registry.api.IdempotencyKey;
import org.fpsot.psc.registry.api.SubmitResult;
import org.fpsot.psc.registry.event.FilingRecordedEvent;
import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.ProcessingStatus;
import org.junit.jupiter.api.Test;

/**
 * A refused eligibility decision rejects the filing: it opens no row and emits no {@code state.changed}, but the final
 * status is sealed, chained, logged and recorded like any other (REG-026, REG-029, REG-030, REG-031, REG-102).
 */
class RefusedDecisionTest {

    @Test
    void aRefusedDecisionRejectsTheFilingWithNoRowButSealsAndRecordsIt() {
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
        assertEquals(1L, rejected.filing().sequence());
        assertNull(rejected.filing().previousCommitment());
        assertEquals(ProcessingStatus.REJECTED, fx.stores.filings.get(received.id()).processingStatus());
        assertEquals(1, fx.stores.chain.size(), "the final status has a chain entry");
        assertEquals(received.id(), fx.stores.chain.get(0).filingId());
        assertEquals(32, fx.stores.salts.get(received.id()).length);
        assertEquals(List.of(fx.stores.chain.get(0).commitment()),
                fx.stores.leaves.get("registry.example.org/pleasure-craft-licenses-2026"));
        assertTrue(fx.stores.versions.isEmpty(), "no row");
        assertEquals(1, fx.stores.outbox.size(), "only filing.recorded");
        assertEquals(FilingRecordedEvent.TYPE, fx.stores.outbox.get(0).type());
        assertTrue(fx.stores.outbox.get(0).payload().contains("\"processingStatus\":\"rejected\""));
        assertEquals(1, fx.fired.size());
        assertInstanceOf(FilingRecordedEvent.class, fx.fired.get(0));
        assertEquals(1.0, fx.meters.counter("fpsot.registry.filings.rejected").count());
    }
}
