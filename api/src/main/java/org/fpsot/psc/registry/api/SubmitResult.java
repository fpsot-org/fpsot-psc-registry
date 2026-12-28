// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import java.util.List;
import java.util.Objects;

import org.fpsot.psc.registry.model.Filing;

/**
 * The result of a submission of a filing (REG-104, API-060).
 *
 * <p>
 * A REST adapter maps {@link Accepted} to 201, {@link Duplicate} to the first answer, {@link Conflict} to 422 and
 * {@link Invalid} to 422 with the problems (CAP-503).
 */
public sealed interface SubmitResult {

    /**
     * The register stored the filing in its initial processing status.
     *
     * @param filingId the id of the filing
     * @param stored the filing as stored
     */
    record Accepted(String filingId, Filing stored) implements SubmitResult {

        /**
         * Creates the result: a missing value, or a filing id that disagrees with the stored filing, is rejected.
         */
        public Accepted {
            Objects.requireNonNull(filingId, "filingId");
            Objects.requireNonNull(stored, "stored");
            if (!filingId.equals(stored.id())) {
                throw new IllegalArgumentException("filingId must be the id of the stored filing: " + filingId);
            }
        }
    }

    /**
     * The key came back with the same request: the register stored nothing new and names the first filing.
     *
     * @param firstFilingId the id of the filing that the first request created
     */
    record Duplicate(String firstFilingId) implements SubmitResult {

        /**
         * Creates the result: a missing value is rejected.
         */
        public Duplicate {
            Objects.requireNonNull(firstFilingId, "firstFilingId");
        }
    }

    /**
     * The key came back with another request: the register stored nothing and names the first filing.
     *
     * @param firstFilingId the id of the filing that the first request created
     */
    record Conflict(String firstFilingId) implements SubmitResult {

        /**
         * Creates the result: a missing value is rejected.
         */
        public Conflict {
            Objects.requireNonNull(firstFilingId, "firstFilingId");
        }
    }

    /**
     * The request breaks a rule of the pack, of the profile or of the state: the register stored nothing.
     *
     * @param problems one message for each broken rule, at least one
     */
    record Invalid(List<String> problems) implements SubmitResult {

        /**
         * Creates the result: a missing or empty list is rejected.
         */
        public Invalid {
            problems = List.copyOf(Objects.requireNonNull(problems, "problems"));
            if (problems.isEmpty()) {
                throw new IllegalArgumentException("problems must hold at least one message");
            }
        }
    }
}
