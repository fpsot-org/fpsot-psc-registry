// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.util.List;
import java.util.Set;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;

import org.fpsot.psc.registry.runtime.RegistryConfig.ClockKind;

import io.quarkus.runtime.StartupEvent;
import io.quarkus.runtime.configuration.ConfigUtils;
import io.quarkus.runtime.configuration.ConfigurationException;

/**
 * Fails the startup when the clock is fixed outside the {@code test} and {@code dev} profiles (CAP-203, TST-029).
 *
 * <p>
 * The deployment module fails a production build that sets the clock. This check also catches a value given at run
 * time only, such as an environment variable of the host.
 */
@ApplicationScoped
class FixedClockGuard {

    /** The message of the startup failure. */
    static final String MESSAGE = "fpsot.registry.clock=fixed is allowed in the test and dev profiles only";

    private static final Set<String> ALLOWED_PROFILES = Set.of("test", "dev");

    private final RegistryConfig config;

    @Inject
    FixedClockGuard(RegistryConfig config) {
        this.config = config;
    }

    void onStart(@Observes StartupEvent event) {
        check(config.clock(), ConfigUtils.getProfiles());
    }

    /**
     * Throws when the clock is fixed and no active profile is {@code test} or {@code dev}.
     *
     * @param clock the clock kind
     * @param profiles the active profiles
     */
    static void check(ClockKind clock, List<String> profiles) {
        if (clock == ClockKind.FIXED && profiles.stream().noneMatch(ALLOWED_PROFILES::contains)) {
            throw new ConfigurationException(MESSAGE, Set.of("fpsot.registry.clock"));
        }
    }
}
