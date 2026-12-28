// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.ColumnTransformer;

/** A search that a register ran (REG-080). */
@Entity
@Table(name = "search_record", schema = "registry")
public class SearchRecordEntity {

    /** Creates an empty entity, for JPA. */
    public SearchRecordEntity() {
    }

    /** The id of the record. */
    @Id
    public UUID id;

    /** The register code. */
    @Column(name = "register_code", nullable = false)
    public String registerCode;

    /** The search mode. */
    @Column(name = "mode", nullable = false)
    public String mode;

    /** The instant of the search. */
    @Column(name = "executed_at", nullable = false)
    public Instant executedAt;

    /** The last sequence that the search saw. */
    @Column(name = "last_filing_sequence", nullable = false)
    public long lastFilingSequence;

    /** The canonical JSON of the record. */
    @Column(name = "document", nullable = false, columnDefinition = "jsonb")
    @ColumnTransformer(write = "?::jsonb")
    public String document;
}
