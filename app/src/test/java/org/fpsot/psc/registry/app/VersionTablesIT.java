// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.RegisterDeclaration;
import org.fpsot.psc.registry.model.Tombstone;
import org.fpsot.psc.registry.rules.Canonical;
import org.fpsot.psc.registry.rules.PackLoader;
import org.fpsot.psc.registry.rules.ProfileLoader;
import org.fpsot.psc.registry.rules.Replay;
import org.fpsot.psc.registry.rules.RowVersion;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.quarkus.test.common.TestResourceScope;
import io.quarkus.test.common.WithTestResource;
import io.quarkus.test.junit.QuarkusIntegrationTest;

/**
 * I3 of the review, REG-043: after the six filings of the fixture, two corrections and a destruction among them, the
 * current rows of the version tables equal the replay of the filings, row for row. Each completion wrote only what it
 * changed, so superseded versions keep their record times, and the content of the destroyed filings is gone.
 */
@QuarkusIntegrationTest
@WithTestResource(value = PostgresResource.class, scope = TestResourceScope.RESTRICTED_TO_CLASS)
class VersionTablesIT {

    private static final ObjectMapper JSON = new ObjectMapper();

    /** One row of a version table, as comparable values. */
    private record Row(String kind, String entityId, String createdBy, Instant validFrom, String endedBy,
            Instant validTo, JsonNode document) {
    }

    @Test
    void theCurrentRowsEqualTheReplay() throws Exception {
        assumeTrue(Modes.embedded(), "the version tables exist in embedded mode only");
        FixtureRegister.load();

        List<Filing> held = new ArrayList<>();
        List<Tombstone> tombstones = new ArrayList<>();
        for (Map<String, Object> entry : Registry.register("chain").then().statusCode(200).extract().jsonPath()
                .<Map<String, Object>> getList("$")) {
            String body = Registry.filing((String) entry.get("filingId")).then().statusCode(200).extract().asString();
            JsonNode tree = JSON.readTree(body);
            if (tree.has("destroyedByFiling")) {
                tombstones.add(Canonical.reader().treeToValue(tree, Tombstone.class));
            } else if ("completed".equals(tree.path("processingStatus").asText())) {
                held.add(Canonical.reader().treeToValue(tree, Filing.class));
            }
        }
        RegisterDeclaration reg = ProfileLoader.loadDefaults().register(Registry.REGISTER).orElseThrow();
        List<RowVersion> replayed = new Replay(PackLoader.loadDefault(reg.pack().code()), ZoneId.of(reg.timeZone()))
                .replay(held, tombstones).versions(Instant.parse("2100-01-01T00:00:00Z"));
        Set<Row> expected = new HashSet<>();
        for (RowVersion v : replayed) {
            expected.add(new Row(v.row() == null ? "destroyed/" + v.kind().code() : v.kind().code(), v.id(),
                    v.createdByFiling(), v.validFrom(), v.endedByFiling(), v.validTo(),
                    v.row() == null ? null : JSON.readTree(Canonical.bytes(v.row()))));
        }

        List<Row> current = rows("record_to IS NULL");
        assertEquals(expected.size(), current.size(), current::toString);
        assertEquals(expected, new HashSet<>(current));
        assertTrue(!rows("record_to IS NOT NULL").isEmpty(), "the corrections closed versions and kept them");
        for (Row r : rows("TRUE")) {
            assertTrue(!FixtureRegister.IDS.get(0).equals(r.createdBy()) && !FixtureRegister.IDS.get(2).equals(
                    r.createdBy()) || r.document() == null, "no content of a destroyed filing: " + r);
        }
    }

    private static List<Row> rows(String where) throws SQLException {
        List<Row> out = new ArrayList<>();
        try (Connection c = PostgresResource.connect(); Statement s = c.createStatement()) {
            for (String kind : List.of("asset", "owner_group", "entitlement", "encumbrance")) {
                try (ResultSet r = s.executeQuery("SELECT entity_id::text, created_by_filing::text, valid_from,"
                        + " ended_by_filing::text, valid_to, row_document::text FROM registry." + kind + "_version WHERE "
                        + where)) {
                    while (r.next()) {
                        out.add(new Row(kind.replace('_', '-'), r.getString(1), r.getString(2),
                                r.getObject(3, java.time.OffsetDateTime.class).toInstant(), r.getString(4),
                                instant(r.getObject(5, java.time.OffsetDateTime.class)), json(r.getString(6))));
                    }
                }
            }
            try (ResultSet r = s.executeQuery("SELECT kind, entity_id::text, created_by_filing::text, valid_from,"
                    + " ended_by_filing::text, valid_to FROM registry.destroyed_row WHERE " + where)) {
                while (r.next()) {
                    out.add(new Row("destroyed/" + r.getString(1), r.getString(2), r.getString(3),
                            r.getObject(4, java.time.OffsetDateTime.class).toInstant(), r.getString(5),
                            instant(r.getObject(6, java.time.OffsetDateTime.class)), null));
                }
            }
        }
        return out;
    }

    private static Instant instant(java.time.OffsetDateTime t) {
        return t == null ? null : t.toInstant();
    }

    private static JsonNode json(String text) {
        try {
            return JSON.readTree(text);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }
}
