// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime.entity;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** A version of an entitlement, such as a license. */
@Entity
@Table(name = "entitlement_version", schema = "registry")
public class EntitlementVersionEntity extends RowColumns {

    /** Creates an empty entity, for JPA. */
    public EntitlementVersionEntity() {
    }

    /** The entitlement class. */
    @Column(name = "entitlement_class", nullable = false)
    public String entitlementClass;

    /** The number, as printed. */
    @Column(name = "number_value", nullable = false)
    public String numberValue;

    /** The normalized number. */
    @Column(name = "number_search_key", nullable = false)
    public String numberSearchKey;

    /** The first day of the validity. */
    @Column(name = "validity_start", nullable = false)
    public LocalDate validityStart;

    /** The day the validity ends, excluded. */
    @Column(name = "validity_end")
    public LocalDate validityEnd;

    /** The act state of the lifecycle. */
    @Column(name = "lifecycle_state", nullable = false)
    public String lifecycleState;
}
