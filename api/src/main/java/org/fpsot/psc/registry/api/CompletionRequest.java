// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

import org.fpsot.psc.registry.model.ProcessingStatus;

/**
 * A request of a registrar to complete or reject a filing (REG-024).
 *
 * <p>
 * A withdrawal is not a completion: it goes through {@link FilingService#withdraw}.
 *
 * @param target the final status asked for: completed or rejected
 * @param actor the registrar who acts
 * @param reason why, required for a rejection, otherwise {@code null} or a note
 */
public record CompletionRequest(ProcessingStatus target, Actor actor, String reason) {

    private static final Set<ProcessingStatus> TARGETS = EnumSet.of(ProcessingStatus.COMPLETED,
            ProcessingStatus.REJECTED);

    /**
     * Creates the request: a missing value, a target other than completed or rejected, or a rejection without a
     * reason is rejected.
     */
    public CompletionRequest {
        Objects.requireNonNull(target, "target");
        if (!TARGETS.contains(target)) {
            throw new IllegalArgumentException("target must be completed or rejected: " + target.code());
        }
        Objects.requireNonNull(actor, "actor");
        if (target == ProcessingStatus.REJECTED && (reason == null || reason.isBlank())) {
            throw new IllegalArgumentException("a rejection needs a reason");
        }
    }
}
