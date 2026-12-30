// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.Objects;

/**
 * Mirrors the LinkML class {@code RetainedFiling} of the registry model, version 0.2.0.
 *
 * @param filingId the slot {@code filingId}, of LinkML type {@code Uuid}, required
 * @param reason the slot {@code reason}, of LinkML type {@code CodeValue}, required
 */
public record RetainedFiling(String filingId, String reason) {

    /**
     * Creates the record: a missing required value is rejected.
     */
    public RetainedFiling {
        Objects.requireNonNull(filingId, "filingId");
        Objects.requireNonNull(reason, "reason");
    }
}
