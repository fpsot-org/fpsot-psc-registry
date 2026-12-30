// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.time.Period;
import java.util.List;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code AccessPolicy} of the registry model, version 0.2.0.
 *
 * @param code the slot {@code code}, of LinkML type {@code CodeValue}, required
 * @param recipientCategory the slot {@code recipientCategory}, of LinkML type {@code CodeValue}, required
 * @param purpose the slot {@code purpose}, of LinkML type {@code CodeValue}, required
 * @param grants the slot {@code grants}, of LinkML enumeration {@code VisibilityClass}, required
 * @param legalBasisSourceIds the slot {@code legalBasisSourceIds}, of LinkML type {@code CodeValue}, a list that is never null
 * @param expiry the slot {@code expiry}, of LinkML type {@code Duration}
 * @param viaEntitlementClass the slot {@code viaEntitlementClass}, of LinkML type {@code CodeValue}
 * @param loggingDuty the slot {@code loggingDuty}, of LinkML type {@code boolean}, required
 */
public record AccessPolicy(String code, String recipientCategory, String purpose, VisibilityClass grants,
        List<String> legalBasisSourceIds, Period expiry, String viaEntitlementClass, boolean loggingDuty) {

    /**
     * Creates the record: a missing required value is rejected and a missing list becomes an empty list.
     */
    public AccessPolicy {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(recipientCategory, "recipientCategory");
        Objects.requireNonNull(purpose, "purpose");
        Objects.requireNonNull(grants, "grants");
        legalBasisSourceIds = legalBasisSourceIds == null ? List.of() : List.copyOf(legalBasisSourceIds);
    }
}
