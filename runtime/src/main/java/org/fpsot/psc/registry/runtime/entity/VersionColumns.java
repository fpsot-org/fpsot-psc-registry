// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;

/** The columns that every version table shares (REG-041). */
@MappedSuperclass
public abstract class VersionColumns {

    /** Creates the columns of an entity, for JPA. */
    protected VersionColumns() {
    }

    /** The surrogate id. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    /** The register code. */
    @Column(name = "register_code", nullable = false)
    public String registerCode;

    /** The id of the row. */
    @Column(name = "entity_id", nullable = false)
    public UUID entityId;

    /** The number of the version of the row, from 1. */
    @Column(name = "version_no", nullable = false)
    public int versionNo;

    /** The filing that opened the version. */
    @Column(name = "created_by_filing", nullable = false)
    public UUID createdByFiling;

    /** The start of the version. */
    @Column(name = "valid_from", nullable = false)
    public Instant validFrom;

    /** The filing that ended the version. */
    @Column(name = "ended_by_filing")
    public UUID endedByFiling;

    /** The end of the version, excluded. */
    @Column(name = "valid_to")
    public Instant validTo;

    /** The record time from which the register held the version: the completion instant that opened it. */
    @Column(name = "record_from", nullable = false)
    public Instant recordFrom;

    /** The record time from which the register no longer held the version, or {@code null} while it holds it. */
    @Column(name = "record_to")
    public Instant recordTo;
}
