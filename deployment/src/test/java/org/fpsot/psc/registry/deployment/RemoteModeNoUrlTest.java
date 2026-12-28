// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.deployment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.fail;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.runtime.configuration.ConfigurationException;
import io.quarkus.test.QuarkusExtensionTest;

/**
 * Review focus 5 and CAP-203: a remote build without {@code quarkus.rest-client.registry.url} fails at startup, so a
 * misconfigured deployment never passes its readiness check.
 */
class RemoteModeNoUrlTest {

    @RegisterExtension
    static final QuarkusExtensionTest TEST = RegistryTests.remoteExtension(IfBuildPropertyRemoteTest.FakeRemote.class)
            .overrideConfigKey("quarkus.rest-client.registry.url", "")
            .assertException(t -> {
                Throwable found = Throwables.find(t, ConfigurationException.class);
                assertNotNull(found, () -> Throwables.describe(t));
                assertEquals("fpsot.registry.mode is remote but quarkus.rest-client.registry.url is not set",
                        found.getMessage());
                Throwables.record("remote-no-url", t);
            });

    @Test
    void neverRuns() {
        fail("the startup must fail before this test runs");
    }
}
