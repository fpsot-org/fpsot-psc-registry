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

/** An entry of the chain of a register (REG-030); it outlives the content of its filing. */
@Entity
@Table(name = "chain_entry", schema = "registry")
public class ChainEntryEntity {

    /** Creates an empty entity, for JPA. */
    public ChainEntryEntity() {
    }

    /** The register code and the sequence. */
    @EmbeddedId
    public Key id;

    /** The filing id. */
    @Column(name = "filing_id", nullable = false)
    public UUID filingId;

    /** The commitment, in hex. */
    @Column(name = "commitment", nullable = false)
    public String commitment;

    /** The key of a chain entry. */
    @Embeddable
    public static class Key implements Serializable {

        private static final long serialVersionUID = 1L;

        /** The register code. */
        @Column(name = "register_code", nullable = false)
        public String registerCode;

        /** The sequence. */
        @Column(name = "sequence", nullable = false)
        public long sequence;

        /** Creates an empty key, for JPA. */
        public Key() {
        }

        /**
         * Creates a key.
         *
         * @param registerCode the register code
         * @param sequence the sequence
         */
        public Key(String registerCode, long sequence) {
            this.registerCode = registerCode;
            this.sequence = sequence;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Key k && Objects.equals(registerCode, k.registerCode) && sequence == k.sequence;
        }

        @Override
        public int hashCode() {
            return Objects.hash(registerCode, sequence);
        }
    }
}
