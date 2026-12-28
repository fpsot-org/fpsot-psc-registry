// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import org.fpsot.psc.registry.event.RegistryEvent;

/**
 * Fires the events of a completion in process, as CDI events (CAP-508).
 *
 * <p>
 * The outbox stays the path of record; an observer that needs the commit uses
 * {@code @Observes(during = TransactionPhase.AFTER_SUCCESS)}.
 */
@FunctionalInterface
interface RegistryEvents {

    /**
     * Fires an event.
     *
     * @param event the event
     */
    void fire(RegistryEvent event);
}
