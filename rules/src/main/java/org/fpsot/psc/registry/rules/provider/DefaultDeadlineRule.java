// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules.provider;

import java.time.Instant;
import java.time.ZoneId;

import org.fpsot.psc.registry.model.Deadline;
import org.fpsot.psc.registry.model.DeadlineStatus;
import org.fpsot.psc.registry.rules.DeadlineCalculator;

/**
 * Counts a deadline in calendar dates, in the time zone of the register.
 */
public class DefaultDeadlineRule implements DeadlineRule {

    /**
     * Creates the rule.
     */
    public DefaultDeadlineRule() {
    }

    @Override
    public DeadlineStatus status(Instant submitted, Instant countsFrom, Deadline deadline, ZoneId zone) {
        return DeadlineCalculator.status(submitted, countsFrom, deadline, zone);
    }
}
