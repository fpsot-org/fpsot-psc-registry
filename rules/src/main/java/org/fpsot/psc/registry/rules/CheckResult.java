// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import java.util.Objects;

/**
 * Holds the result of one point of the verification of a chain (REG-032).
 *
 * @param id the short name of the point, one of {@link ChainVerifier#CHECKS}
 * @param passed whether the point holds
 * @param message what was checked, or each failure found
 */
public record CheckResult(String id, boolean passed, String message) {

    /**
     * Creates the record: the name and the message are required.
     */
    public CheckResult {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(message, "message");
    }
}
