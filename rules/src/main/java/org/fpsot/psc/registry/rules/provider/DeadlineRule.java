// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules.provider;

import java.time.Instant;
import java.time.ZoneId;

import org.fpsot.psc.registry.model.Deadline;
import org.fpsot.psc.registry.model.DeadlineStatus;

/**
 * Tells whether a filing met the deadline of its profile (REG-033).
 *
 * <p>
 * {@link DefaultDeadlineRule} counts in calendar dates, as {@link org.fpsot.psc.registry.rules.DeadlineCalculator}
 * does.
 */
public interface DeadlineRule {

    /**
     * Returns the deadline status of a filing.
     *
     * @param submitted when the register received the filing
     * @param countsFrom the instant that the deadline counts from, as its {@code countFrom} names it
     * @param deadline the deadline of the profile, in force on that date
     * @param zone the time zone of the register
     * @return {@link DeadlineStatus#MET} or {@link DeadlineStatus#MISSED}
     */
    DeadlineStatus status(Instant submitted, Instant countsFrom, Deadline deadline, ZoneId zone);
}
