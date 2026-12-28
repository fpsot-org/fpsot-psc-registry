// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

import static io.restassured.RestAssured.given;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.util.UUID;

import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

/** Calls the registry API of the launched assembly, as an outside client does (TST-065). */
public final class Registry {

    /** The register of the fixtures. */
    public static final String REGISTER = "pleasure-craft-licenses";

    /** The completion body of the registrar of the tests. */
    public static final String COMPLETE = "{\"target\":\"completed\",\"actor\":{\"id\":\"acct-registrar\"}}";

    /** The management port of the launched application: an integration test keeps the port of the build. */
    public static final int MANAGEMENT_PORT = 9000;

    private static final String BASE = "/registry/v1";

    private Registry() {
    }

    /**
     * Sets the clock of the register through the fixture of the reference assembly.
     *
     * @param instant the new instant
     */
    public static void clock(String instant) {
        given().contentType("text/plain").body(Instant.parse(instant).toString()).put("/registry/test/clock").then()
                .statusCode(204);
    }

    /**
     * Submits a filing.
     *
     * @param body the filing request, as JSON
     * @param key the idempotency key
     * @return the response
     */
    public static Response submit(String body, String key) {
        return json().header("Idempotency-Key", key).body(body).post(BASE + "/filings");
    }

    /**
     * Completes a filing as the registrar.
     *
     * @param filingId the filing
     * @param key the idempotency key
     * @return the response
     */
    public static Response complete(String filingId, String key) {
        return json().header("Idempotency-Key", key).body(COMPLETE).post(BASE + "/filings/" + filingId + "/completions");
    }

    /**
     * Posts a JSON body with a fresh idempotency key and checks the status.
     *
     * @param path the path
     * @param body the body
     * @param status the expected status
     * @return the body of the answer
     */
    public static String post(String path, String body, int status) {
        return json().header("Idempotency-Key", key()).body(body).post(path).then().statusCode(status).extract()
                .asString();
    }

    /**
     * Reads a part of a register, such as {@code chain} or {@code snapshot?validAt=...}.
     *
     * @param path the path under the register
     * @return the response
     */
    public static Response register(String path) {
        return given().accept("application/json").get(BASE + "/registers/" + REGISTER + "/" + path);
    }

    /**
     * Reads a filing or its tombstone.
     *
     * @param filingId the filing
     * @return the response
     */
    public static Response filing(String filingId) {
        return given().accept("application/json").get(BASE + "/filings/" + filingId);
    }

    /**
     * Returns a fresh idempotency key.
     *
     * @return the key
     */
    public static String key() {
        return UUID.randomUUID().toString();
    }

    /**
     * Reads a resource of the test class path.
     *
     * @param name the resource name
     * @return its text
     */
    public static String resource(String name) {
        try (InputStream in = Registry.class.getClassLoader().getResourceAsStream(name)) {
            if (in == null) {
                throw new IllegalArgumentException("no resource " + name);
            }
            return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static RequestSpecification json() {
        return given().contentType("application/json").accept("application/json");
    }
}
