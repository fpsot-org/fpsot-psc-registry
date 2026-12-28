// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import org.fpsot.psc.registry.event.RegistryEvent;

/**
 * The provider type that publishes the business events of a register (REG-102).
 *
 * <p>
 * The local default writes each event to the outbox of the register, in the transaction of the completion.
 *
 * <p>
 * A provider type; its implementation joins the transaction of the port operation that calls it.
 */
public interface EventPublisher {

    /**
     * Publishes an event.
     *
     * <p>
     * Not idempotent, and called without a key: the runtime calls it inside the transaction that completes a filing,
     * and dedupes by the filing id. A consumer drops duplicates by source and id
     * (API-104).
     *
     * @param event the event data
     */
    @Idempotent(false)
    void publish(RegistryEvent event);
}
