// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import static org.fpsot.psc.registry.model.ProcessingStatus.COMPLETED;
import static org.fpsot.psc.registry.model.ProcessingStatus.IN_PROGRESS;
import static org.fpsot.psc.registry.model.ProcessingStatus.RECEIVED;
import static org.fpsot.psc.registry.model.ProcessingStatus.REJECTED;
import static org.fpsot.psc.registry.model.ProcessingStatus.WITHDRAWN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;

import org.fpsot.psc.registry.model.DomainPack;
import org.fpsot.psc.registry.model.ProcessingStatus;
import org.junit.jupiter.api.Test;

class StatusMachineTest {

    @Test
    void receivedMayBeWithdrawn() {
        assertTrue(FilingStatusMachine.canTransition(RECEIVED, WITHDRAWN));
        assertTrue(FilingStatusMachine.canTransition(IN_PROGRESS, WITHDRAWN));
    }

    @Test
    void completedMayNotBeWithdrawn() {
        assertFalse(FilingStatusMachine.canTransition(COMPLETED, WITHDRAWN));
    }

    @Test
    void finalStatusesAreCompletedRejectedAndWithdrawn() {
        assertEquals(EnumSet.of(COMPLETED, REJECTED, WITHDRAWN), FilingStatusMachine.FINAL);
        for (ProcessingStatus from : FilingStatusMachine.FINAL) {
            for (ProcessingStatus to : ProcessingStatus.values()) {
                assertFalse(FilingStatusMachine.canTransition(from, to), from + " -> " + to);
            }
        }
    }

    @Test
    void openStatusesMoveForwardOnly() {
        assertTrue(FilingStatusMachine.canTransition(RECEIVED, IN_PROGRESS));
        assertTrue(FilingStatusMachine.canTransition(RECEIVED, COMPLETED));
        assertTrue(FilingStatusMachine.canTransition(IN_PROGRESS, REJECTED));
        assertFalse(FilingStatusMachine.canTransition(IN_PROGRESS, RECEIVED));
        assertFalse(FilingStatusMachine.canTransition(RECEIVED, RECEIVED));
    }

    @Test
    void paymentAndReviewMoveBetweenValuesOfThePackWhileProcessingIsOpen() {
        DomainPack pack = TestResources.pack();
        assertTrue(FilingStatusMachine.canTransitionPayment(pack, RECEIVED, "pending", "paid"));
        assertTrue(FilingStatusMachine.canTransitionPayment(pack, IN_PROGRESS, "paid", "pending"));
        assertTrue(FilingStatusMachine.canTransitionPayment(pack, RECEIVED, "not-required", "exempt"));
        assertFalse(FilingStatusMachine.canTransitionPayment(pack, RECEIVED, "pending", "approved"));
        assertFalse(FilingStatusMachine.canTransitionPayment(pack, RECEIVED, "paid", "paid"));
        assertTrue(FilingStatusMachine.canTransitionReview(pack, IN_PROGRESS, "approved", "refused"));
        assertFalse(FilingStatusMachine.canTransitionReview(pack, RECEIVED, "pending", "paid"));
    }

    @Test
    void paymentAndReviewFreezeOnceProcessingIsFinal() {
        DomainPack pack = TestResources.pack();
        for (ProcessingStatus status : FilingStatusMachine.FINAL) {
            assertFalse(FilingStatusMachine.canTransitionPayment(pack, status, "pending", "paid"), status.code());
            assertFalse(FilingStatusMachine.canTransitionReview(pack, status, "pending", "approved"), status.code());
        }
    }
}
