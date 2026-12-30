// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules.provider;

import java.util.Optional;

import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.RegisterDeclaration;

/**
 * Refuses no filing: eligibility comes from the decision records that a filing names (REG-026).
 */
public class DefaultEligibilityRule implements EligibilityRule {

    /**
     * Creates the rule.
     */
    public DefaultEligibilityRule() {
    }

    @Override
    public Optional<String> refusal(Filing filing, RegisterDeclaration register) {
        return Optional.empty();
    }
}
