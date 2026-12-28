// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime.entity;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** The salt of a sealed filing, kept apart so that it dies with the content (LOG-031, LOG-081). */
@Entity
@Table(name = "filing_salt", schema = "registry")
public class FilingSaltEntity {

    /** Creates an empty entity, for JPA. */
    public FilingSaltEntity() {
    }

    /** The filing id. */
    @Id
    @Column(name = "filing_id")
    public UUID filingId;

    /** The salt. */
    @Column(name = "salt", nullable = false)
    public byte[] salt;
}
