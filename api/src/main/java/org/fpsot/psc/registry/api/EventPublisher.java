// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import org.fpsot.psc.registry.event.RegistryEvent;

/**
 * The port that publishes the business events of a register (REG-102).
 *
 * <p>
 * The local default writes each event to the outbox of the register, in the transaction of the completion.
 */
public interface EventPublisher {

    /**
     * Publishes an event.
     *
     * <p>
     * Not idempotent: each call publishes a new event with a new id; a consumer drops duplicates by source and id
     * (API-104).
     *
     * @param event the event data
     */
    @Idempotent(false)
    void publish(RegistryEvent event);
}
