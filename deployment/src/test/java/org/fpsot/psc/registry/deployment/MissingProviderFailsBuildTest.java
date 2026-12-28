// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.deployment;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusExtensionTest;

/**
 * CAP-203 and CAP-501: in remote mode the embedded adapter is not built, and without the client module no bean
 * provides the port, so the build fails with the message of the deployment module.
 */
class MissingProviderFailsBuildTest {

    @RegisterExtension
    static final QuarkusExtensionTest TEST = RegistryTests.extension(jar -> {
    })
            .overrideConfigKey("fpsot.registry.mode", "remote")
            .assertException(t -> {
                assertNotNull(Throwables.withMessage(t, RegistryProcessor.NO_FILING_SERVICE), () -> Throwables.describe(t));
                Throwables.record("missing-provider", t);
            });

    @Test
    void neverRuns() {
        fail("the build must fail before this test runs");
    }
}
