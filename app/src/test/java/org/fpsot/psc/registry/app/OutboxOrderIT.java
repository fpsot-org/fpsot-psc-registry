// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import io.quarkus.test.common.TestResourceScope;
import io.quarkus.test.common.WithTestResource;
import io.quarkus.test.junit.QuarkusIntegrationTest;

/**
 * I1 of the review, CAP-410: the relay publishes the outbox in the order in which it received the rows. Two events of
 * one instant, whose ids sort the other way, leave in their order of insertion.
 */
@QuarkusIntegrationTest
@WithTestResource(value = PostgresResource.class, scope = TestResourceScope.RESTRICTED_TO_CLASS)
class OutboxOrderIT {

    private static final String FIRST = "ffffffff-ffff-7fff-bfff-ffffffffffff";
    private static final String SECOND = "00000000-0000-7000-8000-000000000000";

    @Test
    void eventsOfOneInstantLeaveInTheOrderOfInsertion() throws Exception {
        assumeTrue(Modes.embedded(), "the outbox exists in embedded mode only");
        OffsetDateTime at = OffsetDateTime.parse("2026-06-26T15:00:00Z");
        try (Connection c = PostgresResource.connect()) {
            c.setAutoCommit(false);
            try (PreparedStatement s = c.prepareStatement("INSERT INTO registry.outbox_event"
                    + " (id, aggregatetype, aggregateid, type, payload, created_at)"
                    + " VALUES (?, 'filing', ?, 'org.fpsot.registry.filing.recorded', '{}'::jsonb, ?)")) {
                for (String id : List.of(FIRST, SECOND)) {
                    s.setObject(1, UUID.fromString(id));
                    s.setString(2, id);
                    s.setObject(3, at);
                    s.addBatch();
                }
                s.executeBatch();
            }
            c.commit();
        }
        for (int i = 0; i < 100 && PostgresResource.count("registry.outbox_event WHERE published_at IS NULL") > 0; i++) {
            Thread.sleep(100);
        }
        assertEquals(List.of(FIRST, SECOND), published());
    }

    private static List<String> published() throws SQLException {
        List<String> out = new ArrayList<>();
        try (Connection c = PostgresResource.connect();
                Statement s = c.createStatement();
                ResultSet r = s.executeQuery("SELECT id::text FROM registry.outbox_event"
                        + " WHERE published_at IS NOT NULL ORDER BY published_at")) {
            while (r.next()) {
                out.add(r.getString(1));
            }
        }
        return out;
    }
}
