// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.List;
import java.util.Objects;

/**
 * Mirrors the LinkML class {@code LogShard} of the registry model, version 0.2.0.
 *
 * @param origin the slot {@code origin}, of LinkML type {@code string}, required
 * @param leaves the slot {@code leaves}, of LinkML type {@code Sha256Digest}, a list that is never null
 * @param checkpoints the slot {@code checkpoints}, of LinkML class {@code Checkpoint}, a list that is never null
 */
public record LogShard(String origin, List<String> leaves, List<Checkpoint> checkpoints) {

    /**
     * Creates the record: a missing required value is rejected and a missing list becomes an empty list.
     */
    public LogShard {
        Objects.requireNonNull(origin, "origin");
        leaves = leaves == null ? List.of() : List.copyOf(leaves);
        checkpoints = checkpoints == null ? List.of() : List.copyOf(checkpoints);
    }
}
