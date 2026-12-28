// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.FilingCategory;
import org.fpsot.psc.registry.model.Tombstone;

/**
 * Checks the target of a correction before the register writes anything (REG-027).
 */
public final class CorrectionCheck {

    private CorrectionCheck() {
    }

    /**
     * Holds the answer of the check.
     */
    public sealed interface Result permits Accepted, Rejected {
    }

    /**
     * Says that the correction may go on.
     */
    public record Accepted() implements Result {
    }

    /**
     * Says why the correction is rejected.
     *
     * @param reason the reason, for the person who filed it
     */
    public record Rejected(String reason) implements Result {

        /**
         * Creates the record: the reason is required.
         */
        public Rejected {
            Objects.requireNonNull(reason, "reason");
        }
    }

    /**
     * Checks that a correction names a known filing with a lower sequence (REG-027).
     *
     * <p>
     * The target is known when the register holds its content or keeps its tombstone: a correction may name a destroyed
     * filing, as the second correction of the specification's fixture does (REG-095). The sequence then comes from the
     * tombstone. A correction that has no sequence yet, before it completes, takes the next one, so any target with a
     * sequence is lower.
     *
     * @param correction the correction
     * @param target the filing that it names, when the register holds its content
     * @param tombstonesById the tombstones of the destroyed filings, by filing id
     * @return {@link Accepted}, or {@link Rejected} with the reason
     */
    public static Result check(Filing correction, Optional<Filing> target, Map<String, Tombstone> tombstonesById) {
        if (correction.category() != FilingCategory.CORRECTION) {
            return new Rejected("filing " + correction.id() + " is not a correction");
        }
        String named = correction.corrects();
        if (named == null) {
            return new Rejected("the correction names no filing to correct");
        }
        if (named.equals(correction.id())) {
            return new Rejected("a correction cannot correct itself");
        }
        Long targetSequence;
        if (target.isPresent() && target.get().id().equals(named)) {
            targetSequence = target.get().sequence();
            if (targetSequence == null) {
                return new Rejected("filing " + named + " has no sequence: it has not reached a final status");
            }
        } else if (tombstonesById.containsKey(named)) {
            targetSequence = tombstonesById.get(named).sequence();
        } else {
            return new Rejected("filing " + named + " is not found, neither as a filing nor as a tombstone");
        }
        Long own = correction.sequence();
        if (own != null && targetSequence >= own) {
            return new Rejected("filing " + named + " must have a lower sequence than the correction");
        }
        return new Accepted();
    }
}
