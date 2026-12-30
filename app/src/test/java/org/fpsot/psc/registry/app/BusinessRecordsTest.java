// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/** A business record is one OBS-080 line with the members of OBS-070 to OBS-073. */
class BusinessRecordsTest {

    @Test
    void aRecordedFilingIsACompletedActivity() throws Exception {
        JsonNode r = new ObjectMapper().readTree(BusinessRecords.line(Instant.parse("2026-06-26T15:00:01Z"),
                "019f0471-e180-772a-8f88-d7df63f57f08", "org.fpsot.registry.filing.recorded",
                "019a1b2c-3d4e-7f05-8a05-000000000502", "0.1.0"));
        assertEquals("org.fpsot.observability.activity.transitioned", r.path("eventName").asText());
        JsonNode a = r.path("attributes");
        assertEquals("business", a.path("org.fpsot.stream").asText());
        assertEquals("record-filing", a.path("org.fpsot.activity.key").asText());
        assertEquals("complete", a.path("org.fpsot.lifecycle").asText());
        assertEquals("org.fpsot.registry.filing.recorded", a.path("org.fpsot.registry.event.type").asText());
        JsonNode object = a.path("org.fpsot.objects").path(0);
        assertEquals("Filing", object.path("type").asText());
        assertEquals("019a1b2c-3d4e-7f05-8a05-000000000502", object.path("id").asText());
        assertEquals("subject", object.path("qualifier").asText());
        assertEquals(3, object.size());
    }

    @Test
    void aStateChangeIsItsOwnActivity() throws Exception {
        JsonNode r = new ObjectMapper().readTree(BusinessRecords.line(Instant.EPOCH, "e", "org.fpsot.registry.state.changed",
                "f", "0.1.0"));
        assertEquals("change-register-state", r.path("attributes").path("org.fpsot.activity.key").asText());
    }
}
