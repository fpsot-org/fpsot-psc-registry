// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.Objects;

/**
 * Mirrors the LinkML class {@code Restatement} of the registry model, version 0.2.0.
 *
 * @param filingId the slot {@code filingId}, of LinkML type {@code Uuid}, required
 * @param opens the slot {@code opens}, of LinkML class {@code RowSet}, required
 */
public record Restatement(String filingId, RowSet opens) {

    /**
     * Creates the record: a missing required value is rejected.
     */
    public Restatement {
        Objects.requireNonNull(filingId, "filingId");
        Objects.requireNonNull(opens, "opens");
    }
}
