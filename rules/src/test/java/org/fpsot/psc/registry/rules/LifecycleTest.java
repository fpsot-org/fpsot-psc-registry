// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LifecycleTest {

    private static final String LICENSE = "pleasure-craft-license";
    private final LifecycleMachine machine = new LifecycleMachine(TestResources.pack());

    @ParameterizedTest
    @CsvSource({ "active, ownership-transfer, active", "active, license-renewal, active",
            "expired, license-renewal, active", "active, particulars-change, active",
            "active, license-cancellation, cancelled" })
    void filingTransitionsOfThePack(String from, String filingType, String to) {
        assertEquals(Optional.of(to), machine.next(LICENSE, from, filingType));
    }

    @Test
    void scheduledEventEndsTheValidity() {
        assertEquals(Optional.of("expired"), machine.onScheduledEvent(LICENSE, "active", "validity-ended"));
        assertEquals(Optional.empty(), machine.next(LICENSE, "active", "validity-ended"));
    }

    @ParameterizedTest
    @CsvSource({ "cancelled, license-renewal", "expired, ownership-transfer", "active, license-issue",
            "active, filing-correction" })
    void noOtherTransition(String from, String filingType) {
        assertEquals(Optional.empty(), machine.next(LICENSE, from, filingType));
    }

    @Test
    void unknownClassHasNoTransition() {
        assertEquals(Optional.empty(), machine.next("drone-certificate", "active", "license-renewal"));
    }
}
