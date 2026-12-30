// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

import org.fpsot.psc.registry.event.CloudEventEnvelope;
import org.fpsot.psc.registry.event.RegistryEvent;
import org.fpsot.psc.registry.rules.Canonical;

/** Builds the outbox row of an event: its CloudEvents envelope in canonical JSON. */
final class Outbox {

    /** The aggregate type of every event of the registry. */
    static final String AGGREGATE = "filing";

    private Outbox() {
    }

    static RecordStore.OutboxRow row(RegistryEvent event, String source, Instant at) {
        UUID id = UuidV7.of(at);
        CloudEventEnvelope envelope = CloudEventEnvelope.of(event, id.toString(), at, source);
        return new RecordStore.OutboxRow(id, AGGREGATE, event.filingId(), event.type(),
                new String(Canonical.bytes(envelope), StandardCharsets.UTF_8), at);
    }
}
