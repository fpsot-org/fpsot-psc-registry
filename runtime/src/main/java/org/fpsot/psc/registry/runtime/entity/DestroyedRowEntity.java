// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** A version that only destroyed content supported: its row has no value left (REG-095). */
@Entity
@Table(name = "destroyed_row", schema = "registry")
public class DestroyedRowEntity extends VersionColumns {

    /** Creates an empty entity, for JPA. */
    public DestroyedRowEntity() {
    }

    /** The kind code of the row. */
    @Column(name = "kind", nullable = false)
    public String kind;
}
