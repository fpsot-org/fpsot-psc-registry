// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.time.Instant;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code TelephoneShortCode} of the party model, version 0.1.2.
 *
 * @param id the slot {@code id}, of LinkML type {@code Uuid}, required
 * @param createdAt the slot {@code createdAt}, of LinkML type {@code Instant}
 * @param updatedAt the slot {@code updatedAt}, of LinkML type {@code Instant}
 * @param extensions the slot {@code extensions}, of LinkML class {@code Extensions}
 * @param contactMechanismType the slot {@code contactMechanismType}, of LinkML enumeration {@code ContactMechanismType},
 *        required
 * @param code the slot {@code code}, of LinkML type {@code string}, required
 * @param country the slot {@code country}, of LinkML type {@code CountryCode}, required
 */
public record TelephoneShortCode(String id, Instant createdAt, Instant updatedAt, Extensions extensions,
        ContactMechanismType contactMechanismType, String code, String country) implements ContactMechanism {

    /**
     * Creates the record: a value outside the narrowed enumeration is rejected and a missing required value is rejected.
     */
    public TelephoneShortCode {
        if (contactMechanismType == null) {
            contactMechanismType = ContactMechanismType.TELEPHONE_SHORT_CODE;
        } else if (contactMechanismType != ContactMechanismType.TELEPHONE_SHORT_CODE) {
            throw new IllegalArgumentException(
                    "contactMechanismType of a TelephoneShortCode must be telephone-short-code, as TelephoneShortCodeMechanismType says");
        }
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(country, "country");
    }
}
