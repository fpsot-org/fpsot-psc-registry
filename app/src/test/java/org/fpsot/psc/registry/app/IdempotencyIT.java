// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import io.quarkus.test.common.TestResourceScope;
import io.quarkus.test.common.WithTestResource;
import io.quarkus.test.junit.QuarkusIntegrationTest;

/**
 * Review focus 1: the idempotency key of a submission on PostgreSQL (CAP-503, API-060). The same key and body replay
 * the first answer, another body is refused, a missing key is a bad request, and two concurrent first requests create
 * one filing.
 */
@QuarkusIntegrationTest
@WithTestResource(value = PostgresResource.class, scope = TestResourceScope.RESTRICTED_TO_CLASS)
class IdempotencyIT {

    @BeforeEach
    void embeddedOnly() {
        assumeTrue(Modes.embedded(), "the registry API is served in embedded mode only");
    }

    @Test
    void theSameKeyAndBodyReplayTheFirstAnswer() {
        String key = Registry.key();
        String body = FixtureRegister.ISSUE.replace("000000000501", "000000000901");
        String first = Registry.submit(body, key).then().statusCode(201).extract().asString();
        String again = Registry.submit(body, key).then().statusCode(200).extract().asString();
        assertEquals(first, again);
    }

    @Test
    void theSameKeyWithAnotherBodyIsRefused() {
        String key = Registry.key();
        String body = FixtureRegister.ISSUE.replace("000000000501", "000000000902");
        Registry.submit(body, key).then().statusCode(201);
        Registry.submit(body.replace("2026-05-04T16:00:00Z", "2026-05-04T17:00:00Z"), key).then().statusCode(422)
                .contentType("application/problem+json")
                .body("type", equalTo("https://fpsot.org/problems/idempotency-key-reused"))
                .body("firstFilingId", equalTo("019a1b2c-3d4e-7f05-8a05-000000000902"));
    }

    @Test
    void aMissingKeyIsABadRequest() {
        given().contentType("application/json").body(FixtureRegister.ISSUE).post("/registry/v1/filings").then()
                .statusCode(400).contentType("application/problem+json");
    }

    @Test
    void twoConcurrentFirstRequestsCreateOneFiling() throws Exception {
        String key = Registry.key();
        String body = FixtureRegister.ISSUE.replace("000000000501", "000000000903");
        int n = 4;
        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> answers = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            answers.add(pool.submit(() -> {
                start.await();
                return Registry.submit(body, key).statusCode();
            }));
        }
        start.countDown();
        List<Integer> statuses = new ArrayList<>();
        for (Future<Integer> f : answers) {
            statuses.add(f.get());
        }
        pool.shutdown();
        assertEquals(1, statuses.stream().filter(s -> s == 201).count(), statuses::toString);
        assertTrue(statuses.stream().allMatch(s -> s == 201 || s == 200 || s == 409), statuses::toString);
        Registry.filing("019a1b2c-3d4e-7f05-8a05-000000000903").then().statusCode(200);
        System.out.println("concurrent first requests answered " + statuses);
    }
}
