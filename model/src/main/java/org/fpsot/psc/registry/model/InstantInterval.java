// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.time.Instant;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code InstantInterval} of the data types model, version 0.2.0.
 *
 * @param start the slot {@code start}, of LinkML type {@code Instant}, required
 * @param end the slot {@code end}, of LinkML type {@code Instant}
 */
public record InstantInterval(Instant start, Instant end) {

    /**
     * Creates the record: a missing required value is rejected.
     */
    public InstantInterval {
        Objects.requireNonNull(start, "start");
    }
}
