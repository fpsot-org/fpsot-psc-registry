// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import java.util.List;
import java.util.Set;

import org.fpsot.psc.registry.model.DomainPack;
import org.fpsot.psc.registry.model.ProcessingStatus;

/**
 * Tells which changes the three statuses of a filing allow (REG-024).
 *
 * <p>
 * The processing status runs from {@code received} through {@code in-progress} to one of the final statuses
 * {@code completed}, {@code rejected} or {@code withdrawn}. A withdrawal is a change of status before completion,
 * never a deletion (REG-104). The payment and the review status take the values of the lists of the pack (REG-024).
 * REG-024 states no order among those values, so either may move to any other value of its list while the processing
 * status is open; once the processing status is final, both freeze (REG-022).
 */
public final class FilingStatusMachine {

    /** The final processing statuses. */
    public static final Set<ProcessingStatus> FINAL = Set.of(ProcessingStatus.COMPLETED, ProcessingStatus.REJECTED,
            ProcessingStatus.WITHDRAWN);

    private FilingStatusMachine() {
    }

    /**
     * Tells whether the processing status of a filing may change.
     *
     * @param from the current status
     * @param to the new status
     * @return true when {@code to} comes after {@code from} and {@code from} is not final
     */
    public static boolean canTransition(ProcessingStatus from, ProcessingStatus to) {
        return switch (from) {
            case RECEIVED -> to != ProcessingStatus.RECEIVED;
            case IN_PROGRESS -> FINAL.contains(to);
            case COMPLETED, REJECTED, WITHDRAWN -> false;
        };
    }

    /**
     * Tells whether a processing status is final.
     *
     * @param status the status
     * @return true for {@code completed}, {@code rejected} and {@code withdrawn}
     */
    public static boolean isFinal(ProcessingStatus status) {
        return FINAL.contains(status);
    }

    /**
     * Tells whether the payment status of a filing may change.
     *
     * @param pack the domain pack of the register
     * @param processing the processing status of the filing
     * @param from the current payment status
     * @param to the new payment status
     * @return true when the processing status is not final and both are different values of the pack
     */
    public static boolean canTransitionPayment(DomainPack pack, ProcessingStatus processing, String from, String to) {
        return canMove(pack.paymentStatuses(), processing, from, to);
    }

    /**
     * Tells whether the review status of a filing may change.
     *
     * @param pack the domain pack of the register
     * @param processing the processing status of the filing
     * @param from the current review status
     * @param to the new review status
     * @return true when the processing status is not final and both are different values of the pack
     */
    public static boolean canTransitionReview(DomainPack pack, ProcessingStatus processing, String from, String to) {
        return canMove(pack.reviewStatuses(), processing, from, to);
    }

    private static boolean canMove(List<String> values, ProcessingStatus processing, String from, String to) {
        return !isFinal(processing) && values.contains(from) && values.contains(to) && !from.equals(to);
    }
}
