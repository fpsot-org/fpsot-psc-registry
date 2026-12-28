// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.fpsot.psc.registry.api.CompletionRequest;
import org.fpsot.psc.registry.api.CompletionResult;
import org.fpsot.psc.registry.api.DecisionResult;
import org.fpsot.psc.registry.api.FilingId;
import org.fpsot.psc.registry.api.FilingRequest;
import org.fpsot.psc.registry.api.IdempotencyKey;
import org.fpsot.psc.registry.api.RefusalReason;
import org.fpsot.psc.registry.api.SubmitResult;
import org.fpsot.psc.registry.event.RowChange;
import org.fpsot.psc.registry.event.StateChangedEvent;
import org.fpsot.psc.registry.model.Deadline;
import org.fpsot.psc.registry.model.DeadlineStatus;
import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.FilingCategory;
import org.fpsot.psc.registry.model.ProcessingStatus;
import org.fpsot.psc.registry.model.RegisterDeclaration;
import org.fpsot.psc.registry.rules.Canonical;
import org.fpsot.psc.registry.rules.Commitment;
import org.fpsot.psc.registry.rules.LoadedProfiles;
import org.fpsot.psc.registry.rules.PackLoader;
import org.fpsot.psc.registry.rules.ProfileLoader;
import org.junit.jupiter.api.Test;

/** The branches of a completion: lock order, sealed bytes, corrections, destructions, deadlines, catalog, decisions. */
class CompletionBranchesTest {

    private static final String ENTITLEMENT = "019a1b2c-3d4e-7f04-8a04-000000000401";
    private static final String OWNER_GROUP = "019a1b2c-3d4e-7f03-8a03-000000000301";
    private static final CompletionRequest COMPLETE = new CompletionRequest(ProcessingStatus.COMPLETED,
            ServiceFixture.REGISTRAR, null);

    private final ServiceFixture fx = new ServiceFixture();

    private Filing submit(LocalFilingService service, FilingRequest request, String key) {
        return assertInstanceOf(SubmitResult.Accepted.class, service.submit(request, new IdempotencyKey(key)))
                .stored();
    }

    private CompletionResult complete(LocalFilingService service, Filing filing, String key) {
        return service.complete(new FilingId(filing.id()), new IdempotencyKey(key), COMPLETE);
    }

    private Filing issued(LocalFilingService service) {
        Filing f = submit(service, ServiceFixture.licenseIssue(), "issue");
        return assertInstanceOf(CompletionResult.Completed.class, complete(service, f, "c-issue")).filing();
    }

    /** REG-030: the register lock comes after the row lock and before every read of the register. */
    @Test
    void theRegisterIsLockedBeforeItsFilingsAndTombstonesAreRead() {
        LocalFilingService service = fx.service();
        Filing f = submit(service, ServiceFixture.licenseIssue(), "k-1");
        fx.stores.calls.clear();

        complete(service, f, "c-1");

        List<String> calls = fx.stores.calls;
        int row = calls.indexOf("findForUpdate");
        int lock = calls.indexOf("lockRegister");
        assertTrue(row >= 0 && row < lock, calls.toString());
        assertTrue(lock < calls.indexOf("tombstones"), calls.toString());
        assertTrue(lock < calls.indexOf("completed"), calls.toString());
    }

    @Test
    void theStoreKeepsTheExactSealedBytesOfEveryFinalStatus() {
        LocalFilingService service = fx.service();
        Filing f = submit(service, ServiceFixture.licenseIssue(), "k-1");

        Filing rejected = assertInstanceOf(CompletionResult.Rejected.class, service.complete(new FilingId(f.id()),
                new IdempotencyKey("c-1"), new CompletionRequest(ProcessingStatus.REJECTED, ServiceFixture.REGISTRAR,
                        "no bill of sale")))
                .filing();

        byte[] sealed = fx.stores.sealed.get(rejected.id());
        assertArrayEquals(Canonical.bytes(rejected), sealed);
        assertEquals(fx.stores.chain.get(0).commitment(),
                Commitment.of(fx.stores.salts.get(rejected.id()), sealed).hex());
    }

