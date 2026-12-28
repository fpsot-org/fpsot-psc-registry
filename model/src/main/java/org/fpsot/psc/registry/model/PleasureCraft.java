// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code PleasureCraft} of the pleasure craft model, version 0.1.0.
 *
 * @param id the slot {@code id}, of LinkML type {@code Uuid}, required
 * @param createdAt the slot {@code createdAt}, of LinkML type {@code Instant}
 * @param updatedAt the slot {@code updatedAt}, of LinkML type {@code Instant}
 * @param extensions the slot {@code extensions}, of LinkML class {@code Extensions}
 * @param createdByFiling the slot {@code createdByFiling}, of LinkML type {@code Uuid}
 * @param endedByFiling the slot {@code endedByFiling}, of LinkML type {@code Uuid}
 * @param validFrom the slot {@code validFrom}, of LinkML type {@code Instant}
 * @param validTo the slot {@code validTo}, of LinkML type {@code Instant}
 * @param assetKind the slot {@code assetKind}, of LinkML type {@code CodeValue}, required
 * @param identifiers the slot {@code identifiers}, of LinkML class {@code AssetIdentifier}, a list that is never null
 * @param links the slot {@code links}, of LinkML class {@code AssetLink}, a list that is never null
 * @param propulsion the slot {@code propulsion}, of LinkML type {@code CodeValue}, required
 * @param enginePowerKw the slot {@code enginePowerKw}, of LinkML type {@code DecimalString}
 * @param lengthMeters the slot {@code lengthMeters}, of LinkML type {@code DecimalString}
 */
public record PleasureCraft(String id, Instant createdAt, Instant updatedAt, Extensions extensions, String createdByFiling,
        String endedByFiling, Instant validFrom, Instant validTo, String assetKind, List<AssetIdentifier> identifiers,
        List<AssetLink> links, String propulsion, String enginePowerKw, String lengthMeters) implements Asset {

    /**
     * Creates the record: a missing required value is rejected and a missing list becomes an empty list.
     */
    public PleasureCraft {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(assetKind, "assetKind");
        Objects.requireNonNull(propulsion, "propulsion");
        identifiers = identifiers == null ? List.of() : List.copyOf(identifiers);
        links = links == null ? List.of() : List.copyOf(links);
    }
}
