// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import org.junit.jupiter.api.Test;

import io.quarkus.test.common.ResourceArg;
import io.quarkus.test.common.TestResourceScope;
import io.quarkus.test.common.WithTestResource;
import io.quarkus.test.junit.QuarkusIntegrationTest;

/**
 * The remote build whose registry does not answer: the client points at a closed port. The call through the port fails
 * with the {@code RegistryUnavailableException} of the port, and the notice capability answers 503 with the problem
 * type {@code unavailable} of API-032, naming no class of the server (CAP-501).
 */
@QuarkusIntegrationTest
@WithTestResource(value = PostgresResource.class, scope = TestResourceScope.RESTRICTED_TO_CLASS, initArgs = @ResourceArg(name = "quarkus.rest-client.registry.url", value = "http://localhost:9"))
class RemoteServerDownIT {

    @Test
    void aCallThroughThePortAnswersUnavailable() {
        assumeTrue(Modes.remote(), "a test of the remote build");
        given().contentType("application/json")
                .body("{\"from\":\"2026-05-01T00:00:00Z\",\"to\":\"2026-09-01T00:00:00Z\"}").post("/notice/v1/periods")
                .then().statusCode(503).contentType("application/problem+json")
                .body("type", equalTo("https://fpsot.org/problems/unavailable"))
                .body(not(containsString("Exception")));
    }
}
