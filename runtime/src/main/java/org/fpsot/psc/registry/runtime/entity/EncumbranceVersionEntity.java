// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime.entity;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** A version of an encumbrance. */
@Entity
@Table(name = "encumbrance_version", schema = "registry")
public class EncumbranceVersionEntity extends RowColumns {

    /** Creates an empty entity, for JPA. */
    public EncumbranceVersionEntity() {
    }

    /** The encumbrance type. */
    @Column(name = "encumbrance_type", nullable = false)
    public String encumbranceType;

    /** The encumbered asset. */
    @Column(name = "asset_id")
    public UUID assetId;

    /** The encumbered entitlement. */
    @Column(name = "entitlement_id")
    public UUID entitlementId;
}
