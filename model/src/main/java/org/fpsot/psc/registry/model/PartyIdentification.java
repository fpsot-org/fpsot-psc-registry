// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.time.Instant;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code PartyIdentification} of the party model, version 0.1.2.
 *
 * @param id the slot {@code id}, of LinkML type {@code Uuid}, required
 * @param createdAt the slot {@code createdAt}, of LinkML type {@code Instant}
 * @param updatedAt the slot {@code updatedAt}, of LinkML type {@code Instant}
 * @param extensions the slot {@code extensions}, of LinkML class {@code Extensions}
 * @param partyId the slot {@code partyId}, the identifier of a {@code Party}, required
 * @param validity the slot {@code validity}, of LinkML class {@code DateInterval}
 * @param identificationScheme the slot {@code identificationScheme}, of LinkML type {@code CodeValue}, required
 * @param value the slot {@code value}, of LinkML type {@code string}, required
 * @param issuerId the slot {@code issuerId}, the identifier of a {@code Party}
 */
public record PartyIdentification(String id, Instant createdAt, Instant updatedAt, Extensions extensions, String partyId,
        DateInterval validity, String identificationScheme, String value, String issuerId) implements Entity {

    /**
     * Creates the record: a missing required value is rejected.
     */
    public PartyIdentification {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(partyId, "partyId");
        Objects.requireNonNull(identificationScheme, "identificationScheme");
        Objects.requireNonNull(value, "value");
    }
}
