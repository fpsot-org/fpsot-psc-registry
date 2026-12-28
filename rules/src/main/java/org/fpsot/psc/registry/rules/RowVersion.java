// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.rules;

import java.time.Instant;
import java.util.Objects;

import org.fpsot.psc.registry.model.HistoryRow;
import org.fpsot.psc.registry.model.RowKind;

/**
 * One version of a row, as the replay computes it (REG-041).
 *
 * @param kind the kind of the row
 * @param id the id of the row
 * @param row the row with its history slots set and no time state, or null when only destroyed content supports the
 *        version (REG-095)
 * @param createdByFiling the filing that opened the version
 * @param validFrom the start of the version
 * @param endedByFiling the filing that ended the version, or null while it runs
 * @param validTo the end of the version, excluded, or null while it runs
 */
public record RowVersion(RowKind kind, String id, HistoryRow row, String createdByFiling, Instant validFrom,
        String endedByFiling, Instant validTo) {

    /** Checks the required components. */
    public RowVersion {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(createdByFiling, "createdByFiling");
        Objects.requireNonNull(validFrom, "validFrom");
    }
}
