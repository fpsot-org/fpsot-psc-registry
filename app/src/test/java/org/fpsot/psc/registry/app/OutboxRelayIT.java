// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;

import io.quarkus.test.common.TestResourceScope;
import io.quarkus.test.common.WithTestResource;
import io.quarkus.test.junit.QuarkusIntegrationTest;

/**
 * The relay of the assembly publishes the outbox: one CloudEvents file per event, each valid against the schema of its
 * type, and every row marked published (CAP-410, CAP-508, REG-102).
 */
@QuarkusIntegrationTest
@WithTestResource(value = PostgresResource.class, scope = TestResourceScope.RESTRICTED_TO_CLASS)
class OutboxRelayIT {

    private static final ObjectMapper JSON = new ObjectMapper();

    @Test
    void everyEventLeavesAsAValidCloudEvent() throws Exception {
        assumeTrue(Modes.embedded(), "the outbox exists in embedded mode only");
        FixtureRegister.load(2);
        List<Path> files = waitForFiles(PostgresResource.eventsDir(), 4);
        assertEquals(4, files.size(), files::toString);
        for (Path file : files) {
            JsonNode event = JSON.readTree(file.toFile());
            assertEquals("1.0", event.path("specversion").asText());
            assertEquals("/registry/v1/filings", event.path("source").asText());
            Set<ValidationMessage> errors = schema(event.path("type").asText()).validate(event.path("data"));
            assertTrue(errors.isEmpty(), file + ": " + errors);
        }
        assertEquals(0, PostgresResource.count("registry.outbox_event WHERE published_at IS NULL"));
    }

    static List<Path> waitForFiles(Path dir, int expected) throws IOException, InterruptedException {
        for (int i = 0; i < 100; i++) {
            if (Files.isDirectory(dir)) {
                try (Stream<Path> s = Files.list(dir)) {
                    List<Path> files = s.filter(f -> f.getFileName().toString().endsWith(".json")).sorted().toList();
                    if (files.size() >= expected) {
                        return files;
                    }
                }
            }
            Thread.sleep(100);
        }
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        try (Stream<Path> s = Files.list(dir)) {
            return s.filter(f -> f.getFileName().toString().endsWith(".json")).sorted().toList();
        }
    }

    static JsonSchema schema(String type) throws IOException {
        try (InputStream in = OutboxRelayIT.class.getClassLoader()
                .getResourceAsStream("org/fpsot/psc/registry/events/" + type + ".schema.json")) {
            return JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012).getSchema(in);
        }
    }
}
