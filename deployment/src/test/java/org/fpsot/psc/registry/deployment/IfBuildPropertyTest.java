// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.deployment;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;

import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;

import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Readiness;
import org.fpsot.psc.registry.api.Clock;
import org.fpsot.psc.registry.api.FilingService;
import org.fpsot.psc.registry.api.RegisterCode;
import org.fpsot.psc.registry.runtime.LocalFilingService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusExtensionTest;
import io.smallrye.common.annotation.Identifier;

/**
 * CAP-206 and CAP-501: with no {@code fpsot.registry.mode} the embedded adapter is built ({@code enableIfMissing}).
 *
 * <p>
 * This test also boots the capability on a real database through Dev Services: Flyway migrates the schema, Hibernate
 * validates the mapping against it, and a read goes through the port.
 */
class IfBuildPropertyTest {

    @RegisterExtension
    static final QuarkusExtensionTest TEST = RegistryTests.extension(jar -> {
    })
            .overrideConfigKey("quarkus.devservices.enabled", "true")
            .overrideConfigKey("quarkus.datasource.devservices.enabled", "false")
            .overrideConfigKey("quarkus.datasource.registry.devservices.enabled", "true")
            .overrideConfigKey("quarkus.datasource.registry.devservices.image-name", "postgres:18")
            .overrideConfigKey("quarkus.hibernate-orm.registry.active", "true")
            .overrideConfigKey("quarkus.flyway.registry.migrate-at-start", "true")
            .overrideConfigKey("quarkus.hibernate-orm.registry.schema-management.strategy", "validate")
            .overrideConfigKey("fpsot.registry.clock", "fixed")
            .overrideConfigKey("fpsot.registry.clock-fixed-at", "2026-05-20T12:00:00Z");

    @Inject
    Instance<LocalFilingService> local;

    @Inject
    FilingService filings;

    @Inject
    @Identifier("registry")
    Clock clock;

    @Inject
    @Any
    @Readiness
    Instance<HealthCheck> checks;

    @Test
    void theCapabilityIsReadyOnItsDatabase() {
        assertEquals(HealthCheckResponse.Status.UP, RegistryTests.registryCheck(checks).getStatus());
    }

    @Test
    void theEmbeddedAdapterIsTheDefault() {
        assertTrue(local.isResolvable());
    }

    @Test
    void aFixedClockIsAllowedInATestBuild() {
        assertEquals(Instant.parse("2026-05-20T12:00:00Z"), clock.now());
    }

    /**
     * REG-025: every route of the registry needs a security identity. This assembly has no authentication mechanism,
     * as a prod build of the reference assembly, so the route refuses every call. With no mechanism to challenge,
     * Quarkus answers 403; the test build of the assembly, with Basic authentication, answers 401.
     */
    @Test
    void theRestResourceNeedsAnIdentity() {
        given().when().get("/registry/v1/registers/pleasure-craft-licenses/chain").then().statusCode(403);
    }

    @Test
    void aReadGoesThroughThePortToTheDatabase() {
        assertEquals(0, filings.chain(new RegisterCode("pleasure-craft-licenses")).size());
    }
}
