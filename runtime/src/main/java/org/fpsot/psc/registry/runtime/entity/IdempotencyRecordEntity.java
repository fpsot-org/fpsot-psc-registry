// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime.entity;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** The record of an idempotency key of a write (CAP-503). */
@Entity
@Table(name = "idempotency_record", schema = "registry")
public class IdempotencyRecordEntity {

    /** Creates an empty entity, for JPA. */
    public IdempotencyRecordEntity() {
    }

    /** The operation, the scope and the key. */
    @EmbeddedId
    public Key id;

    /** The SHA-256 of the canonical request, in hex. */
    @Column(name = "request_digest", nullable = false)
    public String requestDigest;

    /** The id of the record that the operation writes. */
    @Column(name = "target_id", nullable = false)
    public String targetId;

    /** Whether the operation committed. */
    @Column(name = "done", nullable = false)
    public boolean done;

    /** The instant of the reservation. */
    @Column(name = "reserved_at", nullable = false)
    public Instant reservedAt;

    /** The instant of the end. */
    @Column(name = "finished_at")
    public Instant finishedAt;

    /** The key of an idempotency record. */
    @Embeddable
    public static class Key implements Serializable {

        private static final long serialVersionUID = 1L;

        /** The operation. */
        @Column(name = "operation", nullable = false)
        public String operation;

        /** The scope of the key. */
        @Column(name = "scope", nullable = false)
        public String scope;

        /** The key. */
        @Column(name = "idempotency_key", nullable = false)
        public String idempotencyKey;

        /** Creates an empty key, for JPA. */
        public Key() {
        }

        /**
         * Creates a key.
         *
         * @param operation the operation
         * @param scope the scope
         * @param idempotencyKey the key
         */
        public Key(String operation, String scope, String idempotencyKey) {
            this.operation = operation;
            this.scope = scope;
            this.idempotencyKey = idempotencyKey;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Key k && Objects.equals(operation, k.operation) && Objects.equals(scope, k.scope)
                    && Objects.equals(idempotencyKey, k.idempotencyKey);
        }

        @Override
        public int hashCode() {
            return Objects.hash(operation, scope, idempotencyKey);
        }
    }
}
