// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.List;

/**
 * Mirrors the LinkML class {@code Point} of the data types model, version 0.2.0.
 *
 * @param type the slot {@code type}, of LinkML enumeration {@code GeometryType}, required
 * @param coordinates the slot {@code coordinates}, of LinkML type {@code double}, a list that is never null
 */
public record Point(GeometryType type, List<Double> coordinates) {

    /**
     * Creates the record; a missing list becomes an empty list.
     */
    public Point {
        coordinates = coordinates == null ? List.of() : List.copyOf(coordinates);
    }
}
