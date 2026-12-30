// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import java.util.Optional;

import org.fpsot.psc.registry.model.PartyType;

/**
 * The provider type of the directory of parties, which keeps the persons and organizations that a register names (REG-061).
 *
 * <p>
 * A register keeps no record of persons or organizations of its own; it asks this port by party id. Both operations
 * only read.
 *
 * <p>
 * A provider type; its implementation joins the transaction of the port operation that calls it.
 */
public interface PartyDirectory {

    /**
     * Tells whether the directory holds a party.
     *
     * @param partyId the id of the party
     * @return {@code true} when the directory holds it
     */
    boolean exists(String partyId);

    /**
     * Returns the type of a party, person or organization (DMO-040).
     *
     * @param partyId the id of the party
     * @return the type, or empty when the directory does not hold the party
     */
    Optional<PartyType> partyType(String partyId);
}
