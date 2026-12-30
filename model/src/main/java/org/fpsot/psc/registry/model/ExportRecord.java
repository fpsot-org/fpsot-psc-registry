// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.time.Instant;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code ExportRecord} of the registry model, version 0.2.0.
 *
 * @param recipient the slot {@code recipient}, of LinkML type {@code CodeValue}, required
 * @param exportedAt the slot {@code exportedAt}, of LinkML type {@code Instant}, required
 * @param legalBasis the slot {@code legalBasis}, of LinkML class {@code LegalSource}, required
 */
public record ExportRecord(String recipient, Instant exportedAt, LegalSource legalBasis) {

    /**
     * Creates the record: a missing required value is rejected.
     */
    public ExportRecord {
        Objects.requireNonNull(recipient, "recipient");
        Objects.requireNonNull(exportedAt, "exportedAt");
        Objects.requireNonNull(legalBasis, "legalBasis");
    }
}
