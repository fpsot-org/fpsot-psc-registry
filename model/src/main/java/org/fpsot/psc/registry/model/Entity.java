// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.time.Instant;

/**
 * Mirrors the LinkML class {@code Entity} of the party model, version 0.1.2.
 *
 * <p>
 * The class is abstract, so it maps to an interface.
 */
public interface Entity {
    /**
     * Returns the slot {@code id}, of LinkML type {@code Uuid}, required.
     *
     * @return the value
     */
    String id();

    /**
     * Returns the slot {@code createdAt}, of LinkML type {@code Instant}.
     *
     * @return the value
     */
    Instant createdAt();

    /**
     * Returns the slot {@code updatedAt}, of LinkML type {@code Instant}.
     *
     * @return the value
     */
    Instant updatedAt();

    /**
     * Returns the slot {@code extensions}, of LinkML class {@code Extensions}.
     *
     * @return the value
     */
    Extensions extensions();
}
