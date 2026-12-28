// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules.provider;

import java.util.Optional;

import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.RegisterDeclaration;

/**
 * Tells whether a register refuses a filing for a reason of its own, beyond its decision records.
 *
 * <p>
 * Eligibility is a decision under the decisions specification, and a register computes none outside a decision record
 * (REG-026). {@link DefaultEligibilityRule} therefore adds no condition.
 */
public interface EligibilityRule {

    /**
     * Returns the reason to refuse a filing.
     *
     * @param filing the filing
     * @param register the register that receives it
     * @return the reason, or empty when this rule does not refuse it
     */
    Optional<String> refusal(Filing filing, RegisterDeclaration register);
}
