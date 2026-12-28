// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.ColumnTransformer;

/** A filing, with its canonical JSON and, once completed, its sealed bytes (REG-031). */
@Entity
@Table(name = "filing", schema = "registry")
public class FilingEntity {

    /** Creates an empty entity, for JPA. */
    public FilingEntity() {
    }

    /** The filing id. */
    @Id
    public UUID id;

    /** The register code. */
    @Column(name = "register_code", nullable = false)
    public String registerCode;

    /** The sequence, once the filing is completed. */
    @Column(name = "sequence")
    public Long sequence;

    /** The commitment of the previous entry of the chain. */
    @Column(name = "previous_commitment")
    public String previousCommitment;

    /** The filing type. */
    @Column(name = "filing_type", nullable = false)
    public String filingType;

    /** The category code. */
    @Column(name = "category", nullable = false)
    public String category;

    /** The processing status code. */
    @Column(name = "processing_status", nullable = false)
    public String processingStatus;

    /** The payment status. */
    @Column(name = "payment_status", nullable = false)
    public String paymentStatus;

    /** The review status. */
    @Column(name = "review_status", nullable = false)
    public String reviewStatus;

    /** The instant the register received the filing. */
    @Column(name = "submitted_at", nullable = false)
    public Instant submittedAt;

    /** The instant the filing takes effect. */
    @Column(name = "effective_at", nullable = false)
    public Instant effectiveAt;

    /** The instant the filing reached a final status. */
    @Column(name = "completed_at")
    public Instant completedAt;

    /** The filing that this one corrects. */
    @Column(name = "corrects")
    public UUID corrects;

    /** The account that filed. */
    @Column(name = "actor_id", nullable = false)
    public String actorId;

    /** The idempotency key of the submission. */
    @Column(name = "idempotency_key", nullable = false)
    public String idempotencyKey;

    /** The reason of a rejection. */
    @Column(name = "rejection_reason")
    public String rejectionReason;

    /** The canonical JSON of the filing. */
    @Column(name = "document", nullable = false, columnDefinition = "jsonb")
    @ColumnTransformer(write = "?::jsonb")
    public String document;

    /** The exact bytes that the commitment covers, once sealed. */
    @Column(name = "sealed_bytes")
    public byte[] sealedBytes;
}
