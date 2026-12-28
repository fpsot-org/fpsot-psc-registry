// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import java.util.Locale;

/**
 * Why a register refused to change the processing status of a filing.
 *
 * <p>
 * A REST adapter maps {@link #NOT_FOUND} to 404, {@link #FORBIDDEN} to 403, and the two others to 409. Every refusal
 * carries its {@link #code()} in the problem member {@link ProblemMembers#REASON}, so that a client tells the two
 * 409 refusals apart.
 */
public enum RefusalReason {
    /** The register holds no filing with that id. */
    NOT_FOUND,
    /** The filing already has a final processing status (REG-024). */
    FINAL_STATUS,
    /** The authorization engine denied the actor (REG-025, IAM-051). */
    FORBIDDEN,
    /** The status machine of the register does not allow the transition. */
    INVALID_TRANSITION;

    /**
     * Returns the code of the reason, as the REST API writes it.
     *
     * @return the code, such as {@code final-status}
     */
    public String code() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /**
     * Returns the reason of a code.
     *
     * @param code a code that {@link #code()} returns
     * @return the reason
     * @throws IllegalArgumentException when the code names no reason
     */
    public static RefusalReason fromCode(String code) {
        for (RefusalReason r : values()) {
            if (r.code().equals(code)) {
                return r;
            }
        }
        throw new IllegalArgumentException("no refusal reason has the code " + code);
    }
}
