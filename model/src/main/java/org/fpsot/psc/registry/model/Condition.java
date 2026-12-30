// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.Objects;

/**
 * Mirrors the LinkML class {@code Condition} of the registry model, version 0.2.0.
 *
 * @param code the slot {@code code}, of LinkML type {@code CodeValue}, required
 */
public record Condition(String code) {

    /**
     * Creates the record: a missing required value is rejected.
     */
    public Condition {
        Objects.requireNonNull(code, "code");
    }
}
