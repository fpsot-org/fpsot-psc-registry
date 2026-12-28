// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import java.util.List;
import java.util.Objects;

import org.fpsot.psc.registry.model.Filing;

/**
 * The result of a submission of a filing under an idempotency key (REG-104, API-060, CAP-503).
 *
 * <p>
 * A REST adapter maps {@link Accepted} to 201, {@link Duplicate} to the first answer, {@link Conflict} to 422,
 * {@link InFlight} to 409 and {@link Invalid} to 422 with the problems.
 */
public sealed interface SubmitResult {

    /**
     * The register stored the filing in its initial processing status.
     *
     * @param stored the filing as stored, with its id
     */
    record Accepted(Filing stored) implements SubmitResult {

        /**
         * Creates the result: a missing filing is rejected.
         */
        public Accepted {
            Objects.requireNonNull(stored, "stored");
        }
    }

    /**
     * The key came back with the same request: the register stored nothing new and repeats the first answer.
     *
     * @param stored the filing that the first request stored
     */
    record Duplicate(Filing stored) implements SubmitResult {

        /**
         * Creates the result: a missing filing is rejected.
         */
        public Duplicate {
            Objects.requireNonNull(stored, "stored");
        }
    }

    /**
     * The key came back with another request: the register stored nothing.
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
     * The key came back while the first request was still running: the register stored nothing.
     *
     * @param firstFilingId the id of the filing that the first request is creating
     */
    record InFlight(String firstFilingId) implements SubmitResult {

        /**
         * Creates the result: a missing value is rejected.
         */
        public InFlight {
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
