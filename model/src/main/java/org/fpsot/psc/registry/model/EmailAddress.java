// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.time.Instant;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code EmailAddress} of the party model, version 0.1.2.
 *
 * @param id the slot {@code id}, of LinkML type {@code Uuid}, required
 * @param createdAt the slot {@code createdAt}, of LinkML type {@code Instant}
 * @param updatedAt the slot {@code updatedAt}, of LinkML type {@code Instant}
 * @param extensions the slot {@code extensions}, of LinkML class {@code Extensions}
 * @param contactMechanismType the slot {@code contactMechanismType}, of LinkML enumeration {@code ContactMechanismType},
 *        required
 * @param address the slot {@code address}, of LinkML type {@code EmailAddressValue}, required
 */
public record EmailAddress(String id, Instant createdAt, Instant updatedAt, Extensions extensions,
        ContactMechanismType contactMechanismType, String address) implements ContactMechanism {

    /**
     * Creates the record: a value outside the narrowed enumeration is rejected and a missing required value is rejected.
     */
    public EmailAddress {
        if (contactMechanismType == null) {
            contactMechanismType = ContactMechanismType.EMAIL_ADDRESS;
        } else if (contactMechanismType != ContactMechanismType.EMAIL_ADDRESS) {
            throw new IllegalArgumentException(
                    "contactMechanismType of an EmailAddress must be email-address, as EmailAddressMechanismType says");
        }
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(address, "address");
    }
}
