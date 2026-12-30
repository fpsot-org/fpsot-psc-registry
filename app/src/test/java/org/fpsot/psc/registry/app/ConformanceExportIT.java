// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import io.quarkus.test.common.TestResourceScope;
import io.quarkus.test.common.WithTestResource;
import io.quarkus.test.junit.QuarkusIntegrationTest;

/**
 * Demonstration 8: the assembly writes its own register in the layout of the fixtures of the registry specification,
 * so the unmodified checker of the specification can judge it (REG-006, REG-108, TST-044).
 *
 * <p>
 * It files the six filings at the instants of the fixture, issues the views, and exports what the API serves: the
 * filings that still have content, the chain and the tombstones, the log shards, the seven snapshots of the fixture, the
 * views and the events that the relay published. The salts come from a fixture of the test build, since the API never
 * shows them. Then {@code scripts/run-conformance.sh} runs the checker and its mutation cases on the export.
 */
@QuarkusIntegrationTest
@WithTestResource(value = PostgresResource.class, scope = TestResourceScope.RESTRICTED_TO_CLASS)
class ConformanceExportIT {

    private static final ObjectMapper JSON = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    /** The file names of the fixture filings that keep their content. */
    private static final Map<String, String> FILE_NAMES = Map.of("019a1b2c-3d4e-7f05-8a05-000000000502",
            "02-ownership-transfer", "019a1b2c-3d4e-7f05-8a05-000000000504", "04-destruction-order",
            "019a1b2c-3d4e-7f05-8a05-000000000505", "05-filing-correction", "019a1b2c-3d4e-7f05-8a05-000000000506",
            "06-license-renewal");

    /** The seven pairs of valid time and record time of the snapshots of the fixture. */
    private static final List<String[]> SNAPSHOTS = List.of(
            new String[] { "2026-06-01T12:00:00Z", "2026-06-01T12:00:00Z" },
            new String[] { "2026-06-01T12:00:00Z", "2026-07-31T12:00:00Z" },
            new String[] { "2026-06-20T12:00:00Z", "2026-06-30T12:00:00Z" },
            new String[] { "2026-06-20T12:00:00Z", "2026-07-31T12:00:00Z" },
            new String[] { "2026-06-20T12:00:00Z", "2026-08-10T12:00:00Z" },
            new String[] { "2031-06-01T12:00:00Z", "2031-06-01T12:00:00Z" },
            new String[] { "2036-06-01T12:00:00Z", "2036-06-01T12:00:00Z" });

    @Test
    void theExportPassesTheCheckerOfTheSpecification() throws Exception {
        assumeTrue(Modes.embedded(), "the export reads the registry of embedded mode");
        // A reader of the log after sequence 2 makes the register publish a checkpoint of size 2, as the fixture has.
        FixtureRegister.load(2);
        Registry.register("log/2026").then().statusCode(200);
        FixtureRegister.load();
        Path out = Path.of(System.getProperty("fpsot.app.basedir", "."), "target", "conformance", "pleasure-craft");
        deleteTree(out.getParent());
        Files.createDirectories(out.resolve("filings"));
        Files.createDirectories(out.resolve("events"));

        Registry.clock("2026-08-10T14:59:00Z");
        JsonNode search = read(Registry.post("/registry/v1/registers/pleasure-craft-licenses/searches",
                "{\"mode\":\"by-license-number\",\"keys\":{\"pleasure-craft-license-number\":\"ex-000001\"}}", 200));
        Registry.clock("2026-08-10T15:00:00Z");
        JsonNode agency = read(Registry.post("/registry/v1/registers/pleasure-craft-licenses/extracts",
                "{\"extractType\":\"certified-extract\",\"view\":\"agency\",\"accessPolicy\":\"enforcement-officers\","
                        + "\"subjects\":[{\"kind\":\"entitlement\",\"entityId\":"
                        + "\"019a1b2c-3d4e-7f04-8a04-000000000401\"}]}",
                201));
        JsonNode publicView = read(Registry.post("/registry/v1/registers/pleasure-craft-licenses/extracts",
                "{\"extractType\":\"public-view\",\"view\":\"public\"}", 201));

        ArrayNode chain = (ArrayNode) read(Registry.register("chain").then().statusCode(200).extract().asString());
        for (JsonNode entry : chain) {
            String id = entry.path("filingId").asText();
            JsonNode filing = read(Registry.filing(id).then().statusCode(200).extract().asString());
            if (!filing.has("destroyedByFiling")) {
                write(out.resolve("filings/" + FILE_NAMES.get(id) + ".json"), filing);
            }
        }
        ObjectNode chainDoc = JSON.createObjectNode();
        chainDoc.set("chainEntries", chain);
        chainDoc.set("tombstones", read(Registry.register("tombstones").then().statusCode(200).extract().asString()));
        write(out.resolve("chain.json"), chainDoc);
        write(out.resolve("salts.json"),
                read(io.restassured.RestAssured.get("/registry/test/salts").then().statusCode(200).extract()
                        .asString()));

        ObjectNode log = JSON.createObjectNode();
        ArrayNode shards = log.putArray("logShards");
        for (int year : new int[] { 2026, 2031 }) {
            shards.add(read(Registry.register("log/" + year).then().statusCode(200).extract().asString()));
        }
        write(out.resolve("log.json"), log);

        ObjectNode snapshots = JSON.createObjectNode();
        ArrayNode list = snapshots.putArray("snapshots");
        for (String[] at : SNAPSHOTS) {
            list.add(read(Registry.register("snapshot?validAt=" + at[0] + "&recordedAt=" + at[1]).then()
                    .statusCode(200).extract().asString()));
        }
        write(out.resolve("snapshots.json"), snapshots);

        ObjectNode views = JSON.createObjectNode();
        views.putArray("extracts").add(agency).add(publicView);
        views.putArray("searchRecords").add(search);
        write(out.resolve("views.json"), views);

        Files.writeString(out.resolve("parties.json"), Registry.resource("fpsot/registry/parties.json"),
                StandardCharsets.UTF_8);
        exportEvents(out.resolve("events"));

        int exit = runChecker(out);
        assertEquals(0, exit, "scripts/run-conformance.sh failed; see target/conformance/checker-output.txt");
    }

