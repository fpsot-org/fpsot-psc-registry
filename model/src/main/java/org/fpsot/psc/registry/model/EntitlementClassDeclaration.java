// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.List;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code EntitlementClassDeclaration} of the registry model, version 0.2.0.
 *
 * @param code the slot {@code code}, of LinkML type {@code CodeValue}, required
 * @param title the slot {@code title}, of LinkML class {@code MultilingualText}, required
 * @param numberScheme the slot {@code numberScheme}, of LinkML type {@code CodeValue}, required
 * @param actStates the slot {@code actStates}, of LinkML type {@code CodeValue}, a list that is never null
 * @param timeStates the slot {@code timeStates}, of LinkML type {@code CodeValue}, a list that is never null
 * @param transitions the slot {@code transitions}, of LinkML class {@code LifecycleTransition}, a list that is never null
 */
public record EntitlementClassDeclaration(String code, MultilingualText title, String numberScheme, List<String> actStates,
        List<String> timeStates, List<LifecycleTransition> transitions) {

    /**
     * Creates the record: a missing required value is rejected and a missing list becomes an empty list.
     */
    public EntitlementClassDeclaration {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(numberScheme, "numberScheme");
        actStates = actStates == null ? List.of() : List.copyOf(actStates);
        timeStates = timeStates == null ? List.of() : List.copyOf(timeStates);
        transitions = transitions == null ? List.of() : List.copyOf(transitions);
    }
}
