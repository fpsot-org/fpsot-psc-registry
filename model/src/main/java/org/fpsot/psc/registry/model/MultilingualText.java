// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code MultilingualText} of the data types model, version 0.2.0.
 *
 * @param en the slot {@code en}, of LinkML type {@code string}, required
 * @param fr the slot {@code fr}, of LinkML type {@code string}, required
 * @param extra the other members, keyed by name, which the class allows as extra slots
 */
public record MultilingualText(String en, String fr, Map<String, String> extra) {

    /**
     * Creates the record: a missing required value is rejected and missing extra members become an empty map.
     */
    public MultilingualText {
        Objects.requireNonNull(en, "en");
        Objects.requireNonNull(fr, "fr");
        extra = extra == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(extra));
    }
}
