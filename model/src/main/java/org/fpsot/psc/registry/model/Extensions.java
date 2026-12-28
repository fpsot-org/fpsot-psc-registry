// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Mirrors the LinkML class {@code Extensions} of the party model, version 0.1.2.
 *
 * @param extra the other members, keyed by name, which the class allows as extra slots
 */
public record Extensions(Map<String, Object> extra) {

    /**
     * Creates the record; missing extra members become an empty map.
     */
    public Extensions {
        extra = extra == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(extra));
    }
}
