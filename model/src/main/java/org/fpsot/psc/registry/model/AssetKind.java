// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.Objects;

/**
 * Mirrors the LinkML class {@code AssetKind} of the registry model, version 0.2.0.
 *
 * @param code the slot {@code code}, of LinkML type {@code CodeValue}, required
 * @param schemaClass the slot {@code schemaClass}, of LinkML type {@code string}, required
 */
public record AssetKind(String code, String schemaClass) {

    /**
     * Creates the record: a missing required value is rejected.
     */
    public AssetKind {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(schemaClass, "schemaClass");
    }
}
