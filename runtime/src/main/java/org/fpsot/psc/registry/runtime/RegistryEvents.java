// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import org.fpsot.psc.registry.event.RegistryEvent;

/**
 * Fires the events of a completion in process, as CDI events (CAP-508).
 *
 * <p>
 * The outbox stays the path of record (CAP-508). The events are fired before the completing transaction commits: a
 * synchronous observer with a plain {@code @Observes} runs inside that transaction, sees uncommitted state, and rolls
 * the completion back if it throws. {@code @Observes(during = TransactionPhase.AFTER_SUCCESS)} is the safe phase: the
 * observer runs only once the filing is committed.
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
