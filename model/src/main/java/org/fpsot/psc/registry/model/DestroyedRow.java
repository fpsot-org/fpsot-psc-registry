// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.Objects;

/**
 * Mirrors the LinkML class {@code DestroyedRow} of the registry model, version 0.2.0.
 *
 * @param kind the slot {@code kind}, of LinkML enumeration {@code RowKind}, required
 * @param entityId the slot {@code entityId}, of LinkML type {@code Uuid}, required
 * @param createdByFiling the slot {@code createdByFiling}, of LinkML type {@code Uuid}, required
 */
public record DestroyedRow(RowKind kind, String entityId, String createdByFiling) {

    /**
     * Creates the record: a missing required value is rejected.
     */
    public DestroyedRow {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(entityId, "entityId");
        Objects.requireNonNull(createdByFiling, "createdByFiling");
    }
}
