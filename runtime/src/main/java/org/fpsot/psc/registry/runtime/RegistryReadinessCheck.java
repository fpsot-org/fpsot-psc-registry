// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.sql.Connection;
import java.sql.SQLException;

import javax.sql.DataSource;

import jakarta.enterprise.context.ApplicationScoped;

import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.HealthCheckResponseBuilder;
import org.eclipse.microprofile.health.Readiness;

/** Ready when the profiles of the registers are loaded and the datasource {@code registry} answers (CAP-405). */
@Readiness
@ApplicationScoped
class RegistryReadinessCheck implements HealthCheck {

    /** The name of the check, which carries the id of the capability. */
    static final String NAME = "fpsot-psc-registry";

    private final RegistryCatalog catalog;
    private final DataSource dataSource;

    RegistryReadinessCheck(RegistryCatalog catalog, @io.quarkus.agroal.DataSource("registry") DataSource dataSource) {
        this.catalog = catalog;
        this.dataSource = dataSource;
    }

    @Override
    public HealthCheckResponse call() {
        HealthCheckResponseBuilder b = HealthCheckResponse.named(NAME).withData("registers",
                String.join(",", catalog.registerCodes()));
        try (Connection c = dataSource.getConnection()) {
            return b.status(!catalog.registerCodes().isEmpty() && c.isValid(2)).build();
        } catch (SQLException e) {
            return b.down().withData("datasource", e.getMessage()).build();
        }
    }
}
