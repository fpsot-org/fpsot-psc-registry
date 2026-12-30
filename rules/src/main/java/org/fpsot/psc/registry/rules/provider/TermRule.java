// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules.provider;

import java.time.Instant;
import java.time.ZoneId;

import org.fpsot.psc.registry.model.EntitlementTerm;
import org.fpsot.psc.registry.rules.Validity;

/**
 * Gives the validity of an entitlement from the term of its profile.
 *
 * <p>
 * {@link DefaultTermRule} applies the term as {@link org.fpsot.psc.registry.rules.TermCalculator} computes it. A
 * jurisdiction whose law counts otherwise provides its own rule.
 */
public interface TermRule {

    /**
     * Returns the validity that a term gives.
     *
     * @param countsFrom the instant that the term counts from, as its {@code countFrom} names it
     * @param term the term of the profile, in force on that date
     * @param zone the time zone of the register
     * @return the validity
     */
    Validity validity(Instant countsFrom, EntitlementTerm term, ZoneId zone);
}
