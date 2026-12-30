// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.ZoneOffset;

import org.fpsot.psc.registry.api.CompletionRequest;
import org.fpsot.psc.registry.api.CompletionResult;
import org.fpsot.psc.registry.api.FilingId;
import org.fpsot.psc.registry.api.IdempotencyKey;
import org.fpsot.psc.registry.api.SubmitResult;
import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.ProcessingStatus;
import org.junit.jupiter.api.Test;

/**
 * I1 of the review, REG-030 and REG-042: the instant of a final status is read once, after the lock of the register, so
 * the completion instants follow the sequence. The seal puts the leaf in the shard of that same instant.
 */
class CompletionInstantTest {

    /** A clock that moves one second at each reading and records each reading among the store calls. */
    static final class RecordingClock extends SettableClock {

        private final InMemoryStores stores;

        RecordingClock(Instant start, InMemoryStores stores) {
            super(start);
            this.stores = stores;
        }

        @Override
        public Instant now() {
            Instant at = super.now();
            set(at.plusSeconds(1));
            stores.calls.add("clock@" + at);
            return at;
        }
    }

    private final ServiceFixture fx = new ServiceFixture();

    @Test
    void theCompletionInstantIsReadUnderTheLockAndSealedInItsYear() {
        // The last second of a year: a reading before the lock and one after it fall in two years.
        fx.clock = new RecordingClock(Instant.parse("2026-12-31T23:59:58Z"), fx.stores);
        LocalFilingService service = fx.service();
        Filing f = assertInstanceOf(SubmitResult.Accepted.class,
                service.submit(ServiceFixture.licenseIssue(), new IdempotencyKey("k-1"))).stored();
        fx.stores.calls.clear();

        Filing done = assertInstanceOf(CompletionResult.Completed.class, service.complete(new FilingId(f.id()),
                new IdempotencyKey("c-1"), new CompletionRequest(ProcessingStatus.COMPLETED, null))).filing();

        int lock = fx.stores.calls.indexOf("lockRegister");
        int read = fx.stores.calls.indexOf("clock@" + done.completedAt());
        assertTrue(lock >= 0 && read > lock, fx.stores.calls::toString);
        int year = done.completedAt().atZone(ZoneOffset.UTC).getYear();
        assertEquals(2027, year, fx.stores.calls::toString);
        assertEquals(1, fx.stores.leaves.size(), fx.stores.leaves::toString);
        String shard = fx.stores.leaves.keySet().iterator().next();
        assertTrue(shard.endsWith("-" + year), shard);
    }
}
