// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.notice.runtime;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

import javax.sql.DataSource;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Readiness;

import io.quarkus.arc.InjectableInstance;

/** Ready when the datasource {@code notice} answers; the name of the check carries the id of the capability. */
@Readiness
@ApplicationScoped
public class NoticeReadinessCheck implements HealthCheck {

    /** The name of the check. */
    public static final String NAME = "fpsot-psc-notice";

    private final InjectableInstance<DataSource> dataSource;

    @Inject
    NoticeReadinessCheck(@io.quarkus.agroal.DataSource("notice") InjectableInstance<DataSource> dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public HealthCheckResponse call() {
        Optional<DataSource> active = dataSource.listActive().stream().findFirst();
        if (active.isEmpty()) {
            return HealthCheckResponse.named(NAME).down().withData("datasource", "inactive").build();
        }
        try (Connection c = active.get().getConnection()) {
            return HealthCheckResponse.named(NAME).status(c.isValid(2)).build();
        } catch (SQLException e) {
            return HealthCheckResponse.named(NAME).down().withData("datasource", e.getMessage()).build();
        }
    }
}
