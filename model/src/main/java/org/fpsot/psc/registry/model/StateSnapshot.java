// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code StateSnapshot} of the registry model, version 0.2.0.
 *
 * @param registerCode the slot {@code registerCode}, of LinkML type {@code CodeValue}, required
 * @param validAt the slot {@code validAt}, of LinkML type {@code Instant}, required
 * @param recordedAt the slot {@code recordedAt}, of LinkML type {@code Instant}, required
 * @param lastFilingSequence the slot {@code lastFilingSequence}, of LinkML type {@code integer}, required
 * @param assets the slot {@code assets}, of LinkML class {@code Asset}, a list that is never null
 * @param ownerGroups the slot {@code ownerGroups}, of LinkML class {@code OwnerGroup}, a list that is never null
 * @param entitlements the slot {@code entitlements}, of LinkML class {@code Entitlement}, a list that is never null
 * @param encumbrances the slot {@code encumbrances}, of LinkML class {@code Encumbrance}, a list that is never null
 * @param destroyedRows the slot {@code destroyedRows}, of LinkML class {@code DestroyedRow}, a list that is never null
 */
public record StateSnapshot(String registerCode, Instant validAt, Instant recordedAt, long lastFilingSequence,
        List<Asset> assets, List<OwnerGroup> ownerGroups, List<Entitlement> entitlements, List<Encumbrance> encumbrances,
        List<DestroyedRow> destroyedRows) {

    /**
     * Creates the record: a missing required value is rejected and a missing list becomes an empty list.
     */
    public StateSnapshot {
        Objects.requireNonNull(registerCode, "registerCode");
        Objects.requireNonNull(validAt, "validAt");
        Objects.requireNonNull(recordedAt, "recordedAt");
        assets = assets == null ? List.of() : List.copyOf(assets);
        ownerGroups = ownerGroups == null ? List.of() : List.copyOf(ownerGroups);
        entitlements = entitlements == null ? List.of() : List.copyOf(entitlements);
        encumbrances = encumbrances == null ? List.of() : List.copyOf(encumbrances);
        destroyedRows = destroyedRows == null ? List.of() : List.copyOf(destroyedRows);
    }
}
