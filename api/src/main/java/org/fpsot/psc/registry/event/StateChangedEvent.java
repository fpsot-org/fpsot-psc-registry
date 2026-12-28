// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.event;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * The data of the event {@code org.fpsot.registry.state.changed}: a completed filing opened, ended or destroyed rows
 * of derived state (REG-102).
 *
 * <p>
 * The components are the properties of the published schema, with the same names.
 *
 * @param filingId the filing whose changes the rows come from
 * @param registerCode the register
 * @param sequence the number of the filing in its register, 1 or more
 * @param validFrom the effective instant of the changes
 * @param rows each row that the filing opened, ended or left destroyed, at least one
 */
public record StateChangedEvent(String filingId, String registerCode, long sequence, Instant validFrom,
        List<RowChange> rows) implements RegistryEvent {

    /** The CloudEvents type of this event. */
    public static final String TYPE = "org.fpsot.registry.state.changed";

    /**
     * Creates the event data: a missing value, a value outside its schema pattern, or an empty list of rows is rejected.
     */
    public StateChangedEvent {
        Checks.uuid(filingId, "filingId");
        Checks.code(registerCode, "registerCode");
        Checks.sequence(sequence);
        Objects.requireNonNull(validFrom, "validFrom");
        Objects.requireNonNull(rows, "rows");
        rows = List.copyOf(rows);
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("rows must hold at least one row");
        }
    }

    @Override
    public String type() {
        return TYPE;
    }

    @Override
    public String dataSchema() {
        return RegistryEvent.schemaIdOf(TYPE);
    }

    @Override
    public String schemaResource() {
        return RegistryEvent.schemaResourceOf(TYPE);
    }
}