    /** The sequence of a fixture filing: the last digit of its id. */
    private static String seq(String filingId) {
        return filingId.substring(filingId.length() - 1);
    }

    /** The events that the export holds, by the key of their filing and kind, under their file names. */
    private static final Map<String, String> EXPORTED = Map.of("2/filing-recorded", "filing-recorded",
            "2/state-changed", "state-changed", "4/filing-recorded", "04-filing-recorded", "5/filing-recorded",
            "05-filing-recorded", "5/state-changed", "05-state-changed", "6/filing-recorded", "06-filing-recorded",
            "6/state-changed", "06-state-changed");

    /**
     * The rows of the events that the checker does not read: the four of the destroyed filings 1 and 3, whose filings
     * the register no longer holds, and the state change of destruction 4, whose rows the checker of REG-102 does not
     * describe. Each one is still checked here, against its schema and its exact rows.
     */
    private static final Map<String, Set<String>> LEFT_OUT = Map.of("1/filing-recorded", Set.of(),
            "1/state-changed", Set.of("opened asset 201", "opened owner-group 301", "opened entitlement 401"),
            "3/filing-recorded", Set.of(),
            "3/state-changed", Set.of("opened asset 201", "opened owner-group 301", "opened entitlement 401"),
            "4/state-changed",
            Set.of("destroyed asset 201", "destroyed owner-group 301", "destroyed entitlement 401"));

    /**
     * Waits until the relay published every row of the outbox, then copies the events that the checker reads and
     * checks the others.
     */
    private static void exportEvents(Path dir) throws Exception {
        int outbox = PostgresResource.count("registry.outbox_event");
        assertEquals(12, outbox, "two events for each of the six filings");
        List<Path> files = List.of();
        for (int i = 0; i < 100; i++) {
            files = OutboxRelayIT.waitForFiles(PostgresResource.eventsDir(), outbox);
            if (files.size() == outbox && PostgresResource.count("registry.outbox_event WHERE published_at IS NULL") == 0) {
                break;
            }
            Thread.sleep(100);
        }
        assertEquals(0, PostgresResource.count("registry.outbox_event WHERE published_at IS NULL"));
        assertEquals(outbox, files.size(), files::toString);
        Set<String> keys = new java.util.TreeSet<>();
        for (Path file : files) {
            JsonNode event = JSON.readTree(file.toFile());
            String type = event.path("type").asText();
            String kind = type.endsWith(".filing.recorded") ? "filing-recorded" : "state-changed";
            String key = seq(event.path("data").path("filingId").asText()) + "/" + kind;
            assertTrue(keys.add(key), "one event " + key);
            if (EXPORTED.containsKey(key)) {
                write(dir.resolve(EXPORTED.get(key) + ".json"), event);
                continue;
            }
            Set<com.networknt.schema.ValidationMessage> errors = OutboxRelayIT.schema(type)
                    .validate(event.path("data"));
            assertTrue(errors.isEmpty(), key + ": " + errors);
            Set<String> rows = new java.util.HashSet<>();
            for (JsonNode r : event.path("data").path("rows")) {
                String id = r.path("entityId").asText();
                rows.add(r.path("change").asText() + " " + r.path("kind").asText() + " " + id.substring(id.length() - 3));
            }
            assertEquals(LEFT_OUT.get(key), rows, key);
            assertEquals(event.path("data").path("rows").size(), rows.size(), key + " lists each row once");
        }
        java.util.Set<String> all = new java.util.TreeSet<>(EXPORTED.keySet());
        all.addAll(LEFT_OUT.keySet());
        assertEquals(all, keys);
    }

    private static int runChecker(Path export) throws IOException, InterruptedException {
        Path base = Path.of(System.getProperty("fpsot.app.basedir", "."));
        Path report = base.resolve("target/conformance/checker-output.txt");
        Process p = new ProcessBuilder("bash", base.resolve("../scripts/run-conformance.sh").toString(),
                export.toString()).redirectErrorStream(true).redirectOutput(report.toFile()).start();
        int exit = p.waitFor();
        System.out.println(Files.readString(report));
        return exit;
    }

    private static JsonNode read(String body) throws IOException {
        return JSON.readTree(body);
    }

    private static void write(Path file, JsonNode node) throws IOException {
        Files.writeString(file, JSON.writeValueAsString(node) + "\n", StandardCharsets.UTF_8);
    }

    private static void deleteTree(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return;
        }
        try (var s = Files.walk(dir)) {
            for (Path p : s.sorted(java.util.Comparator.reverseOrder()).toList()) {
                Files.delete(p);
            }
        }
    }
}
