// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.time.Period;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code Deadline} of the registry model, version 0.2.0.
 *
 * @param filingType the slot {@code filingType}, of LinkML type {@code CodeValue}, required
 * @param within the slot {@code within}, of LinkML type {@code Duration}, required
 * @param countFrom the slot {@code countFrom}, of LinkML enumeration {@code CountFrom}
 * @param validity the slot {@code validity}, of LinkML class {@code DateInterval}, required
 * @param lateFilingBarred the slot {@code lateFilingBarred}, of LinkML type {@code boolean}, required
 * @param sourceId the slot {@code sourceId}, of LinkML type {@code CodeValue}, required
 */
public record Deadline(String filingType, Period within, CountFrom countFrom, DateInterval validity, boolean lateFilingBarred,
        String sourceId) {

    /**
     * Creates the record: a missing required value is rejected.
     */
    public Deadline {
        Objects.requireNonNull(filingType, "filingType");
        Objects.requireNonNull(within, "within");
        Objects.requireNonNull(validity, "validity");
        Objects.requireNonNull(sourceId, "sourceId");
    }
}
