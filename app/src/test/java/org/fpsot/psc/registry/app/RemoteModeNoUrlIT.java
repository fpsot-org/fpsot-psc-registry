// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import org.junit.jupiter.api.Test;

import io.quarkus.test.common.TestResourceScope;
import io.quarkus.test.common.WithTestResource;
import io.quarkus.test.junit.QuarkusIntegrationTest;

/**
 * Review focus 5: the remote build without {@code quarkus.rest-client.registry.url}. The REST client is created on its
 * first use, so the assembly starts. The first call through the port then fails with the
 * {@code RegistryUnavailableException} of the port, and the notice capability answers 503 with a problem instead of a
 * count (CAP-501).
 */
@QuarkusIntegrationTest
@WithTestResource(value = PostgresResource.class, scope = TestResourceScope.RESTRICTED_TO_CLASS)
class RemoteModeNoUrlIT {

    @Test
    void theFirstCallThroughThePortFails() {
        assumeTrue(Modes.remote(), "a test of the remote build");
        String body = given().contentType("application/json")
                .body("{\"from\":\"2026-05-01T00:00:00Z\",\"to\":\"2026-09-01T00:00:00Z\"}").post("/notice/v1/periods")
                .then().statusCode(503).contentType("application/problem+json")
                .body(containsString("RegistryUnavailableException")).extract().asString();
        System.out.println("remote build without a URL answered: " + body);
    }
}
