// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.fpsot.psc.registry.api.CompletionRequest;
import org.fpsot.psc.registry.api.ExtractRequest;
import org.fpsot.psc.registry.api.FilingId;
import org.fpsot.psc.registry.api.IdempotencyKey;
import org.fpsot.psc.registry.api.ProblemMembers;
import org.fpsot.psc.registry.api.ProblemTypes;
import org.fpsot.psc.registry.api.RegisterCode;
import org.fpsot.psc.registry.api.RegistryProblemException;
import org.fpsot.psc.registry.api.SearchRequest;
import org.fpsot.psc.registry.api.SubmitResult;
import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.ProcessingStatus;
import org.fpsot.psc.registry.model.VisibilityClass;
import org.junit.jupiter.api.Test;

/** The embedded service throws the exceptions of the port that the remote adapter throws too (CAP-501). */
class ModeEqualityTest {

    private static final IdempotencyKey KEY = new IdempotencyKey("k-x");
    private static final RegisterCode UNKNOWN = new RegisterCode("no-such-register");

    private final ServiceFixture fx = new ServiceFixture();
    private final LocalFilingService service = fx.service();

    private static RegistryProblemException problem(org.junit.jupiter.api.function.Executable call) {
        return assertThrows(RegistryProblemException.class, call);
    }

    @Test
    void anUnknownRegisterIsANotFoundProblem() {
        Instant at = Instant.parse("2026-06-10T14:00:00Z");
        for (RegistryProblemException e : List.of(
                problem(() -> service.chain(UNKNOWN)),
                problem(() -> service.snapshot(UNKNOWN, at, at)),
                problem(() -> service.search(new SearchRequest(UNKNOWN.value(), "by-hull", Map.of("x", "y"), null),
                        KEY)),
                problem(() -> service.extract(new ExtractRequest(UNKNOWN.value(), "certified-extract",
                        List.of(new org.fpsot.psc.registry.model.RowReference(
                                org.fpsot.psc.registry.model.RowKind.ASSET,
                                "019a1b2c-3d4e-7f02-8a02-000000000201")),
                        VisibilityClass.AGENCY, "p", at, at), KEY)))) {
            assertEquals(404, e.status());
            assertEquals(ProblemTypes.NOT_FOUND, e.type());
        }
    }

    private Filing submitted() {
        return assertInstanceOf(SubmitResult.Accepted.class,
                service.submit(ServiceFixture.licenseIssue(), new IdempotencyKey("s-1"))).stored();
    }

    @Test
    void aKeyReusedWithAnotherCompletionIsA422NamingTheFiling() {
        Filing f = submitted();
        service.complete(new FilingId(f.id()), KEY,
                new CompletionRequest(ProcessingStatus.COMPLETED, ServiceFixture.REGISTRAR, null));
        RegistryProblemException e = problem(() -> service.complete(new FilingId(f.id()), KEY,
                new CompletionRequest(ProcessingStatus.REJECTED, ServiceFixture.REGISTRAR, "changed my mind")));
        assertEquals(422, e.status());
        assertEquals(ProblemTypes.IDEMPOTENCY_KEY_REUSED, e.type());
        assertEquals(Map.of(ProblemMembers.FIRST_FILING_ID, f.id()), e.members());
    }

    @Test
    void aKeyInFlightIsA409NamingTheFiling() {
        Filing f = submitted();
        fx.stores.reserve(new FilingStore.KeyRecord(LocalFilingService.COMPLETE, f.id(), KEY.value(), "digest",
                f.id(), false, ServiceFixture.SUBMITTED));
        RegistryProblemException e = problem(() -> service.complete(new FilingId(f.id()), KEY,
                new CompletionRequest(ProcessingStatus.COMPLETED, ServiceFixture.REGISTRAR, null)));
        assertEquals(409, e.status());
        assertEquals(ProblemTypes.IDEMPOTENCY_KEY_IN_USE, e.type());
        assertEquals(Map.of(ProblemMembers.FIRST_FILING_ID, f.id()), e.members());
    }
}
