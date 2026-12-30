// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;

import org.fpsot.psc.registry.event.RegistryEvent;

/** Fires the events of the registry through the CDI event bus. */
@ApplicationScoped
class CdiRegistryEvents implements RegistryEvents {

    private final Event<RegistryEvent> bus;

    CdiRegistryEvents(Event<RegistryEvent> bus) {
        this.bus = bus;
    }

    @Override
    public void fire(RegistryEvent event) {
        bus.fire(event);
    }
}
