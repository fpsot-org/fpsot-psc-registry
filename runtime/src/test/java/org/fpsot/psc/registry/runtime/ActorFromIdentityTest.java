// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import org.fpsot.psc.registry.api.Actor;
import org.fpsot.psc.registry.api.CompletionRequest;
import org.fpsot.psc.registry.api.CompletionResult;
import org.fpsot.psc.registry.api.ExtractRequest;
import org.fpsot.psc.registry.api.FilingId;
import org.fpsot.psc.registry.api.IdempotencyKey;
import org.fpsot.psc.registry.api.RefusalReason;
import org.fpsot.psc.registry.api.RegistryProblemException;
import org.fpsot.psc.registry.api.SubmitResult;
import org.fpsot.psc.registry.api.WithdrawResult;
import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.ProcessingStatus;
import org.fpsot.psc.registry.model.RowKind;
import org.fpsot.psc.registry.model.RowReference;
import org.fpsot.psc.registry.model.VisibilityClass;
import org.junit.jupiter.api.Test;

/** REG-025, REG-012: the actor and the roles come from the identity of the request, never from the caller. */
class ActorFromIdentityTest {

    private static final Actor CITIZEN = new Actor("EX-citizen", Set.of());
    private static final Actor CLERK = new Actor("EX-clerk", Set.of("clerk"));

    private final ServiceFixture fx = new ServiceFixture();
    private final LocalFilingService service = fx.service();

    private Filing submittedByTheCitizen() {
        fx.actor = CITIZEN;
        return assertInstanceOf(SubmitResult.Accepted.class,
                service.submit(ServiceFixture.licenseIssue(), new IdempotencyKey("k-1"))).stored();
    }

    @Test
    void theFilingRecordsTheActorOfTheIdentity() {
        assertEquals("EX-citizen", submittedByTheCitizen().actorId());
    }

    @Test
    void noIdentityMayNotSubmitCompleteOrWithdraw() {
        Filing f = submittedByTheCitizen();
        fx.actor = null;
        assertEquals(403, assertThrows(RegistryProblemException.class,
                () -> service.submit(ServiceFixture.licenseIssue(), new IdempotencyKey("k-2"))).status());
        assertEquals(RefusalReason.FORBIDDEN, assertInstanceOf(CompletionResult.Refused.class,
                service.complete(new FilingId(f.id()), new IdempotencyKey("c-1"),
                        new CompletionRequest(ProcessingStatus.COMPLETED, null)))
                .reason());
        assertEquals(RefusalReason.FORBIDDEN, assertInstanceOf(WithdrawResult.Refused.class,
                service.withdraw(new FilingId(f.id()), new IdempotencyKey("w-1"))).reason());
        assertTrue(fx.stores.chain.isEmpty());
    }

    @Test
    void anotherActorMayNotWithdrawButTheFilerMay() {
        Filing f = submittedByTheCitizen();
        fx.actor = CLERK;
        assertEquals(RefusalReason.FORBIDDEN, assertInstanceOf(WithdrawResult.Refused.class,
                service.withdraw(new FilingId(f.id()), new IdempotencyKey("w-1"))).reason());
        fx.actor = CITIZEN;
        assertEquals(ProcessingStatus.WITHDRAWN, assertInstanceOf(WithdrawResult.Withdrawn.class,
                service.withdraw(new FilingId(f.id()), new IdempotencyKey("w-2"))).filing().processingStatus());
    }

    @Test
    void aViewAboveThePublicOneNeedsTheEngine() {
        ExtractRequest agency = new ExtractRequest(ServiceFixture.REGISTER, "certified-extract",
                List.of(new RowReference(RowKind.ASSET, "019a1b2c-3d4e-7f02-8a02-000000000201")),
                VisibilityClass.AGENCY, "enforcement-officers", null, null);
        fx.actor = CLERK;
        RegistryProblemException e = assertThrows(RegistryProblemException.class,
                () -> service.extract(agency, new IdempotencyKey("x-1")));
        assertEquals(403, e.status());
        assertTrue(fx.stores.extracts.isEmpty());
        ExtractRequest publicView = new ExtractRequest(ServiceFixture.REGISTER, "public-view", List.of(),
                VisibilityClass.PUBLIC, null, null, null);
        assertEquals(VisibilityClass.PUBLIC, service.extract(publicView, new IdempotencyKey("x-2")).view());
        fx.actor = ServiceFixture.REGISTRAR;
        assertEquals(VisibilityClass.AGENCY, service.extract(agency, new IdempotencyKey("x-3")).view());
    }
}
