// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app.fixture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A fixture answers only when the run time sets {@code fpsot.app.fixtures=true}; otherwise it is not found. */
class FixtureGuardTest {

    @Test
    void aClosedFixtureIsNotFound() {
        assertEquals(404, FixtureGuard.closed(false).orElseThrow().getStatus());
    }

    @Test
    void anOpenFixtureAnswers() {
        assertTrue(FixtureGuard.closed(true).isEmpty());
    }
}
