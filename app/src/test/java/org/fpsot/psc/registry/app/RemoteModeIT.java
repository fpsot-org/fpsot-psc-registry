// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import io.quarkus.test.common.TestResourceScope;
import io.quarkus.test.common.WithTestResource;
import io.quarkus.test.junit.QuarkusIntegrationTest;

/**
 * Demonstration 3: one port, embedded and remote. The remote build of the assembly counts the filings of a period
 * through the client module, which calls the embedded build that runs in another process (CAP-501, CAP-507).
 */
@QuarkusIntegrationTest
@WithTestResource(value = PostgresResource.class, scope = TestResourceScope.RESTRICTED_TO_CLASS)
@WithTestResource(value = RegistryServerResource.class, scope = TestResourceScope.RESTRICTED_TO_CLASS)
class RemoteModeIT {

    @BeforeEach
    void remoteOnly() {
        assumeTrue(Modes.remote(), "a test of the remote build");
        assumeTrue(RegistryServerResource.running(), "the image is absent and -Dfpsot.app.allow-missing-image=true");
    }

    @Test
    void theNoticeCountsThroughTheClient() {
        int count = given().contentType("application/json")
                .body("{\"from\":\"2026-05-01T00:00:00Z\",\"to\":\"2026-09-01T00:00:00Z\"}").post("/notice/v1/periods")
                .then().statusCode(201).extract().path("filingCount");
        assertEquals(serverCount(Instant.parse("2026-05-01T00:00:00Z"), Instant.parse("2026-09-01T00:00:00Z")),
                count);
        assertEquals(5, count, "sequences 1 to 5 completed from May to August 2026");
    }

    @Test
    void theRemoteBuildServesNoRegistryRoute() {
        given().get("/registry/v1/registers/pleasure-craft-licenses/chain").then().statusCode(404);
        given().redirects().follow(false).get("/registry/v1/openapi").then().statusCode(404);
    }

    static int serverCount(Instant from, Instant to) {
        List<Map<String, Object>> chain = given().baseUri(RegistryServer.url()).port(-1)
                .get("/registry/v1/registers/pleasure-craft-licenses/chain").then().statusCode(200).extract()
                .jsonPath().getList("$");
        int n = 0;
        for (Map<String, Object> e : chain) {
            Instant at = Instant.parse(given().baseUri(RegistryServer.url()).port(-1)
                    .get("/registry/v1/filings/" + e.get("filingId")).then().statusCode(200).extract()
                    .path("completedAt"));
            if (!at.isBefore(from) && at.isBefore(to)) {
                n++;
            }
        }
        return n;
    }
}
