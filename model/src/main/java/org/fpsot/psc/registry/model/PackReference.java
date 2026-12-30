// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.Objects;

/**
 * Mirrors the LinkML class {@code PackReference} of the registry model, version 0.2.0.
 *
 * @param code the slot {@code code}, of LinkML type {@code CodeValue}, required
 * @param version the slot {@code version}, of LinkML type {@code SemanticVersion}
 * @param status the slot {@code status}, of LinkML enumeration {@code PackStatus}, required
 */
public record PackReference(String code, String version, PackStatus status) {

    /**
     * Creates the record: a missing required value is rejected.
     */
    public PackReference {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(status, "status");
    }
}
