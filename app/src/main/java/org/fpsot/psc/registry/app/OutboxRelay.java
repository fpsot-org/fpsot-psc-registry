// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import javax.sql.DataSource;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;

import org.fpsot.psc.registry.runtime.RegistryConfig;

import io.quarkus.arc.InjectableInstance;
import io.quarkus.arc.properties.IfBuildProperty;
import io.quarkus.logging.Log;
import io.quarkus.runtime.ShutdownEvent;
import io.quarkus.runtime.StartupEvent;

/**
 * The relay of the outbox of the registry: it publishes each event that a completion wrote (CAP-410, CAP-508).
 *
 * <p>
 * Every second it reads the unpublished rows of {@code registry.outbox_event} in order, writes each CloudEvents envelope
 * to a file of the export directory when one is set, and marks the row published; after the commit it writes a
 * business record for each. A
 * broker would replace the files in a deployment; the reference assembly keeps them so a test can read them. The relay
 * exists in embedded mode only, where the outbox is.
 *
 * <p>
 * A row given up after {@link #ATTEMPTS} failed attempts is not retried before the next restart, and later rows may
 * publish ahead of it.
 */
@ApplicationScoped
@IfBuildProperty(name = "fpsot.registry.mode", stringValue = "embedded", enableIfMissing = true)
public class OutboxRelay {

    private static final String SELECT = "SELECT id, type, aggregateid, payload::text FROM registry.outbox_event"
            + " WHERE published_at IS NULL ORDER BY seq LIMIT 100 FOR UPDATE SKIP LOCKED";
    // clock_timestamp(), not now(): each row gets the instant of its own publication, so the order shows.
    private static final String MARK = "UPDATE registry.outbox_event SET published_at = clock_timestamp() WHERE id = ?";

    /** The number of attempts after which the relay gives a row up. */
    static final int ATTEMPTS = 5;

    private final InjectableInstance<DataSource> dataSource;
    private final Optional<Path> exportDir;
    private final BusinessRecords records;
    private final RelayAttempts attempts = new RelayAttempts(ATTEMPTS);
    private ScheduledExecutorService executor;

    @Inject
    OutboxRelay(@io.quarkus.agroal.DataSource("registry") InjectableInstance<DataSource> dataSource,
            RegistryConfig config, BusinessRecords records) {
        this.dataSource = dataSource;
        this.exportDir = config.eventsExportDir();
        this.records = records;
    }

    void start(@Observes StartupEvent event) {
        if (dataSource.listActive().isEmpty()) {
            Log.warn("the outbox relay is idle: the datasource registry is inactive");
            return;
        }
        executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "fpsot-outbox-relay");
            t.setDaemon(true);
            return t;
        });
        executor.scheduleWithFixedDelay(this::relaySafely, 1, 1, TimeUnit.SECONDS);
    }

    void stop(@Observes ShutdownEvent event) {
        if (executor != null) {
            executor.shutdownNow();
        }
    }

    private void relaySafely() {
        try {
            relay();
        } catch (SQLException | RuntimeException e) {
            Log.warnf("the outbox relay will retry: %s", e.getMessage());
        }
    }

    /**
     * Publishes the unpublished events, in the order in which the outbox received them: its column {@code seq}, never
     * the clock.
     *
     * <p>
     * Each event goes to a temporary file, then moves into place, so a reader never sees half a file. A row that fails
     * stays unpublished and the relay goes on with the next one; after {@value #ATTEMPTS} failed attempts it gives the
     * row up with a warning. The business records are written once the transaction commits.
     *
     * @return the number of events published
     * @throws SQLException when the database cannot answer
     */
    int relay() throws SQLException {
        List<String[]> published = new ArrayList<>();
        try (Connection c = dataSource.get().getConnection()) {
            c.setAutoCommit(false);
            List<String[]> rows = new ArrayList<>();
            try (PreparedStatement s = c.prepareStatement(SELECT); ResultSet r = s.executeQuery()) {
                while (r.next()) {
                    String id = r.getString(1);
                    if (!attempts.skipped(id)) {
                        rows.add(new String[] { id, r.getString(2), r.getString(3), r.getString(4) });
                    }
                }
            }
            for (String[] row : rows) {
                try {
                    export(row[0], row[3]);
                } catch (IOException | RuntimeException e) {
                    if (attempts.failed(row[0])) {
                        Log.warnf("the outbox relay gives up event %s after %d attempts: %s", row[0], ATTEMPTS,
                                e.getMessage());
                    }
                    continue;
                }
                try (PreparedStatement s = c.prepareStatement(MARK)) {
                    s.setObject(1, UUID.fromString(row[0]));
                    s.executeUpdate();
                }
                attempts.succeeded(row[0]);
                published.add(row);
            }
            c.commit();
        }
        published.forEach(row -> records.published(row[0], row[1], row[2]));
        return published.size();
    }

    private void export(String id, String payload) throws IOException {
        if (exportDir.isEmpty()) {
            return;
        }
        Path dir = Files.createDirectories(exportDir.get());
        Path tmp = Files.createTempFile(dir, "." + id, ".tmp");
        Files.writeString(tmp, payload, StandardCharsets.UTF_8);
        Files.move(tmp, dir.resolve(id + ".json"), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    }
}
