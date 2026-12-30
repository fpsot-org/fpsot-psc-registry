// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.Objects;

/**
 * Mirrors the LinkML class {@code Checkpoint} of the registry model, version 0.2.0.
 *
 * @param treeSize the slot {@code treeSize}, of LinkML type {@code integer}, required
 * @param rootHash the slot {@code rootHash}, of LinkML type {@code Sha256Digest}, required
 */
public record Checkpoint(long treeSize, String rootHash) {

    /**
     * Creates the record: a missing required value is rejected.
     */
    public Checkpoint {
        Objects.requireNonNull(rootHash, "rootHash");
    }
}
