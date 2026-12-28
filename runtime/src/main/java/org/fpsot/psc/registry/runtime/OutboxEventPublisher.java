// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Typed;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.transaction.Transactional.TxType;

import org.fpsot.psc.registry.api.Clock;
import org.fpsot.psc.registry.api.EventPublisher;
import org.fpsot.psc.registry.event.RegistryEvent;

import io.smallrye.common.annotation.Identifier;

/**
 * The default event publisher: it writes each event to the outbox of the register, as a CloudEvents envelope
 * (REG-102, CAP-410).
 *
 * <p>
 * It runs in its own transaction (CAP-500). The filing service does not call it: a completion writes its events to
 * the same outbox in its own transaction, so that an event leaves only with the filing it records. A relay of the
 * application reads the outbox and exports it.
 */
@ApplicationScoped
@Typed(OutboxEventPublisher.class)
public class OutboxEventPublisher implements EventPublisher {

    private final RecordStore records;
    private final RegistryCatalog catalog;
    private final Clock clock;

    @Inject
    OutboxEventPublisher(RecordStore records, RegistryCatalog catalog, @Identifier("registry") Clock clock) {
        this.records = records;
        this.catalog = catalog;
        this.clock = clock;
    }

    @Override
    @Transactional(TxType.REQUIRES_NEW)
    public void publish(RegistryEvent event) {
        records.outbox(Outbox.row(event, catalog.eventSource(), clock.now()));
    }
}
