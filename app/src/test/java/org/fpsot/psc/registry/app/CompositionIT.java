// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.hasItems;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.SQLException;

import org.junit.jupiter.api.Test;

import io.quarkus.test.common.TestResourceScope;
import io.quarkus.test.common.WithTestResource;
import io.quarkus.test.junit.QuarkusIntegrationTest;
import io.restassured.RestAssured;

/**
 * Demonstration 1: two capabilities in one assembly. Both answer, both migrate their own schema, and the readiness of
 * the assembly lists the check of each one (CAP-401, CAP-403, CAP-405).
 */
@QuarkusIntegrationTest
@WithTestResource(value = PostgresResource.class, scope = TestResourceScope.RESTRICTED_TO_CLASS)
class CompositionIT {

    @Test
    void bothCapabilitiesAnswer() {
        // Remote mode serves no route of the registry (CAP-507).
        given().redirects().follow(false).get("/registry/v1/openapi").then().statusCode(Modes.embedded() ? 303 : 404);
        given().get("/notice/v1/periods").then().statusCode(200);
    }

    @Test
    void eachCapabilityHasItsOwnMigrationHistory() throws SQLException {
        if (Modes.remote()) {
            // The remote build keeps no registry database: Flyway never creates the schema.
            assertEquals(0, PostgresResource.count("information_schema.schemata WHERE schema_name = 'registry'"));
            assertEquals(1, PostgresResource.count("notice.flyway_schema_history WHERE success AND type = 'SQL'"));
            return;
        }
        assertEquals(6, PostgresResource.count("registry.flyway_schema_history WHERE success AND type = 'SQL'"));
        assertEquals(1, PostgresResource.count("notice.flyway_schema_history WHERE success AND type = 'SQL'"));
    }

    @Test
    void theReadinessListsTheCheckOfEachCapability() {
        given().baseUri("http://localhost").port(Registry.MANAGEMENT_PORT).get("/q/health/ready").then().statusCode(200)
                .body("checks.name", Modes.embedded() ? hasItems("fpsot-psc-registry", "fpsot-psc-notice")
                        : hasItems("fpsot-psc-notice"));
        assertTrue(RestAssured.port > 0);
    }
}
