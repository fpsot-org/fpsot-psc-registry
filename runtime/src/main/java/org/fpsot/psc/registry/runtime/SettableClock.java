// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.time.Instant;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Typed;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.transaction.Transactional.TxType;

import org.fpsot.psc.registry.api.Clock;

/**
 * A clock that stands still until a test sets it, for test builds that replay the dates of the fixtures (TST-029).
 *
 * <p>
 * It serves when {@code fpsot.registry.clock=fixed}; it starts at {@code fpsot.registry.clock-fixed-at}.
 */
@ApplicationScoped
@Typed(SettableClock.class)
public class SettableClock implements Clock {

    private final AtomicReference<Instant> now;

    @Inject
    SettableClock(RegistryConfig config) {
        this(config.clock() == RegistryConfig.ClockKind.FIXED ? config.clockFixedAt().orElseThrow(
                () -> new IllegalStateException("fpsot.registry.clock=fixed needs fpsot.registry.clock-fixed-at"))
                : Instant.EPOCH);
    }

    SettableClock(Instant start) {
        this.now = new AtomicReference<>(Objects.requireNonNull(start, "start"));
    }

    @Override
    @Transactional(TxType.REQUIRES_NEW)
    public Instant now() {
        return now.get();
    }

    /**
     * Sets the instant that the clock gives from now on.
     *
     * @param instant the new instant
     */
    @Transactional(TxType.REQUIRES_NEW)
    public void set(Instant instant) {
        now.set(Objects.requireNonNull(instant, "instant"));
    }
}
