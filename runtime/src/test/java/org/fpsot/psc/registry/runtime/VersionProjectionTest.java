// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.fpsot.psc.registry.api.CompletionRequest;
import org.fpsot.psc.registry.api.CompletionResult;
import org.fpsot.psc.registry.api.FilingId;
import org.fpsot.psc.registry.api.FilingRequest;
import org.fpsot.psc.registry.api.IdempotencyKey;
import org.fpsot.psc.registry.api.SubmitResult;
import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.FilingCategory;
import org.fpsot.psc.registry.model.ProcessingStatus;
import org.fpsot.psc.registry.model.RegisterDeclaration;
import org.fpsot.psc.registry.rules.Replay;
import org.fpsot.psc.registry.rules.RowVersion;
import org.junit.jupiter.api.Test;

/**
 * I3 of the review, REG-043: a completion writes only the versions that it opens or closes, at its completion instant,
 * and the current versions always equal the replay.
 */
class VersionProjectionTest {

    private final ServiceFixture fx = new ServiceFixture();
    private final LocalFilingService service = fx.service();

    private Filing completed(FilingRequest request, String key, Instant at) {
        Filing f = assertInstanceOf(SubmitResult.Accepted.class, service.submit(request, new IdempotencyKey(key)))
                .stored();
        fx.clock.set(at);
        return assertInstanceOf(CompletionResult.Completed.class, service.complete(new FilingId(f.id()),
                new IdempotencyKey("c-" + key), new CompletionRequest(ProcessingStatus.COMPLETED, null))).filing();
    }

    private List<RowVersion> replayed() {
        RegisterDeclaration reg = fx.catalog.register(ServiceFixture.REGISTER).orElseThrow();
        return new Replay(fx.catalog.pack(reg), fx.catalog.zone(reg))
                .replay(fx.stores.completed(ServiceFixture.REGISTER), fx.stores.tombstones(ServiceFixture.REGISTER))
                .versions(Instant.parse("2100-01-01T00:00:00Z"));
    }

    @Test
    void theCurrentVersionsEqualTheReplayAndKeepTheirRecordTimes() {
        Instant issuedAt = Instant.parse("2026-06-10T16:00:00Z");
        Filing issue = completed(ServiceFixture.licenseIssue(), "issue", issuedAt);
        Instant correctedAt = Instant.parse("2026-06-20T16:00:00Z");
        Filing correction = completed(ServiceFixture.request("filing-correction", FilingCategory.CORRECTION,
                issue.effectiveAt()).corrects(issue.id()).changes(issue.changes()).build(), "fix", correctedAt);
        List<InMemoryStores.StoredVersion> stored = fx.stores.history.get(ServiceFixture.REGISTER);

        Set<RowVersion> current = new HashSet<>();
        stored.stream().filter(s -> s.recordTo == null).forEach(s -> current.add(s.version));
        assertEquals(new HashSet<>(replayed()), current);
        assertEquals(replayed().size(), current.size(), "one current row per version");

        // The versions of the issue were held from its completion until the correction replaced them.
        List<InMemoryStores.StoredVersion> ofIssue = stored.stream()
                .filter(s -> s.version.createdByFiling().equals(issue.id())).toList();
        assertEquals(3, ofIssue.size());
        assertTrue(ofIssue.stream().allMatch(s -> s.recordFrom.equals(issuedAt) && correctedAt.equals(s.recordTo)),
                "record times of the issue");
        assertTrue(stored.stream().filter(s -> s.version.createdByFiling().equals(correction.id()))
                .allMatch(s -> s.recordFrom.equals(correctedAt) && s.recordTo == null), "record times of the fix");
    }
}
