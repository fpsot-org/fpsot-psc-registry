// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

import java.time.Duration;
import java.util.Map;

import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;
import io.restassured.RestAssured;

/**
 * Starts the registry in another process for a test of remote mode (demonstration 3): the container image of the
 * embedded build, with its own PostgreSQL, filled with the six filings of the fixture. It returns the URL of the client
 * of the remote build, a run-time key (CAP-501).
 *
 * <p>
 * The embedded build makes the image with {@code -Dquarkus.container-image.build=true}. Without the image, or in an
 * embedded build, the resource starts nothing and the tests of remote mode skip.
 */
public class RegistryServerResource implements QuarkusTestResourceLifecycleManager {

    private Network network;
    private PostgreSQLContainer db;
    private GenericContainer<?> server;

    /**
     * Tells whether the image of the embedded build is in the local container store.
     *
     * @return true when the image is there
     */
    public static boolean imagePresent() {
        try {
            DockerClientFactory.instance().client().inspectImageCmd(image()).exec();
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    static String image() {
        return System.getProperty("fpsot.app.image", "localhost/fpsot-org/fpsot-psc-registry-app:0.1.0-SNAPSHOT");
    }

    @Override
    public Map<String, String> start() {
        if (!Modes.remote() || !imagePresent()) {
            return Map.of();
        }
        network = Network.newNetwork();
        db = new PostgreSQLContainer("postgres:18").withDatabaseName("city").withUsername("registry")
                .withPassword("registry").withNetwork(network).withNetworkAliases("db");
        db.start();
        String jdbc = "jdbc:postgresql://db:5432/city";
        server = new GenericContainer<>(DockerImageName.parse(image())).withNetwork(network).withExposedPorts(8080, 9000)
                .withEnv("QUARKUS_PROFILE", "test").withEnv("QUARKUS_HTTP_HOST", "0.0.0.0")
                .withEnv("QUARKUS_HTTP_PORT", "8080").withEnv("QUARKUS_MANAGEMENT_HOST", "0.0.0.0")
                .withEnv("QUARKUS_DATASOURCE_REGISTRY_JDBC_URL", jdbc)
                .withEnv("QUARKUS_DATASOURCE_NOTICE_JDBC_URL", jdbc)
                .withEnv("REGISTRY_DB_USER", "registry").withEnv("REGISTRY_DB_PASSWORD", "registry")
                .withEnv("FPSOT_REGISTRY_CLOCK", "fixed")
                .withEnv("FPSOT_REGISTRY_CLOCK_FIXED_AT", PostgresResource.CLOCK_START)
                .waitingFor(Wait.forHttp("/q/health/ready").forPort(9000).withStartupTimeout(Duration.ofMinutes(2)));
        server.start();
        String url = "http://" + server.getHost() + ":" + server.getMappedPort(8080);
        RegistryServer.url(url);
        fill(url);
        return Map.of("quarkus.rest-client.registry.url", url);
    }

    /** Files the six filings of the fixture in the registry of the other process. */
    private static void fill(String url) {
        String baseUri = RestAssured.baseURI;
        int port = RestAssured.port;
        try {
            RestAssured.baseURI = url;
            RestAssured.port = -1;
            FixtureRegister.load();
        } finally {
            RestAssured.baseURI = baseUri;
            RestAssured.port = port;
        }
    }

    @Override
    public void stop() {
        RegistryServer.url(null);
        if (server != null) {
            server.stop();
        }
        if (db != null) {
            db.stop();
        }
        if (network != null) {
            network.close();
        }
    }
}
