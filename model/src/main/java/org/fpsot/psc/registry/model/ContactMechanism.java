// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

/**
 * Mirrors the LinkML class {@code ContactMechanism} of the party model, version 0.1.2.
 *
 * <p>
 * The class is abstract, so it maps to an interface. Its subclasses all sit in the same schema file, so the interface is
 * sealed.
 */
public sealed interface ContactMechanism extends Entity
        permits PostalAddress, TelephoneNumber, TelephoneShortCode, EmailAddress {
    /**
     * Returns the slot {@code contactMechanismType}, of LinkML enumeration {@code ContactMechanismType}, required.
     *
     * @return the value
     */
    ContactMechanismType contactMechanismType();
}
