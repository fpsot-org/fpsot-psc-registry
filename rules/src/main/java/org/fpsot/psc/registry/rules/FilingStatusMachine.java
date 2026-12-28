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
 * never a deletion (REG-104). The payment and the review status take the values of the lists of the pack; the value
 * {@code pending} may move to any other value of its list, and every other value is final.
 */
public final class FilingStatusMachine {

    /** The final processing statuses. */
    public static final Set<ProcessingStatus> FINAL = Set.of(ProcessingStatus.COMPLETED, ProcessingStatus.REJECTED,
            ProcessingStatus.WITHDRAWN);

    /** The payment or review status that waits for a value. */
    public static final String PENDING = "pending";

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
     * @param from the current status
     * @param to the new status
     * @return true when both are values of the pack and {@code from} is {@code pending}
     */
    public static boolean canTransitionPayment(DomainPack pack, String from, String to) {
        return canLeavePending(pack.paymentStatuses(), from, to);
    }

    /**
     * Tells whether the review status of a filing may change.
     *
     * @param pack the domain pack of the register
     * @param from the current status
     * @param to the new status
     * @return true when both are values of the pack and {@code from} is {@code pending}
     */
    public static boolean canTransitionReview(DomainPack pack, String from, String to) {
        return canLeavePending(pack.reviewStatuses(), from, to);
    }

    private static boolean canLeavePending(List<String> values, String from, String to) {
        return PENDING.equals(from) && !PENDING.equals(to) && values.contains(from) && values.contains(to);
    }
}
