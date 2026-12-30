// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.deployment;

import static org.junit.jupiter.api.Assertions.assertEquals;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import org.fpsot.psc.registry.api.DecisionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusExtensionTest;
import io.smallrye.common.annotation.Identifier;

/** Route 1 of CAP-201: a plain bean of the same type and qualifier makes the {@code @DefaultBean} step aside. */
class OverrideByDefaultBeanTest {

    @RegisterExtension
    static final QuarkusExtensionTest TEST = RegistryTests.extension(CityDecisions.class);

    @Inject
    @Identifier("registry")
    DecisionService decisions;

    @Test
    void thePlainAdopterBeanBeatsTheDefault() {
        assertEquals("city", RegistryTests.whoDecides(decisions));
    }

    /** The decision service of a fictional city: a plain bean, no alternative, no priority. */
    @ApplicationScoped
    @Identifier("registry")
    static class CityDecisions extends RegistryTests.NamedDecisions {
        CityDecisions() {
            super("city");
        }
    }
}
