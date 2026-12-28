// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.Objects;

/**
 * Mirrors the LinkML class {@code ChainEntry} of the registry model, version 0.2.0.
 *
 * @param registerCode the slot {@code registerCode}, of LinkML type {@code CodeValue}, required
 * @param sequence the slot {@code sequence}, of LinkML type {@code integer}, required
 * @param filingId the slot {@code filingId}, of LinkML type {@code Uuid}, required
 * @param commitment the slot {@code commitment}, of LinkML type {@code Sha256Digest}, required
 */
public record ChainEntry(String registerCode, long sequence, String filingId, String commitment) {

    /**
     * Creates the record: a missing required value is rejected.
     */
    public ChainEntry {
        Objects.requireNonNull(registerCode, "registerCode");
        Objects.requireNonNull(filingId, "filingId");
        Objects.requireNonNull(commitment, "commitment");
    }
}
