// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.deployment;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusExtensionTest;

/** CAP-501: the mode is {@code embedded} or {@code remote}; a typo fails the build instead of dropping the adapter. */
class UnknownModeFailsBuildTest {

    @RegisterExtension
    static final QuarkusExtensionTest TEST = RegistryTests.extension(jar -> {
    })
            .overrideConfigKey("fpsot.registry.mode", "embeded")
            .assertException(t -> {
                assertNotNull(Throwables.withMessage(t, "fpsot.registry.mode must be embedded or remote, not embeded"),
                        () -> Throwables.describe(t));
                Throwables.record("unknown-mode", t);
            });

    @Test
    void neverRuns() {
        fail("the build must fail before this test runs");
    }
}
