// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import io.quarkus.test.common.TestResourceScope;
import io.quarkus.test.common.WithTestResource;
import io.quarkus.test.junit.QuarkusIntegrationTest;

/**
 * Demonstration 5: two OpenAPI documents. Each capability has its own document, which holds its own paths only, and the
 * default document holds both (CAP-404).
 */
@QuarkusIntegrationTest
@WithTestResource(value = PostgresResource.class, scope = TestResourceScope.RESTRICTED_TO_CLASS)
class OpenApiDocumentsIT {

    @Test
    void eachDocumentHoldsThePathsOfItsCapability() {
        assumeTrue(Modes.embedded(), "the registry API is served in embedded mode only");
        Set<String> registry = paths("/q/openapi-registry");
        Set<String> notice = paths("/q/openapi-notice");
        Set<String> all = paths("/q/openapi");
        assertFalse(registry.isEmpty());
        assertTrue(registry.stream().allMatch(p -> p.startsWith("/registry/v1/")), registry::toString);
        assertEquals(Set.of("/notice/v1/periods"), notice);
        assertTrue(all.containsAll(registry) && all.containsAll(notice), all::toString);
        assertTrue(all.stream().noneMatch(p -> p.startsWith("/registry/test/")), "the fixtures are hidden");
    }

    @Test
    void theRegistryServesItsDocumentByARedirect() {
        assumeTrue(Modes.embedded(), "the registry API is served in embedded mode only");
        given().redirects().follow(false).get("/registry/v1/openapi").then().statusCode(303).header("Location",
                org.hamcrest.Matchers.endsWith("/q/openapi-registry"));
    }

    @Test
    void theDocumentsNameTheirCapability() {
        assumeTrue(Modes.embedded(), "the registry API is served in embedded mode only");
        assertEquals("FPSOT registry capability", document("/q/openapi-registry").getString("info.title"));
        assertEquals("Notice test capability", document("/q/openapi-notice").getString("info.title"));
        // API-019 wants the base path in the server URL. The runtime puts it in every path and declares no server;
        // the report records the gap.
        System.out.println("servers of /q/openapi-registry: " + document("/q/openapi-registry").getList("servers"));
    }

    static io.restassured.path.json.JsonPath document(String path) {
        return given().queryParam("format", "json").get(path).then().statusCode(200).extract().jsonPath();
    }

    static Set<String> paths(String path) {
        Map<String, Object> paths = document(path).getMap("paths");
        return paths == null ? Set.of() : paths.keySet();
    }
}
