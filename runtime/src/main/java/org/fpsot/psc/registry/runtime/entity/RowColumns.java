// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;

import org.hibernate.annotations.ColumnTransformer;

/** The JSON columns of a version that holds a row. */
@MappedSuperclass
public abstract class RowColumns extends VersionColumns {

    /** Creates the columns of an entity, for JPA. */
    protected RowColumns() {
    }

    /** The canonical JSON of the row. */
    @Column(name = "row_document", nullable = false, columnDefinition = "jsonb")
    @ColumnTransformer(write = "?::jsonb")
    public String rowDocument;

    /** The extensions of the row, as JSON. */
    @Column(name = "extensions", columnDefinition = "jsonb")
    @ColumnTransformer(write = "?::jsonb")
    public String extensions;
}
