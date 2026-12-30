// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code OwnerGroup} of the registry model, version 0.2.0.
 *
 * @param id the slot {@code id}, of LinkML type {@code Uuid}, required
 * @param createdAt the slot {@code createdAt}, of LinkML type {@code Instant}
 * @param updatedAt the slot {@code updatedAt}, of LinkML type {@code Instant}
 * @param extensions the slot {@code extensions}, of LinkML class {@code Extensions}
 * @param createdByFiling the slot {@code createdByFiling}, of LinkML type {@code Uuid}
 * @param endedByFiling the slot {@code endedByFiling}, of LinkML type {@code Uuid}
 * @param validFrom the slot {@code validFrom}, of LinkML type {@code Instant}
 * @param validTo the slot {@code validTo}, of LinkML type {@code Instant}
 * @param assetId the slot {@code assetId}, of LinkML type {@code Uuid}, required
 * @param tenancy the slot {@code tenancy}, of LinkML type {@code CodeValue}, required
 * @param interest the slot {@code interest}, of LinkML class {@code Fraction}, required
 * @param members the slot {@code members}, of LinkML class {@code OwnerGroupMember}, a list that is never null
 */
public record OwnerGroup(String id, Instant createdAt, Instant updatedAt, Extensions extensions, String createdByFiling,
        String endedByFiling, Instant validFrom, Instant validTo, String assetId, String tenancy, Fraction interest,
        List<OwnerGroupMember> members) implements Entity, HistoryRow {

    /**
     * Creates the record: a missing required value is rejected and a missing list becomes an empty list.
     */
    public OwnerGroup {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(assetId, "assetId");
        Objects.requireNonNull(tenancy, "tenancy");
        Objects.requireNonNull(interest, "interest");
        members = members == null ? List.of() : List.copyOf(members);
    }
}
