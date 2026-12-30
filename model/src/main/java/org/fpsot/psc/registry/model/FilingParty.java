// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.Objects;

/**
 * Mirrors the LinkML class {@code FilingParty} of the registry model, version 0.2.0.
 *
 * @param partyId the slot {@code partyId}, the identifier of a {@code Party}, required
 * @param role the slot {@code role}, of LinkML type {@code CodeValue}, required
 */
public record FilingParty(String partyId, String role) {

    /**
     * Creates the record: a missing required value is rejected.
     */
    public FilingParty {
        Objects.requireNonNull(partyId, "partyId");
        Objects.requireNonNull(role, "role");
    }
}
