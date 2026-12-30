// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.Objects;

/**
 * Mirrors the LinkML class {@code Omission} of the registry model, version 0.2.0.
 *
 * @param path the slot {@code path}, of LinkML type {@code FieldPath}, required
 * @param reason the slot {@code reason}, of LinkML enumeration {@code OmissionReason}, required
 */
public record Omission(String path, OmissionReason reason) {

    /**
     * Creates the record: a missing required value is rejected.
     */
    public Omission {
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(reason, "reason");
    }
}
