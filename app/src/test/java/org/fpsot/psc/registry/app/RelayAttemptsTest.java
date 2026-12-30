// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.app;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The relay gives up on a row after a number of failed attempts, so one bad row never blocks the others. */
class RelayAttemptsTest {

    @Test
    void aRowIsSkippedAfterItsLastAttempt() {
        RelayAttempts attempts = new RelayAttempts(3);
        assertFalse(attempts.failed("a"));
        assertFalse(attempts.failed("a"));
        assertTrue(attempts.failed("a"), "the third failure gives up");
        assertTrue(attempts.skipped("a"));
        assertFalse(attempts.skipped("b"));
    }

    @Test
    void aSuccessForgetsTheFailures() {
        RelayAttempts attempts = new RelayAttempts(2);
        attempts.failed("a");
        attempts.succeeded("a");
        assertFalse(attempts.failed("a"));
    }
}
