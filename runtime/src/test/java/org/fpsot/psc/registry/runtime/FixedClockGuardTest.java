// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.fpsot.psc.registry.runtime.RegistryConfig.ClockKind;
import org.junit.jupiter.api.Test;

import io.quarkus.runtime.configuration.ConfigurationException;

/** CAP-203 and TST-029: a fixed clock outside the test and dev profiles fails the startup. */
class FixedClockGuardTest {

    @Test
    void aFixedClockInTheProdProfileFails() {
        ConfigurationException e = assertThrows(ConfigurationException.class,
                () -> FixedClockGuard.check(ClockKind.FIXED, List.of("prod")));
        assertEquals(FixedClockGuard.MESSAGE, e.getMessage());
        assertEquals(java.util.Set.of("fpsot.registry.clock"), e.getConfigKeys());
    }

    @Test
    void aFixedClockInACustomProfileFails() {
        assertThrows(ConfigurationException.class, () -> FixedClockGuard.check(ClockKind.FIXED, List.of("staging")));
    }

    @Test
    void aFixedClockInTheTestOrDevProfileIsAllowed() {
        assertDoesNotThrow(() -> FixedClockGuard.check(ClockKind.FIXED, List.of("test")));
        assertDoesNotThrow(() -> FixedClockGuard.check(ClockKind.FIXED, List.of("dev")));
        assertDoesNotThrow(() -> FixedClockGuard.check(ClockKind.FIXED, List.of("it", "test")));
    }

    @Test
    void theSystemClockIsAllowedEverywhere() {
        assertDoesNotThrow(() -> FixedClockGuard.check(ClockKind.SYSTEM, List.of("prod")));
    }
}
