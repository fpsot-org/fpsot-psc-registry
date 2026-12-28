// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code SearchRecord} of the registry model, version 0.2.0.
 *
 * @param id the slot {@code id}, of LinkML type {@code Uuid}, required
 * @param createdAt the slot {@code createdAt}, of LinkML type {@code Instant}
 * @param updatedAt the slot {@code updatedAt}, of LinkML type {@code Instant}
 * @param extensions the slot {@code extensions}, of LinkML class {@code Extensions}
 * @param registerCode the slot {@code registerCode}, of LinkML type {@code CodeValue}, required
 * @param mode the slot {@code mode}, of LinkML type {@code CodeValue}, required
 * @param keys the slot {@code keys}, of LinkML class {@code AssetIdentifier}, a list that is never null
 * @param executedAt the slot {@code executedAt}, of LinkML type {@code Instant}, required
 * @param lastFilingSequence the slot {@code lastFilingSequence}, of LinkML type {@code integer}, required
 * @param resultIds the slot {@code resultIds}, of LinkML type {@code Uuid}, a list that is never null
 * @param certified the slot {@code certified}, of LinkML type {@code boolean}, required
 * @param extractId the slot {@code extractId}, of LinkML type {@code Uuid}
 */
public record SearchRecord(String id, Instant createdAt, Instant updatedAt, Extensions extensions, String registerCode,
        String mode, List<AssetIdentifier> keys, Instant executedAt, long lastFilingSequence, List<String> resultIds,
        boolean certified, String extractId) implements Entity {

    /**
     * Creates the record: a missing required value is rejected and a missing list becomes an empty list.
     */
    public SearchRecord {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(registerCode, "registerCode");
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(executedAt, "executedAt");
        keys = keys == null ? List.of() : List.copyOf(keys);
        resultIds = resultIds == null ? List.of() : List.copyOf(resultIds);
    }
}
