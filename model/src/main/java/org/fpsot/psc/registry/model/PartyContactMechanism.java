// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code PartyContactMechanism} of the party model, version 0.1.2.
 *
 * @param id the slot {@code id}, of LinkML type {@code Uuid}, required
 * @param createdAt the slot {@code createdAt}, of LinkML type {@code Instant}
 * @param updatedAt the slot {@code updatedAt}, of LinkML type {@code Instant}
 * @param extensions the slot {@code extensions}, of LinkML class {@code Extensions}
 * @param partyId the slot {@code partyId}, the identifier of a {@code Party}, required
 * @param contactMechanismId the slot {@code contactMechanismId}, the identifier of a {@code ContactMechanism}, required
 * @param validity the slot {@code validity}, of LinkML class {@code DateInterval}
 * @param purposes the slot {@code purposes}, of LinkML type {@code CodeValue}, a list that is never null
 */
public record PartyContactMechanism(String id, Instant createdAt, Instant updatedAt, Extensions extensions, String partyId,
        String contactMechanismId, DateInterval validity, List<String> purposes) implements Entity {

    /**
     * Creates the record: a missing required value is rejected and a missing list becomes an empty list.
     */
    public PartyContactMechanism {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(partyId, "partyId");
        Objects.requireNonNull(contactMechanismId, "contactMechanismId");
        purposes = purposes == null ? List.of() : List.copyOf(purposes);
    }
}
