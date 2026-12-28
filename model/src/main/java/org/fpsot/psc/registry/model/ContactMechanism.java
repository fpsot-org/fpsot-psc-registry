// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML class {@code ContactMechanism} of the party model, version 0.1.2.
 *
 * <p>
 * The class is abstract, so it maps to an interface.
 */
public interface ContactMechanism extends Entity {
    /**
     * Returns the slot {@code contactMechanismType}, of LinkML enumeration {@code ContactMechanismType}, required.
     *
     * @return the value
     */
    ContactMechanismType contactMechanismType();
}
