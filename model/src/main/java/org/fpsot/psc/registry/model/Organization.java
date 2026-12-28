// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code Organization} of the party model, version 0.1.2.
 *
 * @param id the slot {@code id}, of LinkML type {@code Uuid}, required
 * @param createdAt the slot {@code createdAt}, of LinkML type {@code Instant}
 * @param updatedAt the slot {@code updatedAt}, of LinkML type {@code Instant}
 * @param extensions the slot {@code extensions}, of LinkML class {@code Extensions}
 * @param partyType the slot {@code partyType}, of LinkML enumeration {@code PartyType}, required
 * @param names the slot {@code names}, of LinkML class {@code OrganizationName}, a list that is never null
 */
public record Organization(String id, Instant createdAt, Instant updatedAt, Extensions extensions, PartyType partyType,
        List<OrganizationName> names) implements Party {

    /**
     * Creates the record: a value outside the narrowed enumeration is rejected, a missing required value is rejected and a
     * missing list becomes an empty list.
     */
    public Organization {
        if (partyType == null) {
            partyType = PartyType.ORGANIZATION;
        } else if (partyType != PartyType.ORGANIZATION) {
            throw new IllegalArgumentException(
                    "partyType of an Organization must be organization, as OrganizationPartyType says");
        }
        Objects.requireNonNull(id, "id");
        names = names == null ? List.of() : List.copyOf(names);
    }
}
