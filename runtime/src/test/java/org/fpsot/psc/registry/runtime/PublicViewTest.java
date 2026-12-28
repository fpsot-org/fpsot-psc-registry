// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;

import org.fpsot.psc.registry.api.CompletionRequest;
import org.fpsot.psc.registry.api.ExtractRequest;
import org.fpsot.psc.registry.api.FilingId;
import org.fpsot.psc.registry.api.IdempotencyKey;
import org.fpsot.psc.registry.api.SubmitResult;
import org.fpsot.psc.registry.model.Extract;
import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.Omission;
import org.fpsot.psc.registry.model.ProcessingStatus;
import org.fpsot.psc.registry.model.RowKind;
import org.fpsot.psc.registry.model.RowReference;
import org.fpsot.psc.registry.model.VisibilityClass;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The public view of a closed register neither confirms nor denies a record (REG-012): it names no subject, shows no
 * field and no last filing, and lists each omitted field with its reason (REG-073).
 */
class PublicViewTest {

    private final ServiceFixture fx = new ServiceFixture();
    private LocalFilingService service;

    @BeforeEach
    void completeALicense() {
        service = fx.service();
        Filing received = ((SubmitResult.Accepted) service.submit(ServiceFixture.licenseIssue(),
                new IdempotencyKey("k-1"))).stored();
        fx.clock.set(Instant.parse("2026-06-10T16:00:00Z"));
        service.complete(new FilingId(received.id()), new IdempotencyKey("c-1"),
                new CompletionRequest(ProcessingStatus.COMPLETED, ServiceFixture.REGISTRAR, null));
        fx.clock.set(Instant.parse("2026-08-10T15:00:00Z"));
    }

    @Test
    void thePublicViewOfAClosedRegisterNeitherConfirmsNorDenies() {
        Extract x = service.extract(new ExtractRequest(ServiceFixture.REGISTER, "public-view", List.of(),
                VisibilityClass.PUBLIC, null, null, null), new IdempotencyKey("x-1"));
        assertTrue(x.subjects().isEmpty());
        assertTrue(x.fields().isEmpty());
        assertNull(x.lastFilingId());
        assertEquals(1L, x.lastFilingSequence());
        assertFalse(x.omissions().isEmpty());
        assertTrue(x.omissions().stream().map(Omission::path).toList().contains("Entitlement.number.value"),
                x.omissions()::toString);
        assertTrue(x.omissions().stream().allMatch(o -> o.reason() != null));
    }

    @Test
    void namedSubjectsLeaveThePublicViewOfAClosedRegisterUnchanged() {
        Extract x = service.extract(new ExtractRequest(ServiceFixture.REGISTER, "public-view",
                List.of(new RowReference(RowKind.ENTITLEMENT, "019a1b2c-3d4e-7f04-8a04-000000000401")),
                VisibilityClass.PUBLIC, null, null, null), new IdempotencyKey("x-2"));
        assertTrue(x.subjects().isEmpty());
        assertTrue(x.fields().isEmpty());
        assertNull(x.lastFilingId());
    }

    @Test
    void theAgencyViewStillNamesItsSubjects() {
        Extract x = service.extract(new ExtractRequest(ServiceFixture.REGISTER, "certified-extract",
                List.of(new RowReference(RowKind.ENTITLEMENT, "019a1b2c-3d4e-7f04-8a04-000000000401")),
                VisibilityClass.AGENCY, "enforcement-officers", null, null), new IdempotencyKey("x-3"));
        assertEquals(1, x.subjects().size());
        assertFalse(x.fields().isEmpty());
        assertEquals(received(), x.lastFilingId());
    }

    private String received() {
        return fx.stores.chain.get(0).filingId();
    }
}
