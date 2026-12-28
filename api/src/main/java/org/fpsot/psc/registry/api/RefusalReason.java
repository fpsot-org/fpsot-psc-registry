// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

/**
 * Why a register refused to change the processing status of a filing.
 *
 * <p>
 * A REST adapter maps {@link #NOT_FOUND} to 404, {@link #FORBIDDEN} to 403, and the two others to 409.
 */
public enum RefusalReason {
    /** The register holds no filing with that id. */
    NOT_FOUND,
    /** The filing already has a final processing status (REG-024). */
    FINAL_STATUS,
    /** The authorization engine denied the actor (REG-025, IAM-051). */
    FORBIDDEN,
    /** The status machine of the register does not allow the transition. */
    INVALID_TRANSITION
}
