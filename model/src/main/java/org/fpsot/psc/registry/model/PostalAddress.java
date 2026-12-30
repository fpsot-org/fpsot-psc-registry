// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code PostalAddress} of the party model, version 0.1.2.
 *
 * @param id the slot {@code id}, of LinkML type {@code Uuid}, required
 * @param createdAt the slot {@code createdAt}, of LinkML type {@code Instant}
 * @param updatedAt the slot {@code updatedAt}, of LinkML type {@code Instant}
 * @param extensions the slot {@code extensions}, of LinkML class {@code Extensions}
 * @param contactMechanismType the slot {@code contactMechanismType}, of LinkML enumeration {@code ContactMechanismType},
 *        required
 * @param language the slot {@code language}, of LinkML type {@code LanguageTag}
 * @param civicNumber the slot {@code civicNumber}, of LinkML type {@code string}
 * @param unit the slot {@code unit}, of LinkML type {@code string}
 * @param street the slot {@code street}, of LinkML type {@code string}
 * @param addressLines the slot {@code addressLines}, of LinkML type {@code string}, a list that is never null
 * @param locality the slot {@code locality}, of LinkML type {@code string}
 * @param region the slot {@code region}, of LinkML type {@code string}
 * @param postalCode the slot {@code postalCode}, of LinkML type {@code string}
 * @param country the slot {@code country}, of LinkML type {@code CountryCode}, required
 */
public record PostalAddress(String id, Instant createdAt, Instant updatedAt, Extensions extensions,
        ContactMechanismType contactMechanismType, String language, String civicNumber, String unit, String street,
        List<String> addressLines, String locality, String region, String postalCode,
        String country) implements ContactMechanism {

    /**
     * Creates the record: a value outside the narrowed enumeration is rejected, a missing required value is rejected and a
     * missing list becomes an empty list.
     */
    public PostalAddress {
        if (contactMechanismType == null) {
            contactMechanismType = ContactMechanismType.POSTAL_ADDRESS;
        } else if (contactMechanismType != ContactMechanismType.POSTAL_ADDRESS) {
            throw new IllegalArgumentException(
                    "contactMechanismType of a PostalAddress must be postal-address, as PostalAddressMechanismType says");
        }
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(country, "country");
        addressLines = addressLines == null ? List.of() : List.copyOf(addressLines);
    }
}
