// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Objects;

import org.fpsot.psc.registry.model.DateInterval;
import org.fpsot.psc.registry.model.EntitlementTerm;

/**
 * Computes the validity of an entitlement from the term of its profile (REG-014).
 *
 * <p>
 * The term adds whole years and months first, then days, under DAT-020. A day past the end of the month clamps to its
 * last day, so 2028-02-29 plus one year is 2029-02-28.
 */
public final class TermCalculator {

    private TermCalculator() {
    }

    /**
     * Returns the validity that a term gives from a date.
     *
     * @param effective the date that the term counts from, already in the time zone of the register
     * @param term the term of the profile
     * @param zone the time zone of the register, in which {@code effective} was taken
     * @return the validity, from {@code effective} to {@code effective} plus the term
     */
    public static Validity validity(LocalDate effective, EntitlementTerm term, ZoneId zone) {
        Objects.requireNonNull(effective, "effective");
        Objects.requireNonNull(term, "term");
        Objects.requireNonNull(zone, "zone");
        return new Validity(effective, effective.plus(term.term()));
    }

    /**
     * Returns the validity that a term gives from an instant, whose date is taken in the zone of the register.
     *
     * @param effective the instant that the term counts from
     * @param term the term of the profile
     * @param zone the time zone of the register
     * @return the validity
     */
    public static Validity validity(Instant effective, EntitlementTerm term, ZoneId zone) {
        return validity(LocalDate.ofInstant(Objects.requireNonNull(effective, "effective"), zone), term, zone);
    }

    /**
     * Tells whether a dated parameter of a profile is in force on a date, as the checker of the specification does.
     *
     * @param validity the dates of the parameter; the end is exclusive and may be missing
     * @param day the date, in the time zone of the register
     * @return true when the start is on or before the day and the end, if any, after it
     */
    public static boolean inForce(DateInterval validity, LocalDate day) {
        return validity.start() != null && !validity.start().isAfter(day)
                && (validity.end() == null || day.isBefore(validity.end()));
    }
}
