// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import io.quarkus.test.common.TestResourceScope;
import io.quarkus.test.common.WithTestResource;
import io.quarkus.test.junit.QuarkusIntegrationTest;
import io.restassured.specification.RequestSpecification;

/**
 * The actor and the roles come from the security identity of the request, never from its body (REG-025, IAM-091).
 * Every route of the registry needs an identity, and the views above the public one need a role (REG-012).
 */
@QuarkusIntegrationTest
@WithTestResource(value = PostgresResource.class, scope = TestResourceScope.RESTRICTED_TO_CLASS)
class AuthenticationIT {

    private static final String COMPLETE = "{\"target\":\"completed\"}";

    @BeforeEach
    void embeddedOnly() {
        assumeTrue(Modes.embedded(), "the registry API is served in embedded mode only");
    }

    /** Submits a new issue as the citizen and returns its id. */
    private static String submitted(String suffix) {
        String id = "019a1b2c-3d4e-7f05-8a05-000000000" + suffix;
        Registry.clock("2026-05-04T14:00:00Z");
        as(Registry.CITIZEN).header("Idempotency-Key", Registry.key())
                .body(FixtureRegister.ISSUE.replace("000000000501", "000000000" + suffix))
                .post("/registry/v1/filings").then().statusCode(201).body("actorId", equalTo(Registry.CITIZEN));
        Registry.clock("2026-05-04T16:00:00Z");
        return id;
    }

    private static RequestSpecification as(String user) {
        return given().auth().preemptive().basic(user, Registry.password(user)).contentType("application/json")
                .accept("application/json");
    }

    @Test
    void anUnauthenticatedCompletionIsUnauthorized() {
        String id = submitted("911");
        given().auth().none().contentType("application/json").header("Idempotency-Key", Registry.key())
                .body(COMPLETE).post("/registry/v1/filings/" + id + "/completions").then().statusCode(401);
        given().auth().none().accept("application/json").get("/registry/v1/filings/" + id).then().statusCode(401);
    }

    @Test
    void aCompletionByACitizenIsForbidden() {
        String id = submitted("912");
        as(Registry.CITIZEN).header("Idempotency-Key", Registry.key()).body(COMPLETE)
                .post("/registry/v1/filings/" + id + "/completions").then().statusCode(403)
                .contentType("application/problem+json")
                .body("type", equalTo("https://fpsot.org/problems/forbidden")).body("reason", equalTo("forbidden"));
    }

    @Test
    void anActorInTheBodyIsABadRequest() {
        String id = submitted("913");
        as(Registry.CITIZEN).header("Idempotency-Key", Registry.key())
                .body("{\"target\":\"completed\",\"actor\":{\"id\":\"EX-registrar\",\"roles\":[\"registrar\"]}}")
                .post("/registry/v1/filings/" + id + "/completions").then().statusCode(400)
                .contentType("application/problem+json");
    }

    @Test
    void aCompletionByTheRegistrarCompletesTheFilingOfTheCitizen() {
        String id = submitted("914");
        as(Registry.REGISTRAR).header("Idempotency-Key", Registry.key()).body(COMPLETE)
                .post("/registry/v1/filings/" + id + "/completions").then().statusCode(200)
                .body("processingStatus", equalTo("completed")).body("actorId", equalTo(Registry.CITIZEN));
    }

    @Test
    void aWithdrawalByAnotherPrincipalIsForbidden() {
        String id = submitted("915");
        as(Registry.CLERK).header("Idempotency-Key", Registry.key()).post("/registry/v1/filings/" + id + "/withdrawals")
                .then().statusCode(403).body("reason", equalTo("forbidden"));
        as(Registry.CITIZEN).header("Idempotency-Key", Registry.key())
                .post("/registry/v1/filings/" + id + "/withdrawals").then().statusCode(200)
                .body("processingStatus", equalTo("withdrawn"));
    }

    @Test
    void aViewAboveThePublicOneOfAClosedRegisterNeedsARole() {
        String extract = "{\"extractType\":\"certified-extract\",\"view\":\"agency\","
                + "\"accessPolicy\":\"enforcement-officers\","
                + "\"subjects\":[{\"kind\":\"asset\",\"entityId\":\"019a1b2c-3d4e-7f02-8a02-000000000201\"}]}";
        as(Registry.CLERK).header("Idempotency-Key", Registry.key()).body(extract)
                .post("/registry/v1/registers/" + Registry.REGISTER + "/extracts").then().statusCode(403)
                .body("type", equalTo("https://fpsot.org/problems/forbidden"));
        as(Registry.CLERK).header("Idempotency-Key", Registry.key())
                .body("{\"extractType\":\"public-view\",\"view\":\"public\"}")
                .post("/registry/v1/registers/" + Registry.REGISTER + "/extracts").then().statusCode(201);
        as(Registry.REGISTRAR).header("Idempotency-Key", Registry.key()).body(extract)
                .post("/registry/v1/registers/" + Registry.REGISTER + "/extracts").then().statusCode(201);
    }

    @Test
    void anExtractWithoutAViewIsABadRequest() {
        as(Registry.REGISTRAR).header("Idempotency-Key", Registry.key()).body("{\"extractType\":\"public-view\"}")
                .post("/registry/v1/registers/" + Registry.REGISTER + "/extracts").then().statusCode(400)
                .contentType("application/problem+json").body("field", equalTo("view"));
    }

    @Test
    void aMalformedBodyNamesNoClassOfTheServer() {
        as(Registry.REGISTRAR).header("Idempotency-Key", Registry.key())
                .body("{\"target\":\"completed\",\"reason\":[1]}")
                .post("/registry/v1/filings/019a1b2c-3d4e-7f05-8a05-000000000916/completions").then().statusCode(400)
                .body("detail", equalTo("The request body is not valid JSON for this operation."))
                .body("field", equalTo("reason")).body(not(containsString("org.fpsot")))
                .body(not(containsString("com.fasterxml")));
    }
}