    @Test
    void aCorrectionOfACompletedFilingCompletesAndOneOfAnUnknownFilingIsRejected() {
        LocalFilingService service = fx.service();
        Filing issue = issued(service);
        Filing ok = submit(service, ServiceFixture.request("filing-correction", FilingCategory.CORRECTION,
                issue.effectiveAt()).corrects(issue.id()).changes(issue.changes()).build(), "k-2");
        Filing bad = submit(service, ServiceFixture.request("filing-correction", FilingCategory.CORRECTION,
                issue.effectiveAt()).corrects("019a1b2c-3d4e-7f05-8a05-0000000009ff").build(), "k-3");

        Filing corrected = assertInstanceOf(CompletionResult.Completed.class, complete(service, ok, "c-2")).filing();
        CompletionResult.Rejected rejected = assertInstanceOf(CompletionResult.Rejected.class,
                complete(service, bad, "c-3"));

        assertEquals(2L, corrected.sequence());
        assertTrue(rejected.reason().contains("not found"), rejected.reason());
        assertEquals(3L, rejected.filing().sequence());
    }

    @Test
    void aDestructionReplacesTheFilingByItsTombstoneAndReportsDestroyedRows() {
        LocalFilingService service = fx.service();
        Filing issue = issued(service);
        Filing order = submit(service, ServiceFixture.request("destruction-order", FilingCategory.DESTRUCTION,
                Instant.parse("2026-06-12T16:00:00Z")).destroys(List.of(issue.id())).build(), "k-2");

        Filing done = assertInstanceOf(CompletionResult.Completed.class, complete(service, order, "c-2")).filing();

        assertEquals(2L, done.sequence());
        assertFalse(fx.stores.filings.containsKey(issue.id()), "content destroyed");
        assertNull(fx.stores.salts.get(issue.id()), "salt destroyed");
        assertEquals(issue.id(), fx.stores.tombstones.get(0).filingId());
        assertEquals(fx.stores.chain.get(0).commitment(), fx.stores.tombstones.get(0).commitment());
        assertEquals(2, fx.stores.chain.size(), "the chain keeps the destroyed entry");
        assertTrue(fx.stores.versions.get(ServiceFixture.REGISTER).stream().allMatch(v -> v.row() == null));
        StateChangedEvent changed = (StateChangedEvent) fx.fired.get(fx.fired.size() - 1);
        assertTrue(changed.rows().stream().allMatch(r -> r.change() == RowChange.Change.DESTROYED));
        assertEquals(3, changed.rows().size());
    }

    @Test
    void aDestructionOfTwoFilingsThatOpenedTheSameRowsReportsEachRowOnce() {
        LocalFilingService service = fx.service();
        Filing issue = issued(service);
        Filing correction = submit(service, ServiceFixture.request("filing-correction", FilingCategory.CORRECTION,
                issue.effectiveAt()).corrects(issue.id()).changes(issue.changes()).build(), "k-2");
        assertInstanceOf(CompletionResult.Completed.class, complete(service, correction, "c-2"));
        Filing order = submit(service, ServiceFixture.request("destruction-order", FilingCategory.DESTRUCTION,
                Instant.parse("2026-06-12T16:00:00Z")).destroys(List.of(issue.id(), correction.id())).build(), "k-3");

        assertInstanceOf(CompletionResult.Completed.class, complete(service, order, "c-3"));

        StateChangedEvent changed = (StateChangedEvent) fx.fired.get(fx.fired.size() - 1);
        assertEquals(3, changed.rows().size(), changed.rows()::toString);
        assertEquals(3, changed.rows().stream().map(r -> r.kind() + "/" + r.entityId()).distinct().count());
    }

    @Test
    void aTransferPastItsDeadlineIsMissedAndABarredOneIsRejected() {
        LocalFilingService service = fx.service();
        issued(service);
        String transfer = """
                {"ends": [{"kind": "owner-group", "entityId": "%s"}],
                 "opens": {"ownerGroups": [{"id": "019a1b2c-3d4e-7f03-8a03-000000000302",
                   "assetId": "019a1b2c-3d4e-7f02-8a02-000000000201", "tenancy": "sole",
                   "interest": {"numerator": 1, "denominator": 1},
                   "members": [{"partyId": "019a1b2c-3d4e-7f01-8a01-000000000102"}]}]}}
                """.formatted(OWNER_GROUP);
        fx.clock.set(Instant.parse("2026-08-20T14:00:00Z"));
        Filing late = submit(service, ServiceFixture.request("ownership-transfer", FilingCategory.CHANGE,
                Instant.parse("2026-07-01T16:00:00Z")).changes(ServiceFixture.changes(transfer)).build(), "k-2");

        Filing done = assertInstanceOf(CompletionResult.Completed.class, complete(service, late, "c-2")).filing();
        assertEquals(DeadlineStatus.MISSED, done.deadlineStatus());

        ServiceFixture barredFx = new ServiceFixture();
        barredFx.catalog = barred();
        LocalFilingService barredService = barredFx.service();
        Filing first = submit(barredService, ServiceFixture.licenseIssue(), "issue");
        complete(barredService, first, "c-issue");
        barredFx.clock.set(Instant.parse("2026-08-20T14:00:00Z"));
        Filing tooLate = submit(barredService, ServiceFixture.request("ownership-transfer", FilingCategory.CHANGE,
                Instant.parse("2026-07-01T16:00:00Z")).changes(ServiceFixture.changes(transfer)).build(), "k-2");
        CompletionResult.Rejected r = assertInstanceOf(CompletionResult.Rejected.class,
                complete(barredService, tooLate, "c-2"));
        assertTrue(r.reason().contains("deadline"), r.reason());
    }

