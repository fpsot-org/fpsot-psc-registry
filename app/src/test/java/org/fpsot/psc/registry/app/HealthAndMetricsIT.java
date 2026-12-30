// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import org.junit.jupiter.api.Test;

import io.quarkus.test.common.TestResourceScope;
import io.quarkus.test.common.WithTestResource;
import io.quarkus.test.junit.QuarkusIntegrationTest;

/** The checks and the meters of the registry carry its id and its prefix (CAP-405). */
@QuarkusIntegrationTest
@WithTestResource(value = PostgresResource.class, scope = TestResourceScope.RESTRICTED_TO_CLASS)
class HealthAndMetricsIT {

    @Test
    void theReadinessCheckOfTheRegistryIsUp() {
        assumeTrue(Modes.embedded(), "the registry check exists in embedded mode only");
        management().get("/q/health/ready").then().statusCode(200)
                .body("checks.find { it.name == 'fpsot-psc-registry' }.status", equalTo("UP"))
                .body("checks.find { it.name == 'fpsot-psc-registry' }.data.registers",
                        equalTo("pleasure-craft-licenses"))
                .body("checks.find { it.name == 'fpsot-psc-notice' }.status", equalTo("UP"));
    }

    @Test
    void theMetersOfTheRegistryCount() {
        assumeTrue(Modes.embedded(), "the meters exist in embedded mode only");
        Registry.submit(FixtureRegister.ISSUE, Registry.key()).then().statusCode(201);
        management().get("/q/metrics").then().statusCode(200)
                .body(containsString("fpsot_registry_filings_submitted_total 1.0"))
                .body(containsString("fpsot_registry_filings_completed_total"));
    }

    static io.restassured.specification.RequestSpecification management() {
        return given().baseUri("http://localhost").port(Registry.MANAGEMENT_PORT);
    }
}
