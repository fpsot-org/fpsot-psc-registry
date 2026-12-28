// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.deployment;

import static org.junit.jupiter.api.Assertions.assertEquals;

import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;

import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Readiness;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusExtensionTest;

/**
 * CAP-405: the application starts when the datasource {@code registry} is inactive, and the readiness check of the
 * capability then reports down instead of failing the startup.
 */
class ReadinessCheckTest {

    @RegisterExtension
    static final QuarkusExtensionTest TEST = RegistryTests.extension(jar -> {
    });

    @Inject
    @Any
    @Readiness
    Instance<HealthCheck> checks;

    @Test
    void anInactiveDatasourceMakesTheCapabilityNotReady() {
        HealthCheckResponse response = RegistryTests.registryCheck(checks);
        assertEquals(HealthCheckResponse.Status.DOWN, response.getStatus());
        assertEquals("inactive", response.getData().orElseThrow().get("datasource"));
    }
}
