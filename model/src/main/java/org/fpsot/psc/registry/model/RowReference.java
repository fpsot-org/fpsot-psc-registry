// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.Objects;

/**
 * Mirrors the LinkML class {@code RowReference} of the registry model, version 0.2.0.
 *
 * @param kind the slot {@code kind}, of LinkML enumeration {@code RowKind}, required
 * @param entityId the slot {@code entityId}, of LinkML type {@code Uuid}, required
 */
public record RowReference(RowKind kind, String entityId) {

    /**
     * Creates the record: a missing required value is rejected.
     */
    public RowReference {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(entityId, "entityId");
    }
}
