// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.List;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code Point} of the data types model, version 0.2.0.
 *
 * @param type the slot {@code type}, of LinkML enumeration {@code GeometryType}, required
 * @param coordinates the slot {@code coordinates}, of LinkML type {@code double}, a list that is never null
 */
public record Point(GeometryType type, List<Double> coordinates) {

    /**
     * Creates the record: a missing required value is rejected and a missing list becomes an empty list.
     */
    public Point {
        Objects.requireNonNull(type, "type");
        coordinates = coordinates == null ? List.of() : List.copyOf(coordinates);
    }
}
