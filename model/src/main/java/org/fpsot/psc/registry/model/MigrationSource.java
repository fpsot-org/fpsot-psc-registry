// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.Objects;

/**
 * Mirrors the LinkML class {@code MigrationSource} of the registry model, version 0.2.0.
 *
 * @param system the slot {@code system}, of LinkML type {@code CodeValue}, required
 * @param recordReference the slot {@code recordReference}, of LinkML type {@code string}, required
 */
public record MigrationSource(String system, String recordReference) {

    /**
     * Creates the record: a missing required value is rejected.
     */
    public MigrationSource {
        Objects.requireNonNull(system, "system");
        Objects.requireNonNull(recordReference, "recordReference");
    }
}
