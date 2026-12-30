// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.ColumnTransformer;

/** An extract that a register issued, with the commitment over its canonical form (REG-082). */
@Entity
@Table(name = "extract", schema = "registry")
public class ExtractEntity {

    /** Creates an empty entity, for JPA. */
    public ExtractEntity() {
    }

    /** The id of the extract. */
    @Id
    public UUID id;

    /** The register code. */
    @Column(name = "register_code", nullable = false)
    public String registerCode;

    /** The extract type. */
    @Column(name = "extract_type", nullable = false)
    public String extractType;

    /** The instant of issue. */
    @Column(name = "issued_at", nullable = false)
    public Instant issuedAt;

    /** The salt of the commitment. */
    @Column(name = "salt", nullable = false)
    public byte[] salt;

    /** The commitment, in hex. */
    @Column(name = "commitment", nullable = false)
    public String commitment;

    /** The canonical JSON of the extract. */
    @Column(name = "document", nullable = false, columnDefinition = "jsonb")
    @ColumnTransformer(write = "?::jsonb")
    public String document;
}
