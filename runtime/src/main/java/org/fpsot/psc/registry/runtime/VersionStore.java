// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.runtime;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import org.fpsot.psc.registry.rules.RowVersion;

/**
 * The version tables of the rows: the stored projection of the replay, with its record time (REG-043).
 *
 * <p>
 * The tables are never the source of a read: snapshots, searches and extracts replay the filings, and when the tables
 * differ from the replay, the replay wins. A completion changes only the versions that it opens or closes; it never
 * rewrites the rest. So each version keeps the record time at which the register first held it.
 */
interface VersionStore {

    /**
     * Applies the versions that a completion changes, in the transaction of the caller.
     *
     * <p>
     * First every version that a destroyed filing opened is deleted, whatever its record time (REG-093). Then each
     * closed version that is still current gets {@code record_to}, and each opened version is inserted with
     * {@code record_from}. A version with no row goes to the table of destroyed rows (REG-095).
     *
     * @param registerCode the register code
     * @param opened the versions of the replay after the completion that it did not hold before
     * @param closed the versions of the replay before the completion that it no longer holds
     * @param destroyedFilings the ids of the filings whose content the completion destroys
     * @param recordedAt the completion instant of the filing, the record time of the change
     */
    void apply(String registerCode, List<RowVersion> opened, List<RowVersion> closed, Set<String> destroyedFilings,
            Instant recordedAt);
}
