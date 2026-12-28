// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.time.Instant;
import java.util.List;

import org.fpsot.psc.registry.rules.RowVersion;

/**
 * The version tables of the rows, a projection that the replay rebuilds (REG-043).
 *
 * <p>
 * The tables are never the source of a snapshot: when they differ from the replay, the replay wins.
 */
interface VersionStore {

    /**
     * Replaces every version of a register, in the transaction of the caller.
     *
     * <p>
     * A version with no row goes to the table of destroyed rows (REG-095).
     *
     * @param registerCode the register code
     * @param versions the versions that {@code State.versions} computes
     * @param recordedAt the record time of the versions
     */
    void replace(String registerCode, List<RowVersion> versions, Instant recordedAt);
}
