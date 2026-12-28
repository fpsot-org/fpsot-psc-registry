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
 * A withdrawal is not a completion: it goes through {@link FilingService#withdraw}. The request names no actor: the
 * registrar is the security identity of the request, through {@link CurrentActor} (REG-025).
 *
 * @param target the final status asked for: completed or rejected
 * @param reason why, required for a rejection, otherwise {@code null} or a note
 */
public record CompletionRequest(ProcessingStatus target, String reason) {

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
        if (target == ProcessingStatus.REJECTED && (reason == null || reason.isBlank())) {
            throw new IllegalArgumentException("a rejection needs a reason");
        }
    }
}
