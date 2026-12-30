// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.time.Period;
import java.util.List;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code RetentionClass} of the registry model, version 0.2.0.
 *
 * @param code the slot {@code code}, of LinkML type {@code CodeValue}, required
 * @param appliesTo the slot {@code appliesTo}, of LinkML enumeration {@code RetentionTarget}, required
 * @param types the slot {@code types}, of LinkML type {@code CodeValue}, a list that is never null
 * @param period the slot {@code period}, of LinkML type {@code Duration}
 * @param trigger the slot {@code trigger}, of LinkML type {@code CodeValue}, required
 * @param scheduleRule the slot {@code scheduleRule}, of LinkML type {@code string}, required
 * @param sourceId the slot {@code sourceId}, of LinkML type {@code CodeValue}, required
 */
public record RetentionClass(String code, RetentionTarget appliesTo, List<String> types, Period period, String trigger,
        String scheduleRule, String sourceId) {

    /**
     * Creates the record: a missing required value is rejected and a missing list becomes an empty list.
     */
    public RetentionClass {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(appliesTo, "appliesTo");
        Objects.requireNonNull(trigger, "trigger");
        Objects.requireNonNull(scheduleRule, "scheduleRule");
        Objects.requireNonNull(sourceId, "sourceId");
        types = types == null ? List.of() : List.copyOf(types);
    }
}
