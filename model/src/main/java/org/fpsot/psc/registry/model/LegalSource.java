// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.List;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code LegalSource} of the data types model, version 0.2.0.
 *
 * @param uri the slot {@code uri}, of LinkML type {@code uri}, required
 * @param citation the slot {@code citation}, of LinkML type {@code string}
 * @param otherLanguageUris the slot {@code otherLanguageUris}, of LinkML type {@code uri}, a list that is never null
 */
public record LegalSource(String uri, String citation, List<String> otherLanguageUris) {

    /**
     * Creates the record: a missing required value is rejected and a missing list becomes an empty list.
     */
    public LegalSource {
        Objects.requireNonNull(uri, "uri");
        otherLanguageUris = otherLanguageUris == null ? List.of() : List.copyOf(otherLanguageUris);
    }
}
