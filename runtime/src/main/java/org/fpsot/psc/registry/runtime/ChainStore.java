// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.util.List;
import java.util.Optional;

import org.fpsot.psc.registry.model.ChainEntry;
import org.fpsot.psc.registry.model.Checkpoint;
import org.fpsot.psc.registry.model.Tombstone;

/** The chain of each register, its salts and tombstones, and the stand-in log (REG-030 to REG-032, REG-094). */
interface ChainStore {

    /**
     * Returns the last entry of the chain of a register.
     *
     * @param registerCode the register code
     * @return the entry, or empty when the chain is empty
     */
    Optional<ChainEntry> last(String registerCode);

    /**
     * Appends an entry to the chain.
     *
     * @param entry the entry
     */
    void append(ChainEntry entry);

    /**
     * Returns the chain of a register, in order of sequence.
     *
     * @param registerCode the register code
     * @return the entries
     */
    List<ChainEntry> chain(String registerCode);

    /**
     * Returns the chain entry of a filing.
     *
     * @param filingId the filing id
     * @return the entry, if the filing has one
     */
    Optional<ChainEntry> entry(String filingId);

    /**
     * Keeps the salt of a sealed filing.
     *
     * @param filingId the filing id
     * @param salt the salt
     */
    void saveSalt(String filingId, byte[] salt);

    /**
     * Stores a tombstone.
     *
     * @param tombstone the tombstone
     */
    void addTombstone(Tombstone tombstone);

    /**
     * Returns the tombstones of a register, in order of sequence.
     *
     * @param registerCode the register code
     * @return the tombstones
     */
    List<Tombstone> tombstones(String registerCode);

    /**
     * Returns the tombstone of a destroyed filing.
     *
     * @param filingId the filing id
     * @return the tombstone, if the filing was destroyed
     */
    Optional<Tombstone> tombstone(String filingId);

    /**
     * Appends a leaf to a shard of the log.
     *
     * @param shard the origin of the shard
     * @param commitment the commitment, in hex
     * @param filingId the filing that the leaf commits to
     * @return the index of the leaf in the shard, from 0
     */
    long appendLeaf(String shard, String commitment, String filingId);

    /**
     * Returns the leaves of a shard, in order.
     *
     * @param shard the origin of the shard
     * @return the commitments, in hex
     */
    List<String> leaves(String shard);

    /**
     * Returns the shards of a register, in order of year.
     *
     * @param registerCode the register code
     * @return the shard origins
     */
    List<String> shards(String registerCode);

    /**
     * Stores a checkpoint of a shard, unless the same checkpoint is already stored, even by a concurrent caller.
     *
     * @param shard the origin of the shard
     * @param checkpoint the checkpoint
     */
    void saveCheckpoint(String shard, Checkpoint checkpoint);

    /**
     * Returns the checkpoints of a shard, in order of size.
     *
     * @param shard the origin of the shard
     * @return the checkpoints
     */
    List<Checkpoint> checkpoints(String shard);
}
