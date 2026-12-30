// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.deployment;

import static org.junit.jupiter.api.Assertions.assertEquals;

import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.Dependent;
import jakarta.enterprise.inject.Alternative;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;

import org.fpsot.psc.registry.api.DecisionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusExtensionTest;
import io.smallrye.common.annotation.Identifier;

/** Route 2 of CAP-201 on a producer method: {@code @Alternative @Priority} on the method itself. */
class OverrideByAlternativeProducerTest {

    @RegisterExtension
    static final QuarkusExtensionTest TEST = RegistryTests.extension(PatchProducer.class);

    @Inject
    @Identifier("registry")
    DecisionService decisions;

    @Test
    void theAlternativeProducerBeatsTheDefault() {
        assertEquals("produced", RegistryTests.whoDecides(decisions));
    }

    /** Produces the patch; the producer class itself is a plain bean. */
    @Dependent
    static class PatchProducer {

        @Produces
        @Alternative
        @Priority(2000)
        @ApplicationScoped
        @Identifier("registry")
        DecisionService patched() {
            return new RegistryTests.NamedDecisions("produced") {
            };
        }
    }
}
