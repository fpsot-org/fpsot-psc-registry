// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import java.time.Instant;

import org.fpsot.psc.registry.model.DestroyedRow;
import org.fpsot.psc.registry.model.Filing;
import org.fpsot.psc.registry.model.HistoryRow;
import org.fpsot.psc.registry.model.RowKind;

/**
 * Hears the row versions that {@link Replay} applies, so a runtime can keep a stored projection of them.
 *
 * <p>
 * The writer hears the changes that each filing states, in the order the filings are applied. A correction opens rows
 * again with the same ids; a restatement opens again the version of the filing it restates. A stored projection is a
 * convenience that a replay can rebuild: when the two differ, the replay wins (REG-043).
 *
 * <p>
 * Each method does nothing by default.
 */
public interface ProjectionWriter {

    /**
     * Returns a writer that does nothing.
     *
     * @return the writer that ignores every event
     */
    static ProjectionWriter none() {
        return new ProjectionWriter() {
        };
    }

    /**
     * A filing opens a version of a row.
     *
     * @param kind the kind of the row
     * @param row the row, with {@code createdByFiling} and {@code validFrom} set
     * @param by the filing being applied
     */
    default void opened(RowKind kind, HistoryRow row, Filing by) {
    }

    /**
     * A filing ends the current version of a row.
     *
     * @param kind the kind of the row
     * @param rowId the id of the row
     * @param by the filing that ends it
     * @param validTo the end of the version, excluded: the effective instant of the filing
     */
    default void ended(RowKind kind, String rowId, Filing by, Instant validTo) {
    }

    /**
     * A destruction removed the content that supported a version of a row (REG-095).
     *
     * @param row the kind, the id and the filing of the version
     */
    default void destroyed(DestroyedRow row) {
    }
}
