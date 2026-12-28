// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code Encumbrance} of the registry model, version 0.2.0.
 *
 * @param id the slot {@code id}, of LinkML type {@code Uuid}, required
 * @param createdAt the slot {@code createdAt}, of LinkML type {@code Instant}
 * @param updatedAt the slot {@code updatedAt}, of LinkML type {@code Instant}
 * @param extensions the slot {@code extensions}, of LinkML class {@code Extensions}
 * @param createdByFiling the slot {@code createdByFiling}, of LinkML type {@code Uuid}
 * @param endedByFiling the slot {@code endedByFiling}, of LinkML type {@code Uuid}
 * @param validFrom the slot {@code validFrom}, of LinkML type {@code Instant}
 * @param validTo the slot {@code validTo}, of LinkML type {@code Instant}
 * @param encumbranceType the slot {@code encumbranceType}, of LinkML type {@code CodeValue}, required
 * @param assetId the slot {@code assetId}, of LinkML type {@code Uuid}
 * @param entitlementId the slot {@code entitlementId}, of LinkML type {@code Uuid}
 * @param parties the slot {@code parties}, of LinkML class {@code EntitlementParty}, a list that is never null
 * @param term the slot {@code term}, of LinkML class {@code DateInterval}
 * @param amount the slot {@code amount}, of LinkML class {@code Money}
 */
public record Encumbrance(String id, Instant createdAt, Instant updatedAt, Extensions extensions, String createdByFiling,
        String endedByFiling, Instant validFrom, Instant validTo, String encumbranceType, String assetId, String entitlementId,
        List<EntitlementParty> parties, DateInterval term, Money amount) implements Entity, HistoryRow {

    /**
     * Creates the record: a missing required value is rejected and a missing list becomes an empty list.
     */
    public Encumbrance {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(encumbranceType, "encumbranceType");
        parties = parties == null ? List.of() : List.copyOf(parties);
    }
}
