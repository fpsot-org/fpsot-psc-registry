// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime.entity;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** A leaf of a shard of the stand-in log (REG-032). */
@Entity
@Table(name = "log_leaf", schema = "registry")
public class LogLeafEntity {

    /** Creates an empty entity, for JPA. */
    public LogLeafEntity() {
    }

    /** The shard and the index. */
    @EmbeddedId
    public Key id;

    /** The commitment, in hex. */
    @Column(name = "commitment", nullable = false)
    public String commitment;

    /** The filing that the leaf commits to. */
    @Column(name = "filing_id", nullable = false)
    public UUID filingId;

    /** The key of a leaf. */
    @Embeddable
    public static class Key implements Serializable {

        private static final long serialVersionUID = 1L;

        /** The origin of the shard. */
        @Column(name = "shard", nullable = false)
        public String shard;

        /** The index of the leaf, from 0. */
        @Column(name = "leaf_index", nullable = false)
        public long leafIndex;

        /** Creates an empty key, for JPA. */
        public Key() {
        }

        /**
         * Creates a key.
         *
         * @param shard the origin of the shard
         * @param leafIndex the index
         */
        public Key(String shard, long leafIndex) {
            this.shard = shard;
            this.leafIndex = leafIndex;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Key k && Objects.equals(shard, k.shard) && leafIndex == k.leafIndex;
        }

        @Override
        public int hashCode() {
            return Objects.hash(shard, leafIndex);
        }
    }
}
