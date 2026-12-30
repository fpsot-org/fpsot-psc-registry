// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules.provider;

import java.time.Instant;
import java.time.ZoneId;

import org.fpsot.psc.registry.model.EntitlementTerm;
import org.fpsot.psc.registry.rules.TermCalculator;
import org.fpsot.psc.registry.rules.Validity;

/**
 * Applies the term of the profile in calendar years, months and days.
 */
public class DefaultTermRule implements TermRule {

    /**
     * Creates the rule.
     */
    public DefaultTermRule() {
    }

    @Override
    public Validity validity(Instant countsFrom, EntitlementTerm term, ZoneId zone) {
        return TermCalculator.validity(countsFrom, term, zone);
    }
}
