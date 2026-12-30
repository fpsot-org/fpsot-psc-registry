// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;

import org.eclipse.microprofile.health.HealthCheckResponse;
import org.junit.jupiter.api.Test;

/** CAP-405: an inactive datasource makes the capability not ready, and never fails the startup. */
class RegistryReadinessCheckTest {

    @Test
    void anInactiveDatasourceIsReportedDown() {
        RegistryReadinessCheck check = new RegistryReadinessCheck(RegistryCatalog.defaults(), Optional::empty);
        HealthCheckResponse response = check.call();
        assertEquals(HealthCheckResponse.Status.DOWN, response.getStatus());
        assertEquals("inactive", response.getData().orElseThrow().get("datasource"));
        assertEquals("pleasure-craft-licenses", response.getData().orElseThrow().get("registers"));
    }
}
