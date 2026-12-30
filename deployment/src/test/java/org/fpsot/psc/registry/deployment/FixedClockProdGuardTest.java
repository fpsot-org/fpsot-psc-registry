// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.deployment;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusProdModeTest;

/** TST-029: a fixed clock is for test and dev builds; a production build with {@code fpsot.registry.clock=fixed} fails. */
class FixedClockProdGuardTest {

    @RegisterExtension
    static final QuarkusProdModeTest TEST = new QuarkusProdModeTest()
            .withApplicationRoot(jar -> jar.addClasses(Throwables.class))
            .withConfigurationResource("registry-base.properties")
            .setApplicationName("fixed-clock-guard")
            .setApplicationVersion("0.1.0")
            .overrideConfigKey("fpsot.registry.clock", "fixed")
            .overrideConfigKey("fpsot.registry.clock-fixed-at", "2026-05-20T12:00:00Z")
            .assertBuildException(t -> {
                assertNotNull(Throwables.withMessage(t, RegistryProcessor.FIXED_CLOCK_IN_PROD),
                        () -> Throwables.describe(t));
                Throwables.record("fixed-clock-prod", t);
            });

    @Test
    void neverRuns() {
        fail("the build must fail before this test runs");
    }
}
