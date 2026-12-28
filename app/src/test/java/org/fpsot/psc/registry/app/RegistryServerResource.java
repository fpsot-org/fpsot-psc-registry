// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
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
 * The embedded build makes the image with {@code -Ppodman -Dquarkus.container-image.build=true} and writes its id to
 * {@code target/jib-image.id}. In remote mode the resource fails when the image is absent or is not the image of that
 * id, so the proof never skips in silence; {@code -Dfpsot.app.allow-missing-image=true} lets the tests of remote mode
 * skip instead. In an embedded build the resource starts nothing.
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
        return imageId() != null;
    }

    /**
     * Tells whether the tests of remote mode may skip when the image is absent or stale.
     *
     * @return true when {@code -Dfpsot.app.allow-missing-image=true} is given
     */
    public static boolean missingImageAllowed() {
        return Boolean.getBoolean("fpsot.app.allow-missing-image");
    }

    /**
     * Tells whether the registry of the other process runs, so a test of remote mode can use it.
     *
     * @return true when it runs
     */
    public static boolean running() {
        return RegistryServer.url() != null;
    }

    /** Returns the id of the image in the local container store, or null when it is absent. */
    private static String imageId() {
        try {
            String id = DockerClientFactory.instance().client().inspectImageCmd(image()).exec().getId();
            return id.startsWith("sha256:") ? id : "sha256:" + id;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Returns the problem of the image, or null when it is present and is the image of the embedded build. */
    static String imageProblem() {
        String id = imageId();
        if (id == null) {
            return "the image " + image() + " is absent; build it with -Ppodman -Dquarkus.container-image.build=true";
        }
        Path file = Path.of(System.getProperty("fpsot.app.image-id-file", "target/jib-image.id"));
        try {
            String built = Files.exists(file) ? Files.readString(file).trim() : null;
            if (built == null) {
                return "no " + file + " names the image of the embedded build";
            }
            return built.equals(id) ? null : "the image " + image() + " is " + id + ", not the build's " + built;
        } catch (IOException e) {
            return e.getMessage();
        }
    }

    static String image() {
        return System.getProperty("fpsot.app.image", "localhost/fpsot-org/fpsot-psc-registry-app:0.1.0-SNAPSHOT-test");
    }

    @Override
    public Map<String, String> start() {
        if (!Modes.remote()) {
            return Map.of();
        }
        String problem = imageProblem();
        if (problem != null) {
            if (missingImageAllowed()) {
                return Map.of();
            }
            throw new IllegalStateException(problem + " (-Dfpsot.app.allow-missing-image=true skips remote mode)");
        }
        network = Network.newNetwork();
        db = new PostgreSQLContainer(PostgresResource.postgresImage(System.getProperties())).withDatabaseName("city")
                .withUsername("registry")
                .withPassword("registry").withNetwork(network).withNetworkAliases("db");
        db.start();
        String jdbc = "jdbc:postgresql://db:5432/city";
        server = new GenericContainer<>(DockerImageName.parse(image())).withNetwork(network).withExposedPorts(8080, 9000)
                .withEnv("QUARKUS_PROFILE", "test").withEnv("QUARKUS_HTTP_HOST", "0.0.0.0")
                .withEnv("QUARKUS_HTTP_PORT", "8080").withEnv("QUARKUS_MANAGEMENT_HOST", "0.0.0.0")
                .withEnv("QUARKUS_DATASOURCE_REGISTRY_JDBC_URL", jdbc)
                .withEnv("QUARKUS_DATASOURCE_NOTICE_JDBC_URL", jdbc)
                .withEnv("REGISTRY_DB_USER", "registry").withEnv("REGISTRY_DB_PASSWORD", "registry")
                .withEnv("FPSOT_REGISTRY_CLOCK", "fixed").withEnv("FPSOT_APP_FIXTURES", "true")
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
