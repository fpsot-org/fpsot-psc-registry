// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

import org.fpsot.psc.registry.model.ProcessingStatus;

/**
 * A request of a registrar to bring a filing to a final processing status (REG-024).
 *
 * @param target the final status asked for: completed, rejected or withdrawn
 * @param actorId the registrar who acts, an opaque identifier (IAM-091)
 * @param reason why, required for a rejection, otherwise {@code null} or a note
 */
public record CompletionRequest(ProcessingStatus target, String actorId, String reason) {

    private static final Set<ProcessingStatus> FINAL = EnumSet.of(ProcessingStatus.COMPLETED, ProcessingStatus.REJECTED,
            ProcessingStatus.WITHDRAWN);

    /**
     * Creates the request: a missing value, a target that is not final, or a rejection without a reason is rejected.
     */
    public CompletionRequest {
        Objects.requireNonNull(target, "target");
        if (!FINAL.contains(target)) {
            throw new IllegalArgumentException("target must be completed, rejected or withdrawn: " + target.code());
        }
        Codes.notBlank(actorId, "actorId");
        if (target == ProcessingStatus.REJECTED && (reason == null || reason.isBlank())) {
            throw new IllegalArgumentException("a rejection needs a reason");
        }
    }
}
