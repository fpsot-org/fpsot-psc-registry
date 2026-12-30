// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.ColumnTransformer;

/** The tombstone of a destroyed filing: what the chain and the replay still need, and no row value (REG-094). */
@Entity
@Table(name = "tombstone", schema = "registry")
public class TombstoneEntity {

    /** Creates an empty entity, for JPA. */
    public TombstoneEntity() {
    }

    /** The id of the destroyed filing. */
    @Id
    @Column(name = "filing_id")
    public UUID filingId;

    /** The register code. */
    @Column(name = "register_code", nullable = false)
    public String registerCode;

    /** The sequence of the destroyed filing. */
    @Column(name = "sequence", nullable = false)
    public long sequence;

    /** The destruction filing. */
    @Column(name = "destroyed_by_filing", nullable = false)
    public UUID destroyedByFiling;

    /** The completion instant of the destroyed filing. */
    @Column(name = "completed_at", nullable = false)
    public Instant completedAt;

    /** The canonical JSON of the tombstone. */
    @Column(name = "document", nullable = false, columnDefinition = "jsonb")
    @ColumnTransformer(write = "?::jsonb")
    public String document;
}
