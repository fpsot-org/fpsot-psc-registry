// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import java.util.Objects;

/**
 * A filing breaks a rule of the registry: the register rejects it, with this reason (REG-024, REG-026).
 *
 * <p>
 * This is the one exception of the rules module that means a refusal. A register seals a rejection only for it; any
 * other exception is a fault, which fails the request and leaves the filing open.
 */
public final class RuleViolation extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the violation.
     *
     * @param reason the reason of the rejection, for the person who filed
     */
    public RuleViolation(String reason) {
        super(Objects.requireNonNull(reason, "reason"));
    }

    /**
     * Returns the reason of the rejection.
     *
     * @return the reason
     */
    public String reason() {
        return getMessage();
    }
}
