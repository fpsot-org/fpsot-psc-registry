// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import java.util.Objects;

import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.ProcessingStatus;

/**
 * The result of a request to complete or reject a filing (REG-024).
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
     * The register refused the request: the filing did not change.
     *
     * @param reason why the register refused
     * @param message a sentence for the problem details
     */
    record Refused(RefusalReason reason, String message) implements CompletionResult {

        /**
         * Creates the result: a missing value is rejected.
         */
        public Refused {
            Objects.requireNonNull(reason, "reason");
            Objects.requireNonNull(message, "message");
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
