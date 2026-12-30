// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime.entity;

import java.io.Serializable;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** An unsigned checkpoint of a shard of the stand-in log (REG-032). */
@Entity
@Table(name = "log_checkpoint", schema = "registry")
public class LogCheckpointEntity {

    /** Creates an empty entity, for JPA. */
    public LogCheckpointEntity() {
    }

    /** The shard and the tree size. */
    @EmbeddedId
    public Key id;

    /** The root hash, in hex. */
    @Column(name = "root_hash", nullable = false)
    public String rootHash;

    /** The key of a checkpoint. */
    @Embeddable
    public static class Key implements Serializable {

        private static final long serialVersionUID = 1L;

        /** The origin of the shard. */
        @Column(name = "shard", nullable = false)
        public String shard;

        /** The number of leaves that the checkpoint covers. */
        @Column(name = "tree_size", nullable = false)
        public long treeSize;

        /** Creates an empty key, for JPA. */
        public Key() {
        }

        /**
         * Creates a key.
         *
         * @param shard the origin of the shard
         * @param treeSize the tree size
         */
        public Key(String shard, long treeSize) {
            this.shard = shard;
            this.treeSize = treeSize;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Key k && Objects.equals(shard, k.shard) && treeSize == k.treeSize;
        }

        @Override
        public int hashCode() {
            return Objects.hash(shard, treeSize);
        }
    }
}
