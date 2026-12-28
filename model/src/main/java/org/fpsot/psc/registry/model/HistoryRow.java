// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.time.Instant;

/**
 * Mirrors the LinkML class {@code HistoryRow} of the registry model, version 0.2.0.
 *
 * <p>
 * The class is a mixin, so it maps to an interface.
 */
public interface HistoryRow {
    /**
     * Returns the slot {@code createdByFiling}, of LinkML type {@code Uuid}.
     *
     * @return the value
     */
    String createdByFiling();

    /**
     * Returns the slot {@code endedByFiling}, of LinkML type {@code Uuid}.
     *
     * @return the value
     */
    String endedByFiling();

    /**
     * Returns the slot {@code validFrom}, of LinkML type {@code Instant}.
     *
     * @return the value
     */
    Instant validFrom();

    /**
     * Returns the slot {@code validTo}, of LinkML type {@code Instant}.
     *
     * @return the value
     */
    Instant validTo();
}
