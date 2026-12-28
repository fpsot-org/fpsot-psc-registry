// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.Objects;

/**
 * Mirrors the LinkML class {@code EntitlementParty} of the registry model, version 0.2.0.
 *
 * @param partyId the slot {@code partyId}, the identifier of a {@code Party}, required
 * @param role the slot {@code role}, of LinkML type {@code CodeValue}, required
 */
public record EntitlementParty(String partyId, String role) {

    /**
     * Creates the record: a missing required value is rejected.
     */
    public EntitlementParty {
        Objects.requireNonNull(partyId, "partyId");
        Objects.requireNonNull(role, "role");
    }
}
