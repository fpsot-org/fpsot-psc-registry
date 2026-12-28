// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.notice.runtime;

import java.time.Instant;
import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import org.fpsot.psc.registry.api.FilingId;
import org.fpsot.psc.registry.api.FilingService;
import org.fpsot.psc.registry.api.FilingView;
import org.fpsot.psc.registry.api.RegisterCode;
import org.fpsot.psc.registry.model.ChainEntry;

/**
 * Counts the filings of a register completed in a period, through the filing service port of the registry.
 *
 * <p>
 * It reads the chain, then each filing or its tombstone. The same code runs whether the port is embedded or remote
 * (CAP-501).
 */
@ApplicationScoped
public class PeriodCounter {

    private final FilingService filings;

    @Inject
    PeriodCounter(FilingService filings) {
        this.filings = filings;
    }

    /**
     * Counts the filings of a register whose completion falls in a period.
     *
     * @param registerCode the register
     * @param from the start of the period, included
     * @param to the end of the period, excluded
     * @return the number of filings
     */
    public int count(String registerCode, Instant from, Instant to) {
        int count = 0;
        for (ChainEntry entry : filings.chain(new RegisterCode(registerCode))) {
            Optional<Instant> completedAt = filings.filing(new FilingId(entry.filingId())).map(PeriodCounter::completedAt);
            if (completedAt.isPresent() && !completedAt.get().isBefore(from) && completedAt.get().isBefore(to)) {
                count++;
            }
        }
        return count;
    }

    private static Instant completedAt(FilingView view) {
        return switch (view) {
            case FilingView.Present present -> present.filing().completedAt();
            case FilingView.Destroyed destroyed -> destroyed.tombstone().completedAt();
        };
    }
}
