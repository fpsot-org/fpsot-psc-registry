// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import java.util.Map;
import java.util.Objects;

/**
 * A request for a decision of a decision type about a filing (REG-026, DEC-020).
 *
 * @param decisionType the code of the decision type
 * @param registerCode the register of the filing
 * @param filingId the filing the decision is about
 * @param facts the input facts by name; a map without {@code null} keys or values
 */
public record DecisionRequest(String decisionType, String registerCode, String filingId, Map<String, Object> facts) {

    /**
     * Creates the request: a missing value, or a {@code null} key or value among the facts, is rejected.
     */
    public DecisionRequest {
        Objects.requireNonNull(decisionType, "decisionType");
        Objects.requireNonNull(registerCode, "registerCode");
        Objects.requireNonNull(filingId, "filingId");
        facts = facts == null ? Map.of() : Map.copyOf(facts);
    }
}
