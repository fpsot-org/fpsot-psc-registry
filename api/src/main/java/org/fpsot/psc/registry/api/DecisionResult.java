// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import java.util.List;
import java.util.Objects;

/**
 * The result of a decision, exactly one of the four kinds of DEC-024.
 *
 * <p>
 * Each kind carries the id of the decision record that the decision service kept, under DEC-040; the register stores
 * that id in the {@code decisionIds} of the filing. A failure to compute is an exception, never a result (DEC-070).
 */
public sealed interface DecisionResult {

    /**
     * Returns the id of the decision record.
     *
     * @return the record id
     */
    String recordId();

    /**
     * The kind {@code decided}: the rules reached an outcome.
     *
     * @param recordId the id of the decision record
     * @param outcome the outcome, such as {@code granted}, {@code refused} or {@code partly-granted}
     */
    record Decided(String recordId, String outcome) implements DecisionResult {

        /**
         * Creates the result: a missing value is rejected.
         */
        public Decided {
            Objects.requireNonNull(recordId, "recordId");
            Objects.requireNonNull(outcome, "outcome");
        }
    }

    /**
     * The kind {@code referred}: a person must decide.
     *
     * @param recordId the id of the decision record
     */
    record Referred(String recordId) implements DecisionResult {

        /**
         * Creates the result: a missing value is rejected.
         */
        public Referred {
            Objects.requireNonNull(recordId, "recordId");
        }
    }

    /**
     * The kind {@code insufficient-information}: a fact that the rules need is missing.
     *
     * @param recordId the id of the decision record
     * @param missingFacts the name of each missing fact
     */
    record InsufficientInformation(String recordId, List<String> missingFacts) implements DecisionResult {

        /**
         * Creates the result: a missing value is rejected.
         */
        public InsufficientInformation {
            Objects.requireNonNull(recordId, "recordId");
            missingFacts = missingFacts == null ? List.of() : List.copyOf(missingFacts);
        }
    }

    /**
     * The kind {@code not-applicable}: the rules do not cover the case or the effective date.
     *
     * @param recordId the id of the decision record
     */
    record NotApplicable(String recordId) implements DecisionResult {

        /**
         * Creates the result: a missing value is rejected.
         */
        public NotApplicable {
            Objects.requireNonNull(recordId, "recordId");
        }
    }
}
