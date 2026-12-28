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

/**
 * Route 2 of CAP-201 by configuration: {@code quarkus.arc.selected-alternatives} gives an alternative with no priority
 * the priority {@code Integer.MAX_VALUE}, so it beats an alternative of priority 2000.
 */
class OverrideBySelectedAlternativesTest {

    @RegisterExtension
    static final QuarkusExtensionTest TEST = RegistryTests.extension(PatchedDecisions.class, ChosenDecisions.class)
            .overrideConfigKey("quarkus.arc.selected-alternatives", ChosenDecisions.class.getName());

    @Inject
    @Identifier("registry")
    DecisionService decisions;

    @Test
    void theSelectedAlternativeBeatsTheAlternativeWithAPriority() {
        assertEquals("chosen", RegistryTests.whoDecides(decisions));
    }

    /** An alternative with a priority in the application band. */
    @Alternative
    @Priority(2000)
    @ApplicationScoped
    @Identifier("registry")
    static class PatchedDecisions extends RegistryTests.NamedDecisions {
        PatchedDecisions() {
            super("patched");
        }
    }

    /** An alternative with no priority: ignored unless the configuration selects it. */
    @Alternative
    @ApplicationScoped
    @Identifier("registry")
    static class ChosenDecisions extends RegistryTests.NamedDecisions {
        ChosenDecisions() {
            super("chosen");
        }
    }
}