    @Test
    void aFilingTypeThatMayNotEndARowIsRejected() {
        LocalFilingService service = fx.service();
        issued(service);
        Filing f = submit(service, ServiceFixture.request("license-issue", FilingCategory.CHANGE,
                Instant.parse("2026-06-11T16:00:00Z")).changes(
                        ServiceFixture.changes(
                                "{\"ends\": [{\"kind\": \"entitlement\", \"entityId\": \"" + ENTITLEMENT + "\"}]}"))
                .build(), "k-2");

        CompletionResult.Rejected r = assertInstanceOf(CompletionResult.Rejected.class, complete(service, f, "c-2"));

        assertTrue(r.reason().contains("may not end entitlement"), r.reason());
    }

    /** A referred decision leaves the filing open and the key free, so the same key completes it later. */
    @Test
    void aReferredDecisionLeavesTheFilingOpenAndTheKeyReusable() {
        fx.decisions = request -> new DecisionResult.Referred("019a1b2c-3d4e-7f06-8a06-0000000009fe");
        LocalFilingService service = fx.service();
        Filing f = submit(service, ServiceFixture.licenseIssue(), "k-1");

        CompletionResult.Refused refused = assertInstanceOf(CompletionResult.Refused.class, complete(service, f, "c-1"));
        assertEquals(RefusalReason.INVALID_TRANSITION, refused.reason());
        assertEquals(ProcessingStatus.RECEIVED, fx.stores.filings.get(f.id()).processingStatus());
        assertTrue(fx.stores.chain.isEmpty());
        assertTrue(fx.stores.key(LocalFilingService.COMPLETE, f.id(), "c-1").isEmpty(), "the key stays free");

        fx.decisions = request -> new DecisionResult.Decided("019a1b2c-3d4e-7f06-8a06-0000000009fd", "granted");
        assertInstanceOf(CompletionResult.Completed.class, complete(service, f, "c-1"));
    }

    /** A retry with the same key that waited on the row lock replays the first answer instead of a conflict. */
    @Test
    void aSameKeyRetryThatWaitedOnTheRowReplaysTheResult() {
        LocalFilingService service = fx.service();
        Filing f = submit(service, ServiceFixture.licenseIssue(), "k-1");
        List<CompletionResult> first = new ArrayList<>();
        fx.stores.onFindForUpdate = () -> first.add(complete(service, f, "c-1"));

        CompletionResult retry = complete(service, f, "c-1");

        Filing done = assertInstanceOf(CompletionResult.Completed.class, first.get(0)).filing();
        assertEquals(done, assertInstanceOf(CompletionResult.Completed.class, retry).filing());
        assertEquals(1, fx.stores.chain.size());
    }

    /** The shipped profile with the transfer deadline made barring, for the test of a barred late filing. */
    private static RegistryCatalog barred() {
        LoadedProfiles p = ProfileLoader.loadDefaults();
        List<RegisterDeclaration> registers = new ArrayList<>();
        for (RegisterDeclaration r : p.registers()) {
            List<Deadline> deadlines = r.deadlines().stream().map(d -> new Deadline(d.filingType(), d.within(),
                    d.countFrom(), d.validity(), true, d.sourceId())).toList();
            registers.add(new RegisterDeclaration(r.code(), r.title(), r.pack(), r.legalInstruments(), r.legalEffect(),
                    r.legalEffectSources(), r.publicityRegime(), r.publicitySources(), r.sealProfile(), r.timeZone(),
                    r.tenancies(), r.externalRightsRegisters(), r.fieldPolicies(), r.accessPolicies(),
                    r.searchModes(), r.retentionClasses(), r.terms(), deadlines, r.scheduledExpiries()));
        }
        return new RegistryCatalog(new LoadedProfiles(p.defaults(), p.profiles(), registers, p.skippedRegisters()),
                Map.of("pleasure-craft", PackLoader.loadDefault("pleasure-craft")), List.of(ServiceFixture.REGISTER),
                "/registry", "registry.example.org");
    }
}
