// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Objects;

import org.fpsot.psc.registry.model.Deadline;
import org.fpsot.psc.registry.model.DeadlineStatus;

/**
 * Tells whether a filing met the deadline of its profile (REG-033).
 *
 * <p>
 * The deadline counts in calendar dates: the filing meets it when the date of its submission is on or before the date
 * of the event plus the period. A late filing is {@link DeadlineStatus#MISSED}; only a deadline that bars a late
 * filing lets the register reject it.
 */
public final class DeadlineCalculator {

    private DeadlineCalculator() {
    }

    /**
     * Returns the deadline status, with the dates taken in a time zone.
     *
     * @param submitted when the register received the filing
     * @param event the instant that the deadline counts from, as its {@code countFrom} names it
     * @param d the deadline of the profile
     * @param zone the time zone of the register
     * @return {@link DeadlineStatus#MET} or {@link DeadlineStatus#MISSED}
     */
    public static DeadlineStatus status(Instant submitted, Instant event, Deadline d, ZoneId zone) {
        Objects.requireNonNull(d, "d");
        LocalDate limit = LocalDate.ofInstant(Objects.requireNonNull(event, "event"), zone).plus(d.within());
        LocalDate day = LocalDate.ofInstant(Objects.requireNonNull(submitted, "submitted"), zone);
        return day.isAfter(limit) ? DeadlineStatus.MISSED : DeadlineStatus.MET;
    }

    /**
     * Returns the deadline status, with the dates taken in UTC.
     *
     * <p>
     * A register counts in its own time zone; it calls {@link #status(Instant, Instant, Deadline, ZoneId)}.
     *
     * @param submitted when the register received the filing
     * @param event the instant that the deadline counts from
     * @param d the deadline of the profile
     * @return {@link DeadlineStatus#MET} or {@link DeadlineStatus#MISSED}
     */
    public static DeadlineStatus status(Instant submitted, Instant event, Deadline d) {
        return status(submitted, event, d, ZoneOffset.UTC);
    }

    /**
     * Tells whether the register may reject a filing because it came late.
     *
     * @param submitted when the register received the filing
     * @param event the instant that the deadline counts from
     * @param d the deadline of the profile
     * @param zone the time zone of the register
     * @return true only when the filing missed a deadline whose profile bars a late filing
     */
    public static boolean mayReject(Instant submitted, Instant event, Deadline d, ZoneId zone) {
        return d.lateFilingBarred() && status(submitted, event, d, zone) == DeadlineStatus.MISSED;
    }
}
