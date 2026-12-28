// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.fpsot.psc.registry.api.Actor;
import org.fpsot.psc.registry.api.CompletionRequest;
import org.fpsot.psc.registry.api.CompletionResult;
import org.fpsot.psc.registry.api.FilingId;
import org.fpsot.psc.registry.api.FilingRequest;
import org.fpsot.psc.registry.api.IdempotencyKey;
import org.fpsot.psc.registry.api.RefusalReason;
import org.fpsot.psc.registry.api.SubmitResult;
import org.fpsot.psc.registry.api.WithdrawResult;
import org.fpsot.psc.registry.event.FilingRecordedEvent;
import org.fpsot.psc.registry.event.StateChangedEvent;
import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.ProcessingStatus;
import org.fpsot.psc.registry.model.RowKind;
import org.junit.jupiter.api.Test;

class LocalFilingServiceTest {

    private final ServiceFixture fx = new ServiceFixture();
    private final LocalFilingService service = fx.service();

    @Test
    void aSubmissionWithoutAKeyIsInvalid() {
        SubmitResult r = service.submit(ServiceFixture.licenseIssue(), null);

        SubmitResult.Invalid invalid = assertInstanceOf(SubmitResult.Invalid.class, r);
        assertTrue(invalid.problems().get(0).contains("Idempotency-Key"), invalid.problems().toString());
        assertTrue(fx.stores.filings.isEmpty());
    }

    @Test
    void aSubmissionIsStoredAsReceivedAtTheTimeOfTheClock() {
        SubmitResult r = service.submit(ServiceFixture.licenseIssue(), new IdempotencyKey("k-1"));

        Filing stored = assertInstanceOf(SubmitResult.Accepted.class, r).stored();
        assertEquals(ProcessingStatus.RECEIVED, stored.processingStatus());
        assertEquals(ServiceFixture.SUBMITTED, stored.submittedAt());
        assertEquals('7', stored.id().charAt(14), "a UUID of version 7");
        assertNull(stored.sequence());
        assertEquals("not-required", stored.paymentStatus());
        assertEquals(stored, fx.stores.filings.get(stored.id()));
        assertEquals(1.0, fx.meters.counter("fpsot.registry.filings.submitted").count());
    }

    @Test
    void theSameKeyWithTheSameBodyReturnsTheFirstFilingUnchanged() {
        Filing first = ((SubmitResult.Accepted) service.submit(ServiceFixture.licenseIssue(),
                new IdempotencyKey("k-1"))).stored();
        fx.clock.set(ServiceFixture.SUBMITTED.plusSeconds(60));

        SubmitResult again = service.submit(ServiceFixture.licenseIssue(), new IdempotencyKey("k-1"));

        assertEquals(first, assertInstanceOf(SubmitResult.Duplicate.class, again).stored());
        assertEquals(1, fx.stores.filings.size());
    }

    @Test
    void theSameKeyWithAnotherBodyIsAConflict() {
        Filing first = ((SubmitResult.Accepted) service.submit(ServiceFixture.licenseIssue(),
                new IdempotencyKey("k-1"))).stored();
        FilingRequest other = FilingRequest.builder(ServiceFixture.REGISTER, "license-issue",
                org.fpsot.psc.registry.model.FilingCategory.CHANGE, Instant.parse("2026-06-11T16:00:00Z"),
                "acct-3e90b5", ServiceFixture.ALEX, ServiceFixture.licenseIssue().authority()).build();

        SubmitResult r = service.submit(other, new IdempotencyKey("k-1"));

        assertEquals(first.id(), assertInstanceOf(SubmitResult.Conflict.class, r).firstFilingId());
        assertEquals(1, fx.stores.filings.size());
    }

    @Test
    void aKeyThatAnotherTransactionHoldsIsInFlight() {
        fx.stores.reserve(new FilingStore.KeyRecord(LocalFilingService.SUBMIT, ServiceFixture.REGISTER, "k-1",
                "digest", "019a1b2c-3d4e-7f05-8a05-0000000009ff", false, ServiceFixture.SUBMITTED));

        SubmitResult r = service.submit(ServiceFixture.licenseIssue(), new IdempotencyKey("k-1"));

        assertEquals("019a1b2c-3d4e-7f05-8a05-0000000009ff",
                assertInstanceOf(SubmitResult.InFlight.class, r).firstFilingId());
    }

