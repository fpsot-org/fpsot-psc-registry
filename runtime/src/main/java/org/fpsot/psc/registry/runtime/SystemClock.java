// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.time.Instant;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Typed;

import org.fpsot.psc.registry.api.Clock;

/** The default clock: the system clock, in UTC. */
@ApplicationScoped
@Typed(SystemClock.class)
public class SystemClock implements Clock {

    /** Creates the clock. */
    public SystemClock() {
    }

    @Override
    public Instant now() {
        return Instant.now();
    }
}
