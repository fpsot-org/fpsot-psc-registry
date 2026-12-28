// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code DateInterval} of the data types model, version 0.2.0.
 *
 * @param start the slot {@code start}, of LinkML type {@code CalendarDate}, required
 * @param end the slot {@code end}, of LinkML type {@code CalendarDate}
 */
public record DateInterval(LocalDate start, LocalDate end) {

    /**
     * Creates the record: a missing required value is rejected.
     */
    public DateInterval {
        Objects.requireNonNull(start, "start");
    }
}
