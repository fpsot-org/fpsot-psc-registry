// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML class {@code Party} of the party model, version 0.1.2.
 *
 * <p>
 * The class is abstract, so it maps to an interface.
 */
public interface Party extends Entity {
    /**
     * Returns the slot {@code partyType}, of LinkML enumeration {@code PartyType}, required.
     *
     * @return the value
     */
    PartyType partyType();
}
