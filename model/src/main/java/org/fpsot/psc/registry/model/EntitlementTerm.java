// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.time.Period;
import java.util.List;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code EntitlementTerm} of the registry model, version 0.2.0.
 *
 * @param entitlementClass the slot {@code entitlementClass}, of LinkML type {@code CodeValue}, required
 * @param startsWith the slot {@code startsWith}, of LinkML type {@code CodeValue}, a list that is never null
 * @param countFrom the slot {@code countFrom}, of LinkML enumeration {@code CountFrom}
 * @param term the slot {@code term}, of LinkML type {@code Duration}, required
 * @param validity the slot {@code validity}, of LinkML class {@code DateInterval}, required
 * @param sourceId the slot {@code sourceId}, of LinkML type {@code CodeValue}, required
 */
public record EntitlementTerm(String entitlementClass, List<String> startsWith, CountFrom countFrom, Period term,
        DateInterval validity, String sourceId) {

    /**
     * Creates the record: a missing required value is rejected and a missing list becomes an empty list.
     */
    public EntitlementTerm {
        Objects.requireNonNull(entitlementClass, "entitlementClass");
        Objects.requireNonNull(term, "term");
        Objects.requireNonNull(validity, "validity");
        Objects.requireNonNull(sourceId, "sourceId");
        startsWith = startsWith == null ? List.of() : List.copyOf(startsWith);
    }
}
