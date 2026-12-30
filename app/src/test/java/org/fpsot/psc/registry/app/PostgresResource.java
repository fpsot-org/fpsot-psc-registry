// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import org.testcontainers.postgresql.PostgreSQLContainer;

import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;

/**
 * Starts one PostgreSQL, 18 unless {@code fpsot.test.postgres.image} names another, for the two capabilities of the assembly,
 * so both datasources share one database
 * (demonstration 4), and sets the fixed clock of the register (TST-029).
 *
 * <p>
 * The test runs with Dev Services off: the two datasources get the same JDBC URL from here. The init arguments are added
 * to the run-time configuration of the launched application.
 */
public class PostgresResource implements QuarkusTestResourceLifecycleManager {

    /** The system property that names the PostgreSQL image of the tests, such as {@code postgres:17} (TST-014). */
    public static final String IMAGE_PROPERTY = "fpsot.test.postgres.image";

    /** The PostgreSQL image of the tests when {@link #IMAGE_PROPERTY} is absent or blank. */
    public static final String DEFAULT_IMAGE = "postgres:18";

    /** The instant at which the clock of each run starts. */
    public static final String CLOCK_START = "2026-05-04T14:00:00Z";

    private static volatile PostgreSQLContainer current;
    private static volatile Path eventsDir;

    private PostgreSQLContainer db;
    private final Map<String, String> extra = new HashMap<>();

    @Override
    public void init(Map<String, String> initArgs) {
        extra.putAll(initArgs);
    }

    @Override
    public Map<String, String> start() {
        Registry.authenticateAsRegistrar();
        db = new PostgreSQLContainer(postgresImage(System.getProperties())).withDatabaseName("city").withUsername("registry")
                .withPassword("registry");
        db.start();
        current = db;
        eventsDir = Path.of(System.getProperty("fpsot.app.basedir", "."), "target", "events",
                Long.toString(System.nanoTime())).toAbsolutePath();
        Map<String, String> config = new HashMap<>();
        for (String ds : new String[] { "registry", "notice" }) {
            config.put("quarkus.datasource." + ds + ".jdbc.url", db.getJdbcUrl());
            config.put("quarkus.datasource." + ds + ".username", db.getUsername());
            config.put("quarkus.datasource." + ds + ".password", db.getPassword());
        }
        // The run-time key that opens the fixtures of the test build.
        config.put("fpsot.app.fixtures", "true");
        if (Modes.embedded()) {
            config.put("fpsot.registry.clock", "fixed");
            config.put("fpsot.registry.clock-fixed-at", CLOCK_START);
            config.put("fpsot.registry.events-export-dir", eventsDir.toString());
        }
        config.putAll(extra);
        return config;
    }

    @Override
    public void stop() {
        if (db != null) {
            db.stop();
        }
    }

    /**
     * Returns the PostgreSQL image that a set of properties names.
     *
     * @param properties the system properties, or a copy of them
     * @return the value of {@link #IMAGE_PROPERTY}, or {@link #DEFAULT_IMAGE} when it is absent or blank
     */
    static String postgresImage(Properties properties) {
        String image = properties.getProperty(IMAGE_PROPERTY, "").strip();
        return image.isEmpty() ? DEFAULT_IMAGE : image;
    }

    /**
     * Opens a connection to the database of the running test.
     *
     * @return a new connection
     * @throws SQLException when the database cannot be reached
     */
    public static Connection connect() throws SQLException {
        return DriverManager.getConnection(current.getJdbcUrl(), current.getUsername(), current.getPassword());
    }

    /**
     * Counts the rows of a query of the database of the running test.
     *
     * @param from what follows {@code SELECT count(*) FROM}
     * @return the count
     * @throws SQLException when the query fails
     */
    public static int count(String from) throws SQLException {
        try (Connection c = connect();
                java.sql.Statement s = c.createStatement();
                java.sql.ResultSet r = s.executeQuery("SELECT count(*) FROM " + from)) {
            r.next();
            return r.getInt(1);
        }
    }

    /**
     * Returns the JDBC URL of the database of the running test.
     *
     * @return the URL
     */
    public static String jdbcUrl() {
        return current.getJdbcUrl();
    }

    /**
     * Returns the directory where the relay of the running test exports the events.
     *
     * @return the directory
     */
    public static Path eventsDir() {
        return eventsDir;
    }
}
