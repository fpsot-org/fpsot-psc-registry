// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import org.fpsot.psc.registry.model.Checkpoint;

/**
 * The provider type of the seal and the transparency log of a register (REG-031, REG-032).
 *
 * <p>
 * The local default of this release is the stand-in of the fixtures: the sealed bytes are the canonical bytes, and the
 * log is an RFC 6962 tree for each shard with unsigned checkpoints. It claims no profile of the log specification.
 *
 * <p>
 * A provider type; its implementation joins the transaction of the port operation that calls it.
 */
public interface SealAndLog {

    /**
     * Seals the canonical bytes of a completed filing and appends its commitment to the log.
     *
     * <p>
     * Not idempotent, and called without a key: the runtime calls it inside the transaction that completes a filing,
     * and dedupes by the filing id. Each call draws a new salt and appends a new entry.
     *
     * @param filingId the filing, which names the seal and its salt for a later destruction
     * @param canonical the canonical bytes of the filing
     * @return the salt, the commitment and the log entry
     */
    @Idempotent(false)
    Seal seal(String filingId, byte[] canonical);

    /**
     * Returns the latest checkpoint of a shard of the log.
     *
     * @param shard the origin of the shard, such as {@code registry.example.org/pleasure-craft-licenses-2026}
     * @return the size and the root hash of the tree
     */
    Checkpoint checkpoint(String shard);
}
