// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.time.Instant;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code TelephoneNumber} of the party model, version 0.1.2.
 *
 * @param id the slot {@code id}, of LinkML type {@code Uuid}, required
 * @param createdAt the slot {@code createdAt}, of LinkML type {@code Instant}
 * @param updatedAt the slot {@code updatedAt}, of LinkML type {@code Instant}
 * @param extensions the slot {@code extensions}, of LinkML class {@code Extensions}
 * @param contactMechanismType the slot {@code contactMechanismType}, of LinkML enumeration {@code ContactMechanismType},
 *        required
 * @param number the slot {@code number}, of LinkML type {@code TelephoneNumberValue}, required
 * @param extensionNumber the slot {@code extensionNumber}, of LinkML type {@code string}
 */
public record TelephoneNumber(String id, Instant createdAt, Instant updatedAt, Extensions extensions,
        ContactMechanismType contactMechanismType, String number, String extensionNumber) implements ContactMechanism {

    /**
     * Creates the record: a value outside the narrowed enumeration is rejected and a missing required value is rejected.
     */
    public TelephoneNumber {
        if (contactMechanismType == null) {
            contactMechanismType = ContactMechanismType.TELEPHONE_NUMBER;
        } else if (contactMechanismType != ContactMechanismType.TELEPHONE_NUMBER) {
            throw new IllegalArgumentException(
                    "contactMechanismType of a TelephoneNumber must be telephone-number, as TelephoneNumberMechanismType says");
        }
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(number, "number");
    }
}
