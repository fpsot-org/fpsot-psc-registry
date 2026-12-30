// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.deployment;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusProdModeTest;

/**
 * CAP-203 and TST-029: a production jar started with {@code fpsot.registry.clock=fixed} given at run time only, which
 * the build guard cannot see, fails at startup.
 */
class FixedClockRunTimeGuardTest {

    @RegisterExtension
    static final QuarkusProdModeTest TEST = new QuarkusProdModeTest()
            .withApplicationRoot(jar -> jar.addClasses(Throwables.class))
            .withConfigurationResource("registry-base.properties")
            .setApplicationName("fixed-clock-run-time-guard")
            .setApplicationVersion("0.1.0")
            .setRuntimeProperties(Map.of("fpsot.registry.clock", "fixed",
                    "fpsot.registry.clock-fixed-at", "2026-05-20T12:00:00Z"))
            .setRun(true)
            .setExpectExit(true);

    @Test
    void theStartupFails() {
        assertNotEquals(0, TEST.getExitCode());
        assertTrue(TEST.getStartupConsoleOutput()
                .contains("fpsot.registry.clock=fixed is allowed in the test and dev profiles only"),
                TEST::getStartupConsoleOutput);
    }
}
