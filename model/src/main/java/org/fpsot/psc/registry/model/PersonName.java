// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.Objects;

/**
 * Mirrors the LinkML class {@code PersonName} of the party model, version 0.1.2.
 *
 * @param nameType the slot {@code nameType}, of LinkML type {@code CodeValue}
 * @param language the slot {@code language}, of LinkML type {@code LanguageTag}
 * @param validity the slot {@code validity}, of LinkML class {@code DateInterval}
 * @param fullName the slot {@code fullName}, of LinkML type {@code NameText}, required
 * @param givenNames the slot {@code givenNames}, of LinkML type {@code NameText}
 * @param familyName the slot {@code familyName}, of LinkML type {@code NameText}
 */
public record PersonName(String nameType, String language, DateInterval validity, String fullName, String givenNames,
        String familyName) {

    /**
     * Creates the record: a missing required value is rejected.
     */
    public PersonName {
        Objects.requireNonNull(fullName, "fullName");
    }
}