    @Test
    void anUnknownRegisterOrPartyIsInvalid() {
        FilingRequest base = ServiceFixture.licenseIssue();
        FilingRequest unknownRegister = FilingRequest.builder("no-such-register", base.filingType(), base.category(),
                base.effectiveAt(), base.actorId(), base.onBehalfOfPartyId(), base.authority()).build();
        FilingRequest unknownParty = FilingRequest.builder(base.registerCode(), base.filingType(), base.category(),
                base.effectiveAt(), base.actorId(), "019a1b2c-3d4e-7f01-8a01-0000000009ff", base.authority())
                .build();

        assertInstanceOf(SubmitResult.Invalid.class, service.submit(unknownRegister, new IdempotencyKey("a")));
        assertInstanceOf(SubmitResult.Invalid.class, service.submit(unknownParty, new IdempotencyKey("b")));
        assertTrue(fx.stores.filings.isEmpty());
    }

    @Test
    void aCompletionSequencesSealsLogsProjectsAndPublishes() {
        Filing received = ((SubmitResult.Accepted) service.submit(ServiceFixture.licenseIssue(),
                new IdempotencyKey("k-1"))).stored();
        fx.clock.set(Instant.parse("2026-06-10T16:00:00Z"));

        CompletionResult r = service.complete(new FilingId(received.id()), new IdempotencyKey("c-1"),
                new CompletionRequest(ProcessingStatus.COMPLETED, ServiceFixture.REGISTRAR, null));

        Filing done = assertInstanceOf(CompletionResult.Completed.class, r).filing();
        assertEquals(ProcessingStatus.COMPLETED, done.processingStatus());
        assertEquals(1L, done.sequence());
        assertNull(done.previousCommitment());
        assertEquals(Instant.parse("2026-06-10T16:00:00Z"), done.completedAt());
        assertEquals(1, done.decisionIds().size());
        // The term of the profile sets the validity: five years from the effective date (REG-073).
        assertEquals(LocalDate.parse("2031-06-10"),
                done.changes().opens().entitlements().get(0).validity().end());

        assertEquals(1, fx.stores.chain.size());
        assertEquals(done.id(), fx.stores.chain.get(0).filingId());
        assertEquals(32, fx.stores.salts.get(done.id()).length);
        assertEquals(List.of(fx.stores.chain.get(0).commitment()),
                fx.stores.leaves.get("registry.example.org/pleasure-craft-licenses-2026"));
        assertEquals(3, fx.stores.versions.get(ServiceFixture.REGISTER).size());

        assertEquals(2, fx.stores.outbox.size());
        assertEquals(FilingRecordedEvent.TYPE, fx.stores.outbox.get(0).type());
        assertEquals(StateChangedEvent.TYPE, fx.stores.outbox.get(1).type());
        assertTrue(fx.stores.outbox.get(0).payload().contains("\"source\":\"/registry/v1/filings\""));
        assertEquals(2, fx.fired.size());
        StateChangedEvent changed = assertInstanceOf(StateChangedEvent.class, fx.fired.get(1));
        assertEquals(Set.of(RowKind.ASSET, RowKind.OWNER_GROUP, RowKind.ENTITLEMENT),
                Set.copyOf(changed.rows().stream().map(c -> c.kind()).toList()));
        assertEquals(1.0, fx.meters.counter("fpsot.registry.filings.completed").count());
    }

    @Test
    void aRetriedCompletionWithTheSameKeyReturnsTheSameResult() {
        Filing received = ((SubmitResult.Accepted) service.submit(ServiceFixture.licenseIssue(),
                new IdempotencyKey("k-1"))).stored();
        CompletionRequest req = new CompletionRequest(ProcessingStatus.COMPLETED, ServiceFixture.REGISTRAR, null);
        Filing done = ((CompletionResult.Completed) service.complete(new FilingId(received.id()),
                new IdempotencyKey("c-1"), req)).filing();

        CompletionResult again = service.complete(new FilingId(received.id()), new IdempotencyKey("c-1"), req);

        assertEquals(done, assertInstanceOf(CompletionResult.Completed.class, again).filing());
        assertEquals(1, fx.stores.chain.size());
    }

