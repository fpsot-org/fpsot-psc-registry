// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.deployment;

import static org.junit.jupiter.api.Assertions.assertEquals;

import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;
import jakarta.inject.Inject;

import org.fpsot.psc.registry.api.DecisionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusExtensionTest;
import io.smallrye.common.annotation.Identifier;

/** Route 2 of CAP-201: an {@code @Alternative @Priority} class beats the default and any plain bean. */
class OverrideByAlternativeTest {

    @RegisterExtension
    static final QuarkusExtensionTest TEST = RegistryTests.extension(CityDecisions.class, PatchedDecisions.class);

    @Inject
    @Identifier("registry")
    DecisionService decisions;

    @Test
    void theAlternativeClassBeatsTheDefaultAndThePlainBean() {
        assertEquals("patched", RegistryTests.whoDecides(decisions));
    }

    /** A plain adopter bean, which alone would beat the default. */
    @ApplicationScoped
    @Identifier("registry")
    static class CityDecisions extends RegistryTests.NamedDecisions {
        CityDecisions() {
            super("city");
        }
    }

    /** A local patch in the application band of priorities. */
    @Alternative
    @Priority(2000)
    @ApplicationScoped
    @Identifier("registry")
    static class PatchedDecisions extends RegistryTests.NamedDecisions {
        PatchedDecisions() {
            super("patched");
        }
    }
}
