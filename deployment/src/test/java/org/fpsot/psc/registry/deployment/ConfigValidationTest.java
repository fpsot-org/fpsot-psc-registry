// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.deployment;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusExtensionTest;
import io.smallrye.config.ConfigValidationException;

/** CAP-407: an unknown key under {@code fpsot.registry} fails the startup, although a build-time root shares it. */
class ConfigValidationTest {

    @RegisterExtension
    static final QuarkusExtensionTest TEST = RegistryTests.extension(jar -> {
    })
            .overrideConfigKey("fpsot.registry.unknown", "1")
            .assertException(t -> {
                assertNotNull(Throwables.find(t, ConfigValidationException.class), () -> Throwables.describe(t));
                assertNotNull(Throwables.withMessage(t, "does not map to any root"), () -> Throwables.describe(t));
                assertNotNull(Throwables.withMessage(t, "fpsot.registry.unknown"), () -> Throwables.describe(t));
                Throwables.record("unknown-key", t);
            });

    @Test
    void neverRuns() {
        fail("the startup must fail before this test runs");
    }
}
