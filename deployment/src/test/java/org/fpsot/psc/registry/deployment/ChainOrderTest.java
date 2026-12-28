// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.deployment;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.arc.All;
import io.quarkus.test.QuarkusExtensionTest;

/** CAP-205: {@code @All List} sorts the chain by priority, higher first, and a bean with no priority counts as 0. */
class ChainOrderTest {

    @RegisterExtension
    static final QuarkusExtensionTest TEST = RegistryTests.extension(Rule.class, Hundred.class, Ten.class,
            Unranked.class);

    @Inject
    @All
    List<Rule> rules;

    @Test
    void theChainRunsHigherPrioritiesFirst() {
        assertEquals(List.of(100, 10, 0), rules.stream().map(Rule::rank).toList());
    }

    /** A rule of a chain, for this test only. */
    interface Rule {
        /** @return the priority that the rule declares, 0 when none */
        int rank();
    }

    @ApplicationScoped
    @Priority(100)
    static class Hundred implements Rule {
        @Override
        public int rank() {
            return 100;
        }
    }

    @ApplicationScoped
    @Priority(10)
    static class Ten implements Rule {
        @Override
        public int rank() {
            return 10;
        }
    }

    @ApplicationScoped
    static class Unranked implements Rule {
        @Override
        public int rank() {
            return 0;
        }
    }
}
