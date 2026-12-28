// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime.entity;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** A version of an owner group. */
@Entity
@Table(name = "owner_group_version", schema = "registry")
public class OwnerGroupVersionEntity extends RowColumns {

    /** Creates an empty entity, for JPA. */
    public OwnerGroupVersionEntity() {
    }

    /** The asset that the group owns. */
    @Column(name = "asset_id", nullable = false)
    public UUID assetId;

    /** The tenancy of the group. */
    @Column(name = "tenancy", nullable = false)
    public String tenancy;
}
