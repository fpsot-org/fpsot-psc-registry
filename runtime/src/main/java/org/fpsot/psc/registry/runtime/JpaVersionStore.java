// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.persistence.EntityManager;

import org.fpsot.psc.registry.model.Asset;
import org.fpsot.psc.registry.model.Encumbrance;
import org.fpsot.psc.registry.model.Entitlement;
import org.fpsot.psc.registry.model.Entity;
import org.fpsot.psc.registry.model.OwnerGroup;
import org.fpsot.psc.registry.model.PleasureCraft;
import org.fpsot.psc.registry.rules.RowVersion;
import org.fpsot.psc.registry.runtime.entity.AssetVersionEntity;
import org.fpsot.psc.registry.runtime.entity.DestroyedRowEntity;
import org.fpsot.psc.registry.runtime.entity.EncumbranceVersionEntity;
import org.fpsot.psc.registry.runtime.entity.EntitlementVersionEntity;
import org.fpsot.psc.registry.runtime.entity.OwnerGroupVersionEntity;
import org.fpsot.psc.registry.runtime.entity.RowColumns;
import org.fpsot.psc.registry.runtime.entity.VersionColumns;

import io.quarkus.hibernate.orm.PersistenceUnit;

/** The version tables in the persistence unit {@code registry}, rewritten from the replay (REG-043). */
@ApplicationScoped
class JpaVersionStore implements VersionStore {

    /** The scheme of the hull serial number, which gets a typed column. */
    static final String HULL_SERIAL = "hull-serial-number";

    private static final List<String> TABLES = List.of("AssetVersionEntity", "OwnerGroupVersionEntity",
            "EntitlementVersionEntity", "EncumbranceVersionEntity", "DestroyedRowEntity");

    private final Instance<EntityManager> em;
    private volatile EntityManager resolved;

    JpaVersionStore(@PersistenceUnit("registry") Instance<EntityManager> em) {
        this.em = em;
    }

    /** Looks the persistence unit up on first use, so that the bean exists while the unit is inactive. */
    private EntityManager em() {
        EntityManager e = resolved;
        if (e == null) {
            e = em.get();
            resolved = e;
        }
        return e;
    }

    @Override
    public void replace(String registerCode, List<RowVersion> versions, Instant recordedAt) {
        for (String table : TABLES) {
            em().createQuery("delete from " + table + " v where v.registerCode = :r").setParameter("r", registerCode)
                    .executeUpdate();
        }
        Map<String, Integer> numbers = new HashMap<>();
        for (RowVersion v : versions) {
            int no = numbers.merge(v.kind().code() + "/" + v.id(), 1, Integer::sum);
            VersionColumns e = switch (v.row()) {
                case null -> destroyed(v);
                case Asset a -> asset(a);
                case OwnerGroup g -> ownerGroup(g);
                case Entitlement n -> entitlement(n);
                case Encumbrance c -> encumbrance(c);
                default -> throw new IllegalStateException("not a row of the registry: " + v.row().getClass());
            };
            e.registerCode = registerCode;
            e.entityId = UUID.fromString(v.id());
            e.versionNo = no;
            e.createdByFiling = UUID.fromString(v.createdByFiling());
            e.validFrom = v.validFrom();
            e.endedByFiling = v.endedByFiling() == null ? null : UUID.fromString(v.endedByFiling());
            e.validTo = v.validTo();
            e.recordFrom = recordedAt;
            if (e instanceof RowColumns r) {
                r.rowDocument = Json.write(v.row());
                Entity entity = (Entity) v.row();
                r.extensions = entity.extensions() == null || entity.extensions().extra().isEmpty() ? null
                        : Json.write(entity.extensions().extra());
            }
            em().persist(e);
        }
    }

    private static DestroyedRowEntity destroyed(RowVersion v) {
        DestroyedRowEntity e = new DestroyedRowEntity();
        e.kind = v.kind().code();
        return e;
    }

    private static AssetVersionEntity asset(Asset a) {
        AssetVersionEntity e = new AssetVersionEntity();
        e.assetKind = a.assetKind();
        e.hullSerial = a.identifiers().stream().filter(i -> i.scheme().equals(HULL_SERIAL)).map(i -> i.value())
                .findFirst().orElse(null);
        if (a instanceof PleasureCraft p) {
            e.propulsion = p.propulsion();
            e.enginePowerKw = decimal(p.enginePowerKw());
            e.lengthMeters = decimal(p.lengthMeters());
        }
        return e;
    }

    private static OwnerGroupVersionEntity ownerGroup(OwnerGroup g) {
        OwnerGroupVersionEntity e = new OwnerGroupVersionEntity();
        e.assetId = UUID.fromString(g.assetId());
        e.tenancy = g.tenancy();
        return e;
    }

    private static EntitlementVersionEntity entitlement(Entitlement n) {
        EntitlementVersionEntity e = new EntitlementVersionEntity();
        e.entitlementClass = n.entitlementClass();
        e.numberValue = n.number().value();
        e.numberSearchKey = n.number().searchKey();
        e.validityStart = n.validity().start();
        e.validityEnd = n.validity().end();
        e.lifecycleState = n.lifecycleState();
        return e;
    }

    private static EncumbranceVersionEntity encumbrance(Encumbrance c) {
        EncumbranceVersionEntity e = new EncumbranceVersionEntity();
        e.encumbranceType = c.encumbranceType();
        e.assetId = c.assetId() == null ? null : UUID.fromString(c.assetId());
        e.entitlementId = c.entitlementId() == null ? null : UUID.fromString(c.entitlementId());
        return e;
    }

    private static BigDecimal decimal(String value) {
        if (value == null) {
            return null;
        }
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
