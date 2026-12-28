// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import java.util.Objects;

import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.ProcessingStatus;

/**
 * The result of a withdrawal of a filing by its filer, a change of processing status and never a deletion (REG-104).
 */
public sealed interface WithdrawResult {

    /**
     * The filing is withdrawn; it changes no row.
     *
     * @param filing the withdrawn filing
     */
    record Withdrawn(Filing filing) implements WithdrawResult {

        /**
         * Creates the result: a missing filing, or one that is not withdrawn, is rejected.
         */
        public Withdrawn {
            Objects.requireNonNull(filing, "filing");
            if (filing.processingStatus() != ProcessingStatus.WITHDRAWN) {
                throw new IllegalArgumentException("the filing must be withdrawn: " + filing.processingStatus().code());
            }
        }
    }

    /**
     * The withdrawal is not allowed, such as after a final status: the filing did not change.
     *
     * @param reason why the register refused
     */
    record Refused(String reason) implements WithdrawResult {

        /**
         * Creates the result: a missing reason is rejected.
         */
        public Refused {
            Objects.requireNonNull(reason, "reason");
        }
    }
}
