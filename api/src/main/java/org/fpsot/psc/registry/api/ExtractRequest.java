// SPDX-License-Identifier: Apache-2.0
package org.fpsot.psc.registry.api;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

import org.fpsot.psc.registry.model.RowReference;
import org.fpsot.psc.registry.model.VisibilityClass;

/**
 * A request for an extract of a register, for a view and an access policy at two instants (REG-084).
 *
 * <p>
 * The view and the access policy decide which fields the extract shows and which it omits.
 *
 * @param registerCode the register
 * @param extractType the type of extract
 * @param subjects the rows the extract is about, at least one
 * @param view the visibility class of the reader
 * @param accessPolicy the code of the access policy, the purpose of the read (REG-076)
 * @param validAt the valid instant of the state, or {@code null} for the instant of the clock port
 * @param recordedAt the record instant of the state, or {@code null} for the instant of the clock port
 */
public record ExtractRequest(String registerCode, String extractType, List<RowReference> subjects,
        VisibilityClass view, String accessPolicy, Instant validAt, Instant recordedAt) {

    /**
     * Creates the request: a missing value, an invalid code or an empty list of subjects is rejected.
     */
    public ExtractRequest {
        Codes.code(registerCode, "registerCode");
        Codes.code(extractType, "extractType");
        subjects = List.copyOf(Objects.requireNonNull(subjects, "subjects"));
        if (subjects.isEmpty()) {
            throw new IllegalArgumentException("subjects must hold at least one row");
        }
        Objects.requireNonNull(view, "view");
        Codes.code(accessPolicy, "accessPolicy");
    }
}
