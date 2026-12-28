// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.deployment;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;
import jakarta.inject.Inject;

import org.fpsot.psc.registry.deployment.ChainOrderTest.Hundred;
import org.fpsot.psc.registry.deployment.ChainOrderTest.Rule;
import org.fpsot.psc.registry.deployment.ChainOrderTest.Ten;
import org.fpsot.psc.registry.deployment.ChainOrderTest.Unranked;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.arc.All;
import io.quarkus.test.QuarkusExtensionTest;

/** CAP-205 against CAP-201: one {@code @Alternative} member removes every plain member from the chain. */
class ChainWithAlternativeTest {

    @RegisterExtension
    static final QuarkusExtensionTest TEST = RegistryTests.extension(ChainOrderTest.class, Rule.class, Hundred.class,
            Ten.class, Unranked.class, Patch.class);

    @Inject
    @All
    List<Rule> rules;

    @Test
    void theAlternativeIsTheWholeChain() {
        assertEquals(List.of(5), rules.stream().map(Rule::rank).toList());
    }

    @Alternative
    @Priority(5)
    @ApplicationScoped
    static class Patch implements Rule {
        @Override
        public int rank() {
            return 5;
        }
    }
}
