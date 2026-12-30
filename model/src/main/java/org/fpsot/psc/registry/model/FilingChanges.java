// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.model;

import java.util.List;

/**
 * Mirrors the LinkML class {@code FilingChanges} of the registry model, version 0.2.0.
 *
 * @param opens the slot {@code opens}, of LinkML class {@code RowSet}
 * @param ends the slot {@code ends}, of LinkML class {@code RowReference}, a list that is never null
 * @param restates the slot {@code restates}, of LinkML class {@code Restatement}, a list that is never null
 */
public record FilingChanges(RowSet opens, List<RowReference> ends, List<Restatement> restates) {

    /**
     * Creates the record: a missing list becomes an empty list.
     */
    public FilingChanges {
        ends = ends == null ? List.of() : List.copyOf(ends);
        restates = restates == null ? List.of() : List.copyOf(restates);
    }
}
