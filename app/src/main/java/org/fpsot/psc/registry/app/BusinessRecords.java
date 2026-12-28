// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

import java.time.Instant;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import io.quarkus.logging.Log;

/**
 * Writes the business record of each published event as one OpenTelemetry log record in JSON Lines (OBS-070, OBS-080).
 *
 * <p>
 * The category of this class has its own console handler, which prints the message alone, so each line of the standard
 * output is one JSON object. A record holds the event id, its type and the filing id, never a party or a value
 * (REG-103).
 */
@ApplicationScoped
public class BusinessRecords {

    private final String version;

    @Inject
    BusinessRecords(@ConfigProperty(name = "quarkus.application.version", defaultValue = "unknown") String version) {
        this.version = version;
    }

    /**
     * Writes the record of a published event.
     *
     * @param eventId the CloudEvents id
     * @param type the CloudEvents type
     * @param filingId the filing that the event records
     */
    void published(String eventId, String type, String filingId) {
        Log.info(line(Instant.now(), eventId, type, filingId, version));
    }

    /**
     * Builds the JSON line of a record. The values are ids and codes, which need no escaping.
     *
     * @return the JSON object, on one line
     */
    static String line(Instant now, String eventId, String type, String filingId, String version) {
        return "{\"timestamp\":\"" + now + "\",\"observedTimestamp\":\"" + now
                + "\",\"severityNumber\":9,\"severityText\":\"INFO\",\"eventName\":\"" + type
                + "\",\"body\":\"Registry event published\",\"resource\":{\"service.name\":\"fpsot-psc-registry-app\","
                + "\"service.version\":\"" + version + "\"},\"attributes\":{\"org.fpsot.event.id\":\"" + eventId
                + "\",\"org.fpsot.stream\":\"business\",\"org.fpsot.outcome\":\"success\",\"org.fpsot.objects\":"
                + "[{\"type\":\"Filing\",\"id\":\"" + filingId + "\",\"qualifier\":\"subject\"}]}}";
    }
}
