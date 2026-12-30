// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.List;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code SearchMode} of the registry model, version 0.2.0.
 *
 * @param code the slot {@code code}, of LinkML type {@code CodeValue}, required
 * @param keys the slot {@code keys}, of LinkML type {@code CodeValue}, a list that is never null
 * @param matching the slot {@code matching}, of LinkML enumeration {@code MatchingRule}, required
 * @param algorithm the slot {@code algorithm}, of LinkML type {@code string}
 * @param openTo the slot {@code openTo}, of LinkML enumeration {@code VisibilityClass}, a list that is never null
 * @param validity the slot {@code validity}, of LinkML class {@code DateInterval}
 * @param sourceId the slot {@code sourceId}, of LinkML type {@code CodeValue}
 */
public record SearchMode(String code, List<String> keys, MatchingRule matching, String algorithm, List<VisibilityClass> openTo,
        DateInterval validity, String sourceId) {

    /**
     * Creates the record: a missing required value is rejected and a missing list becomes an empty list.
     */
    public SearchMode {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(matching, "matching");
        keys = keys == null ? List.of() : List.copyOf(keys);
        openTo = openTo == null ? List.of() : List.copyOf(openTo);
    }
}