    @Test
    void aRejectionTakesTheNextSequenceAndTheNextFilingChainsOnIt() {
        Filing first = ((SubmitResult.Accepted) service.submit(ServiceFixture.licenseIssue(),
                new IdempotencyKey("k-1"))).stored();
        Filing rejected = assertInstanceOf(CompletionResult.Rejected.class, service.complete(new FilingId(first.id()),
                new IdempotencyKey("c-1"), new CompletionRequest(ProcessingStatus.REJECTED, ServiceFixture.REGISTRAR,
                        "the bill of sale is missing")))
                .filing();
        Filing second = ((SubmitResult.Accepted) service.submit(ServiceFixture.licenseIssue(),
                new IdempotencyKey("k-2"))).stored();

        Filing done = assertInstanceOf(CompletionResult.Completed.class, service.complete(new FilingId(second.id()),
                new IdempotencyKey("c-2"), new CompletionRequest(ProcessingStatus.COMPLETED, ServiceFixture.REGISTRAR,
                        null)))
                .filing();

        assertEquals(1L, rejected.sequence());
        assertEquals(2L, done.sequence());
        assertEquals(fx.stores.chain.get(0).commitment(), done.previousCommitment());
        assertEquals(List.of(FilingRecordedEvent.TYPE, FilingRecordedEvent.TYPE, StateChangedEvent.TYPE),
                fx.stores.outbox.stream().map(o -> o.type()).toList());
    }

    @Test
    void aCompletionByAnActorWithoutTheRightIsRefused() {
        Filing received = ((SubmitResult.Accepted) service.submit(ServiceFixture.licenseIssue(),
                new IdempotencyKey("k-1"))).stored();

        CompletionResult r = service.complete(new FilingId(received.id()), new IdempotencyKey("c-1"),
                new CompletionRequest(ProcessingStatus.COMPLETED, new Actor("acct-other", Set.of()), null));

        assertEquals(RefusalReason.FORBIDDEN, assertInstanceOf(CompletionResult.Refused.class, r).reason());
        assertEquals(ProcessingStatus.RECEIVED, fx.stores.filings.get(received.id()).processingStatus());
    }

    @Test
    void aCompletionOfAnUnknownFilingIsRefused() {
        CompletionResult r = service.complete(new FilingId("019a1b2c-3d4e-7f05-8a05-0000000009ff"),
                new IdempotencyKey("c-1"),
                new CompletionRequest(ProcessingStatus.COMPLETED, ServiceFixture.REGISTRAR, null));

        assertEquals(RefusalReason.NOT_FOUND, assertInstanceOf(CompletionResult.Refused.class, r).reason());
    }

    @Test
    void aWithdrawalBeforeCompletionOnlyChangesTheStatus() {
        Filing received = ((SubmitResult.Accepted) service.submit(ServiceFixture.licenseIssue(),
                new IdempotencyKey("k-1"))).stored();

        WithdrawResult r = service.withdraw(new FilingId(received.id()), new IdempotencyKey("w-1"),
                ServiceFixture.REGISTRAR);

        Filing withdrawn = assertInstanceOf(WithdrawResult.Withdrawn.class, r).filing();
        assertEquals(ProcessingStatus.WITHDRAWN, withdrawn.processingStatus());
        assertEquals(1L, withdrawn.sequence());
        assertEquals(ServiceFixture.SUBMITTED, withdrawn.completedAt());
        assertEquals(1, fx.stores.chain.size(), "the final status has a chain entry");
        assertTrue(fx.stores.versions.isEmpty(), "no row");
        assertEquals(List.of(FilingRecordedEvent.TYPE), fx.stores.outbox.stream().map(o -> o.type()).toList());
        assertEquals(RefusalReason.FINAL_STATUS, assertInstanceOf(CompletionResult.Refused.class,
                service.complete(new FilingId(received.id()), new IdempotencyKey("c-1"),
                        new CompletionRequest(ProcessingStatus.COMPLETED, ServiceFixture.REGISTRAR, null)))
                .reason());
    }
}
