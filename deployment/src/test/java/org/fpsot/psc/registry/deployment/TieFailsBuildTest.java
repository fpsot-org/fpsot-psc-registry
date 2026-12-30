// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.deployment;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;
import jakarta.enterprise.inject.AmbiguousResolutionException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusExtensionTest;
import io.smallrye.common.annotation.Identifier;

/** CAP-202: two alternatives of one priority tie, and a tie fails the build. */
class TieFailsBuildTest {

    @RegisterExtension
    static final QuarkusExtensionTest TEST = RegistryTests.extension(FirstPatch.class, SecondPatch.class)
            .assertException(t -> {
                Throwable ambiguous = Throwables.find(t, AmbiguousResolutionException.class);
                assertInstanceOf(AmbiguousResolutionException.class, ambiguous, () -> Throwables.describe(t));
                assertTrue(ambiguous.getMessage().contains("Ambiguous dependencies for type"),
                        ambiguous::getMessage);
                assertTrue(ambiguous.getMessage().contains("org.fpsot.psc.registry.api.DecisionService"),
                        ambiguous::getMessage);
                Throwables.record("tie", t);
            });

    @Test
    void neverRuns() {
        fail("the build must fail before this test runs");
    }

    /** A first patch of priority 2000. */
    @Alternative
    @Priority(2000)
    @ApplicationScoped
    @Identifier("registry")
    static class FirstPatch extends RegistryTests.NamedDecisions {
        FirstPatch() {
            super("first");
        }
    }

    /** A second patch of the same priority. */
    @Alternative
    @Priority(2000)
    @ApplicationScoped
    @Identifier("registry")
    static class SecondPatch extends RegistryTests.NamedDecisions {
        SecondPatch() {
            super("second");
        }
    }
}
