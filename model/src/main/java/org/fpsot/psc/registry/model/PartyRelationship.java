// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.time.Instant;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code PartyRelationship} of the party model, version 0.1.2.
 *
 * @param id the slot {@code id}, of LinkML type {@code Uuid}, required
 * @param createdAt the slot {@code createdAt}, of LinkML type {@code Instant}
 * @param updatedAt the slot {@code updatedAt}, of LinkML type {@code Instant}
 * @param extensions the slot {@code extensions}, of LinkML class {@code Extensions}
 * @param partyId the slot {@code partyId}, the identifier of a {@code Party}, required
 * @param validity the slot {@code validity}, of LinkML class {@code DateInterval}
 * @param role the slot {@code role}, of LinkML type {@code CodeValue}, required
 * @param relatedPartyId the slot {@code relatedPartyId}, the identifier of a {@code Party}, required
 * @param relatedRole the slot {@code relatedRole}, of LinkML type {@code CodeValue}, required
 * @param relationshipType the slot {@code relationshipType}, of LinkML type {@code CodeValue}, required
 */
public record PartyRelationship(String id, Instant createdAt, Instant updatedAt, Extensions extensions, String partyId,
        DateInterval validity, String role, String relatedPartyId, String relatedRole,
        String relationshipType) implements Entity {

    /**
     * Creates the record: a missing required value is rejected.
     */
    public PartyRelationship {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(partyId, "partyId");
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(relatedPartyId, "relatedPartyId");
        Objects.requireNonNull(relatedRole, "relatedRole");
        Objects.requireNonNull(relationshipType, "relationshipType");
    }
}
