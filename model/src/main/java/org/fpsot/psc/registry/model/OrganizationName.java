// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.Objects;

/**
 * Mirrors the LinkML class {@code OrganizationName} of the party model, version 0.1.2.
 *
 * @param nameType the slot {@code nameType}, of LinkML type {@code CodeValue}
 * @param language the slot {@code language}, of LinkML type {@code LanguageTag}
 * @param validity the slot {@code validity}, of LinkML class {@code DateInterval}
 * @param name the slot {@code name}, of LinkML type {@code NameText}, required
 */
public record OrganizationName(String nameType, String language, DateInterval validity, String name) {

    /**
     * Creates the record: a missing required value is rejected.
     */
    public OrganizationName {
        Objects.requireNonNull(name, "name");
    }
}
