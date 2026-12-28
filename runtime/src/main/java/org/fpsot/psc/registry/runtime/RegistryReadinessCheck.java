// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;
import java.util.function.Supplier;

import javax.sql.DataSource;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.HealthCheckResponseBuilder;
import org.eclipse.microprofile.health.Readiness;

import io.quarkus.arc.InjectableInstance;
import io.quarkus.arc.properties.IfBuildProperty;

/**
 * Ready when the profiles of the registers are loaded and the datasource {@code registry} answers (CAP-405).
 *
 * <p>
 * The check exists in embedded mode only; in remote mode the registry runs elsewhere. An inactive datasource, such as
 * one without a URL, makes the capability not ready instead of failing the startup.
 */
@Readiness
@ApplicationScoped
@IfBuildProperty(name = "fpsot.registry.mode", stringValue = "embedded", enableIfMissing = true)
class RegistryReadinessCheck implements HealthCheck {

    /** The name of the check, which carries the id of the capability. */
    static final String NAME = "fpsot-psc-registry";

    private final RegistryCatalog catalog;
    private final Supplier<Optional<DataSource>> dataSource;

    @Inject
    RegistryReadinessCheck(RegistryCatalog catalog,
            @io.quarkus.agroal.DataSource("registry") InjectableInstance<DataSource> dataSource) {
        this(catalog, () -> dataSource.listActive().stream().findFirst());
    }

    /**
     * Creates the check.
     *
     * @param catalog the catalog of the registers
     * @param dataSource supplies the datasource {@code registry}, or nothing when it is inactive
     */
    RegistryReadinessCheck(RegistryCatalog catalog, Supplier<Optional<DataSource>> dataSource) {
        this.catalog = catalog;
        this.dataSource = dataSource;
    }

    @Override
    public HealthCheckResponse call() {
        HealthCheckResponseBuilder b = HealthCheckResponse.named(NAME).withData("registers",
                String.join(",", catalog.registerCodes()));
        Optional<DataSource> active = dataSource.get();
        if (active.isEmpty()) {
            return b.down().withData("datasource", "inactive").build();
        }
        try (Connection c = active.get().getConnection()) {
            return b.status(!catalog.registerCodes().isEmpty() && c.isValid(2)).build();
        } catch (SQLException e) {
            return b.down().withData("datasource", e.getMessage()).build();
        }
    }
}
