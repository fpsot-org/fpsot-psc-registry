// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.Objects;

/**
 * Mirrors the LinkML class {@code OwnerGroupMember} of the registry model, version 0.2.0.
 *
 * @param partyId the slot {@code partyId}, the identifier of a {@code Party}, required
 */
public record OwnerGroupMember(String partyId) {

    /**
     * Creates the record: a missing required value is rejected.
     */
    public OwnerGroupMember {
        Objects.requireNonNull(partyId, "partyId");
    }
}
