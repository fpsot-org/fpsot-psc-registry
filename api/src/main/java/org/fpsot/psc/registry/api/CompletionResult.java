// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import java.util.Objects;

import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.ProcessingStatus;

/**
 * The result of a request to bring a filing to a final processing status (REG-024).
 */
public sealed interface CompletionResult {

    /**
     * The filing is completed: the register sealed it, chained it and emitted its events.
     *
     * @param filing the completed filing, with its sequence, commitment link and completion instant
     */
    record Completed(Filing filing) implements CompletionResult {

        /**
         * Creates the result: a missing filing, or one that is not completed, is rejected.
         */
        public Completed {
            requireStatus(filing, ProcessingStatus.COMPLETED);
        }
    }

    /**
     * The registrar rejected the filing; it changes no row.
     *
     * @param filing the rejected filing
     * @param reason why the registrar rejected it
     */
    record Rejected(Filing filing, String reason) implements CompletionResult {

        /**
         * Creates the result: a missing value, or a filing that is not rejected, is rejected.
         */
        public Rejected {
            requireStatus(filing, ProcessingStatus.REJECTED);
            Objects.requireNonNull(reason, "reason");
        }
    }

    /**
     * The registrar withdrew the filing before completion; it changes no row.
     *
     * @param filing the withdrawn filing
     */
    record Withdrawn(Filing filing) implements CompletionResult {

        /**
         * Creates the result: a missing filing, or one that is not withdrawn, is rejected.
         */
        public Withdrawn {
            requireStatus(filing, ProcessingStatus.WITHDRAWN);
        }
    }

    /**
     * The transition is not allowed, such as from a final status: the filing did not change.
     *
     * @param reason why the register refused
     */
    record Refused(String reason) implements CompletionResult {

        /**
         * Creates the result: a missing reason is rejected.
         */
        public Refused {
            Objects.requireNonNull(reason, "reason");
        }
    }

    private static void requireStatus(Filing filing, ProcessingStatus status) {
        Objects.requireNonNull(filing, "filing");
        if (filing.processingStatus() != status) {
            throw new IllegalArgumentException(
                    "the filing must be " + status.code() + ": " + filing.processingStatus().code());
        }
    }
}
