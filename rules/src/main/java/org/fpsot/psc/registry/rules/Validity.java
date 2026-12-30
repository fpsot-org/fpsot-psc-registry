// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Holds the validity of an entitlement, as the term of a profile gives it.
 *
 * @param from the first day
 * @param to the day on which the entitlement ends, as the {@code end} of a {@code DateInterval} writes it
 */
public record Validity(LocalDate from, LocalDate to) {

    /**
     * Creates the record: both days are required.
     */
    public Validity {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
    }
}
