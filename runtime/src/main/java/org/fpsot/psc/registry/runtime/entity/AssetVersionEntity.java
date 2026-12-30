// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime.entity;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** A version of an asset, with the typed columns of a pleasure craft. */
@Entity
@Table(name = "asset_version", schema = "registry")
public class AssetVersionEntity extends RowColumns {

    /** Creates an empty entity, for JPA. */
    public AssetVersionEntity() {
    }

    /** The asset kind. */
    @Column(name = "asset_kind", nullable = false)
    public String assetKind;

    /** The hull serial number, as printed. */
    @Column(name = "hull_serial")
    public String hullSerial;

    /** The propulsion of a pleasure craft. */
    @Column(name = "propulsion")
    public String propulsion;

    /** The engine power of a pleasure craft, in kilowatts. */
    @Column(name = "engine_power_kw")
    public BigDecimal enginePowerKw;

    /** The length of a pleasure craft, in meters. */
    @Column(name = "length_meters")
    public BigDecimal lengthMeters;
}
