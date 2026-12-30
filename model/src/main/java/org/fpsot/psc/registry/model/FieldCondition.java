// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.Objects;

/**
 * Mirrors the LinkML class {@code FieldCondition} of the registry model, version 0.2.0.
 *
 * @param field the slot {@code field}, of LinkML type {@code FieldPath}, required
 * @param test the slot {@code test}, of LinkML enumeration {@code ConditionTest}, required
 */
public record FieldCondition(String field, ConditionTest test) {

    /**
     * Creates the record: a missing required value is rejected.
     */
    public FieldCondition {
        Objects.requireNonNull(field, "field");
        Objects.requireNonNull(test, "test");
    }
}
