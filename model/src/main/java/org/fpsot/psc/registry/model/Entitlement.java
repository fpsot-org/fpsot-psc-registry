// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code Entitlement} of the registry model, version 0.2.0.
 *
 * @param id the slot {@code id}, of LinkML type {@code Uuid}, required
 * @param createdAt the slot {@code createdAt}, of LinkML type {@code Instant}
 * @param updatedAt the slot {@code updatedAt}, of LinkML type {@code Instant}
 * @param extensions the slot {@code extensions}, of LinkML class {@code Extensions}
 * @param createdByFiling the slot {@code createdByFiling}, of LinkML type {@code Uuid}
 * @param endedByFiling the slot {@code endedByFiling}, of LinkML type {@code Uuid}
 * @param validFrom the slot {@code validFrom}, of LinkML type {@code Instant}
 * @param validTo the slot {@code validTo}, of LinkML type {@code Instant}
 * @param entitlementClass the slot {@code entitlementClass}, of LinkML type {@code CodeValue}, required
 * @param number the slot {@code number}, of LinkML class {@code AssetIdentifier}, required
 * @param validity the slot {@code validity}, of LinkML class {@code DateInterval}, required
 * @param lifecycleState the slot {@code lifecycleState}, of LinkML type {@code CodeValue}, required
 * @param state the slot {@code state}, of LinkML type {@code CodeValue}
 * @param parties the slot {@code parties}, of LinkML class {@code EntitlementParty}, a list that is never null
 * @param assetIds the slot {@code assetIds}, of LinkML type {@code Uuid}, a list that is never null
 * @param conditions the slot {@code conditions}, of LinkML class {@code Condition}, a list that is never null
 */
public record Entitlement(String id, Instant createdAt, Instant updatedAt, Extensions extensions, String createdByFiling,
        String endedByFiling, Instant validFrom, Instant validTo, String entitlementClass, AssetIdentifier number,
        DateInterval validity, String lifecycleState, String state, List<EntitlementParty> parties, List<String> assetIds,
        List<Condition> conditions) implements Entity, HistoryRow {

    /**
     * Creates the record: a missing required value is rejected and a missing list becomes an empty list.
     */
    public Entitlement {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(entitlementClass, "entitlementClass");
        Objects.requireNonNull(number, "number");
        Objects.requireNonNull(validity, "validity");
        Objects.requireNonNull(lifecycleState, "lifecycleState");
        parties = parties == null ? List.of() : List.copyOf(parties);
        assetIds = assetIds == null ? List.of() : List.copyOf(assetIds);
        conditions = conditions == null ? List.of() : List.copyOf(conditions);
    }
}
