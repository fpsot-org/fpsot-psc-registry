// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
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
 * to a file of the export directory when one is set, writes a business record for it, and marks the row published. A
 * broker would replace the files in a deployment; the reference assembly keeps them so a test can read them. The relay
 * exists in embedded mode only, where the outbox is.
 */
@ApplicationScoped
@IfBuildProperty(name = "fpsot.registry.mode", stringValue = "embedded", enableIfMissing = true)
public class OutboxRelay {

    private static final String SELECT = "SELECT id, type, aggregateid, payload::text FROM registry.outbox_event"
            + " WHERE published_at IS NULL ORDER BY created_at, id LIMIT 100 FOR UPDATE SKIP LOCKED";
    private static final String MARK = "UPDATE registry.outbox_event SET published_at = now() WHERE id = ?";

    private final InjectableInstance<DataSource> dataSource;
    private final Optional<Path> exportDir;
    private final BusinessRecords records;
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
        } catch (SQLException | IOException | RuntimeException e) {
            Log.warnf("the outbox relay will retry: %s", e.getMessage());
        }
    }

    /**
     * Publishes the unpublished events, in the order of the outbox.
     *
     * @return the number of events published
     * @throws SQLException when the database cannot answer
     * @throws IOException when a file cannot be written
     */
    int relay() throws SQLException, IOException {
        try (Connection c = dataSource.get().getConnection()) {
            c.setAutoCommit(false);
            List<String[]> rows = new ArrayList<>();
            try (PreparedStatement s = c.prepareStatement(SELECT); ResultSet r = s.executeQuery()) {
                while (r.next()) {
                    rows.add(new String[] { r.getString(1), r.getString(2), r.getString(3), r.getString(4) });
                }
            }
            for (String[] row : rows) {
                if (exportDir.isPresent()) {
                    Files.createDirectories(exportDir.get());
                    Files.writeString(exportDir.get().resolve(row[0] + ".json"), row[3], StandardCharsets.UTF_8);
                }
                try (PreparedStatement s = c.prepareStatement(MARK)) {
                    s.setObject(1, java.util.UUID.fromString(row[0]));
                    s.executeUpdate();
                }
                records.published(row[0], row[1], row[2]);
            }
            c.commit();
            return rows.size();
        }
    }
}
