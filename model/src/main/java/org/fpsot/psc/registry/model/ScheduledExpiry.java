// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code ScheduledExpiry} of the registry model, version 0.2.0.
 *
 * @param entitlementClass the slot {@code entitlementClass}, of LinkML type {@code CodeValue}, required
 * @param issuedWithin the slot {@code issuedWithin}, of LinkML class {@code DateInterval}, required
 * @param endsOn the slot {@code endsOn}, of LinkML type {@code CalendarDate}, required
 * @param sourceId the slot {@code sourceId}, of LinkML type {@code CodeValue}, required
 */
public record ScheduledExpiry(String entitlementClass, DateInterval issuedWithin, LocalDate endsOn, String sourceId) {

    /**
     * Creates the record: a missing required value is rejected.
     */
    public ScheduledExpiry {
        Objects.requireNonNull(entitlementClass, "entitlementClass");
        Objects.requireNonNull(issuedWithin, "issuedWithin");
        Objects.requireNonNull(endsOn, "endsOn");
        Objects.requireNonNull(sourceId, "sourceId");
    }
}
