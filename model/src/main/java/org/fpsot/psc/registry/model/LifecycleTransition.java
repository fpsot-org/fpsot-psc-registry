// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.Objects;

/**
 * Mirrors the LinkML class {@code LifecycleTransition} of the registry model, version 0.2.0.
 *
 * @param from the slot {@code from}, of LinkML type {@code CodeValue}, required
 * @param to the slot {@code to}, of LinkML type {@code CodeValue}, required
 * @param filingType the slot {@code filingType}, of LinkML type {@code CodeValue}
 * @param scheduledEvent the slot {@code scheduledEvent}, of LinkML type {@code CodeValue}
 */
public record LifecycleTransition(String from, String to, String filingType, String scheduledEvent) {

    /**
     * Creates the record: a missing required value is rejected.
     */
    public LifecycleTransition {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
    }
}
